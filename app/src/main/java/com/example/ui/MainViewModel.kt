package com.example.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.SongStatsEntity
import com.example.data.preferences.UserSettings
import com.example.data.repository.LibraryDataRepository
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.FolderSummary
import com.example.model.MonthlyRecapSummary
import com.example.model.PlayMode
import com.example.model.PlaylistUi
import com.example.model.Song
import com.example.model.SortOrder
import com.example.player.AudioEffectsState
import com.example.player.PlayerUiState
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchResults(
  val songs: List<Song> = emptyList(),
  val artists: List<ArtistSummary> = emptyList(),
  val albums: List<AlbumSummary> = emptyList(),
)

class MainViewModel(
  private val container: AppContainer,
) : ViewModel() {

  private val settingsRepo = container.settingsRepository
  private val scannerRepo = container.scannerRepository
  private val libraryRepo = container.libraryRepository
  val playerController = container.playerController
  val audioEffectsManager = container.audioEffectsManager

  private val _hasAudioPermission = MutableStateFlow(false)
  val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

  private val _isScanning = MutableStateFlow(false)
  val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

  private val _rawSongs = MutableStateFlow<List<Song>>(emptyList())
  private val _discoveredFolders = MutableStateFlow<List<Pair<String, String>>>(emptyList())
  val discoveredFolders: StateFlow<List<Pair<String, String>>> = _discoveredFolders.asStateFlow()

  private val _selectedRecapMonth = MutableStateFlow(LibraryDataRepository.currentYearMonth())
  val selectedRecapMonth: StateFlow<String> = _selectedRecapMonth.asStateFlow()

  val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

  val playerState: StateFlow<PlayerUiState> = playerController.uiState
  val effectsState: StateFlow<AudioEffectsState> = audioEffectsManager.state

  val songs: StateFlow<List<Song>> = combine(_rawSongs, settings) { list, prefs ->
    sortSongs(list, prefs.sortOrder)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val artists: StateFlow<List<ArtistSummary>> = _rawSongs.map { list ->
    list.groupBy { it.artist }.map { (name, tracks) ->
      val first = tracks.first()
      ArtistSummary(
        artistId = first.artistId,
        name = name,
        songCount = tracks.size,
        albumCount = tracks.map { it.albumId }.distinct().size,
        albumArtUri = tracks.firstNotNullOfOrNull { it.albumArtUri },
      )
    }.sortedBy { it.name.lowercase() }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val albums: StateFlow<List<AlbumSummary>> = _rawSongs.map { list ->
    list.groupBy { it.albumId to it.album }.map { (key, tracks) ->
      val first = tracks.first()
      AlbumSummary(
        albumId = key.first,
        name = key.second,
        artist = first.artist,
        songCount = tracks.size,
        albumArtUri = tracks.firstNotNullOfOrNull { it.albumArtUri },
      )
    }.sortedBy { it.name.lowercase() }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val folders: StateFlow<List<FolderSummary>> = _rawSongs.map { list ->
    list.groupBy { it.folderPath }.map { (path, tracks) ->
      FolderSummary(
        folderPath = path,
        folderName = tracks.first().folderName,
        songCount = tracks.size,
        totalDurationMs = tracks.sumOf { it.durationMs },
      )
    }.sortedBy { it.folderName.lowercase() }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteIds: StateFlow<Set<Long>> = libraryRepo.favoriteSongIds
    .map { it.toSet() }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val favoriteSongs: StateFlow<List<Song>> = combine(_rawSongs, libraryRepo.favoriteSongIds) { all, favIds ->
    val lookup = all.associateBy { it.id }
    favIds.mapNotNull { lookup[it] }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val statsList: StateFlow<List<SongStatsEntity>> = libraryRepo.songStats
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentlyPlayedSongs: StateFlow<List<Song>> = combine(_rawSongs, statsList) { all, stats ->
    val lookup = all.associateBy { it.id }
    stats
      .filter { it.lastPlayedAt > 0L }
      .sortedByDescending { it.lastPlayedAt }
      .mapNotNull { lookup[it.songId] }
      .take(12)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val mostPlayedSongs: StateFlow<List<Song>> = combine(_rawSongs, statsList) { all, stats ->
    val lookup = all.associateBy { it.id }
    stats
      .filter { it.playCount > 0 }
      .sortedWith(compareByDescending<SongStatsEntity> { it.playCount }.thenByDescending { it.totalDurationMs })
      .mapNotNull { lookup[it.songId] }
      .take(12)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentlyAddedSongs: StateFlow<List<Song>> = _rawSongs.map { all ->
    all.sortedByDescending { it.dateAddedSec }.take(12)
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val rawPlaylists: StateFlow<List<PlaylistEntity>> = libraryRepo.playlists
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val rawPlaylistRefs: StateFlow<List<PlaylistSongCrossRef>> = libraryRepo.allPlaylistSongs
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val playlistSongsMap: StateFlow<Map<Long, List<Song>>> = combine(_rawSongs, rawPlaylistRefs) { all, refs ->
    val lookup = all.associateBy { it.id }
    refs.groupBy { it.playlistId }
      .mapValues { (_, items) ->
        items.sortedBy { it.position }.mapNotNull { lookup[it.songId] }
      }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

  val playlists: StateFlow<List<PlaylistUi>> = combine(
    rawPlaylists,
    playlistSongsMap,
    favoriteSongs,
  ) { entities, songsMap, favs ->
    val favPlaylist = PlaylistUi(
      id = FAVORITES_PLAYLIST_ID,
      name = "Favorites",
      isBuiltInFavorites = true,
      songCount = favs.size,
      previewArtUri = favs.firstOrNull()?.albumArtUri,
    )
    val custom = entities.map { entity ->
      val pSongs = songsMap[entity.id].orEmpty()
      PlaylistUi(
        id = entity.id,
        name = entity.name,
        isBuiltInFavorites = false,
        songCount = pSongs.size,
        previewArtUri = pSongs.firstOrNull()?.albumArtUri,
      )
    }
    listOf(favPlaylist) + custom
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentSearches: StateFlow<List<String>> = libraryRepo.recentSearches
    .map { list -> list.map { it.query } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val historyList: StateFlow<List<ListeningHistoryEntity>> = libraryRepo.listeningHistory
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val availableRecapMonths: StateFlow<List<String>> = libraryRepo.availableMonths
    .map { months ->
      val current = LibraryDataRepository.currentYearMonth()
      (listOf(current) + months).distinct().sortedDescending()
    }
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      listOf(LibraryDataRepository.currentYearMonth()),
    )

  val monthlyRecap: StateFlow<MonthlyRecapSummary> = combine(
    _selectedRecapMonth,
    historyList,
    _rawSongs,
  ) { month, entries, allSongs ->
    libraryRepo.buildMonthlyRecap(
      yearMonth = month,
      entries = entries,
      songLookup = allSongs.associateBy { it.id },
    )
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    libraryRepo.buildMonthlyRecap(LibraryDataRepository.currentYearMonth(), emptyList(), emptyMap()),
  )

  init {
    playerController.connect()
    viewModelScope.launch {
      settingsRepo.settingsFlow
        .map { it.minSongDurationSec to it.hiddenFolders }
        .distinctUntilChanged()
        .collect {
          if (_hasAudioPermission.value) {
            rescanLibrary()
          }
        }
    }
  }

  fun onPermissionUpdated(granted: Boolean) {
    val changed = _hasAudioPermission.value != granted
    _hasAudioPermission.value = granted
    if (granted && (changed || _rawSongs.value.isEmpty())) {
      rescanLibrary()
    }
  }

  fun rescanLibrary() {
    if (!_hasAudioPermission.value) return
    viewModelScope.launch {
      _isScanning.value = true
      val prefs = settings.value
      val result = scannerRepo.scanDeviceAudio(
        minDurationSec = prefs.minSongDurationSec,
        hiddenFolders = prefs.hiddenFolders,
      )
      _rawSongs.value = result.allSongs
      _discoveredFolders.value = result.allDiscoveredFolders
      playerController.updateLibraryCatalog(result.allSongs)
      _isScanning.value = false
    }
  }

  fun search(query: String): SearchResults {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return SearchResults()
    val matchingSongs = songs.value.filter {
      it.title.lowercase().contains(q) ||
        it.artist.lowercase().contains(q) ||
        it.album.lowercase().contains(q)
    }
    val matchingArtists = artists.value.filter { it.name.lowercase().contains(q) }
    val matchingAlbums = albums.value.filter {
      it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
    }
    return SearchResults(matchingSongs, matchingArtists, matchingAlbums)
  }

  fun saveSearchQuery(query: String) {
    viewModelScope.launch { libraryRepo.saveSearchQuery(query) }
  }

  fun removeRecentSearch(query: String) {
    viewModelScope.launch { libraryRepo.removeSearchQuery(query) }
  }

  fun clearRecentSearches() {
    viewModelScope.launch { libraryRepo.clearRecentSearches() }
  }

  fun setSortOrder(order: SortOrder) {
    viewModelScope.launch { settingsRepo.setSortOrder(order) }
  }

  fun toggleFavorite(songId: Long) {
    viewModelScope.launch { libraryRepo.toggleFavorite(songId) }
  }

  fun createPlaylist(name: String) {
    viewModelScope.launch { libraryRepo.createPlaylist(name) }
  }

  fun renamePlaylist(playlistId: Long, newName: String) {
    viewModelScope.launch { libraryRepo.renamePlaylist(playlistId, newName) }
  }

  fun deletePlaylist(playlistId: Long) {
    viewModelScope.launch { libraryRepo.deletePlaylist(playlistId) }
  }

  fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
    viewModelScope.launch {
      if (playlistId == FAVORITES_PLAYLIST_ID) {
        songIds.forEach { id ->
          if (id !in favoriteIds.value) libraryRepo.toggleFavorite(id)
        }
      } else {
        libraryRepo.addSongsToPlaylist(playlistId, songIds)
      }
    }
  }

  fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
    viewModelScope.launch {
      if (playlistId == FAVORITES_PLAYLIST_ID) {
        if (songId in favoriteIds.value) libraryRepo.toggleFavorite(songId)
      } else {
        libraryRepo.removeSongFromPlaylist(playlistId, songId)
      }
    }
  }

  fun movePlaylistSong(playlistId: Long, fromIdx: Int, toIdx: Int) {
    if (playlistId == FAVORITES_PLAYLIST_ID) return
    val current = playlistSongsMap.value[playlistId].orEmpty().map { it.id }.toMutableList()
    if (fromIdx !in current.indices || toIdx !in current.indices || fromIdx == toIdx) return
    val moved = current.removeAt(fromIdx)
    current.add(toIdx, moved)
    viewModelScope.launch { libraryRepo.reorderPlaylist(playlistId, current) }
  }

  fun deleteSongFromDevice(
    context: Context,
    song: Song,
    launchDeleteRequest: (IntentSenderRequest) -> Unit,
    onDeleted: (Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching {
          val pendingIntent = MediaStore.createDeleteRequest(
            context.contentResolver,
            listOf(song.contentUri),
          )
          pendingDeleteSong = song
          pendingDeleteCallback = onDeleted
          launchDeleteRequest(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }.onFailure {
          onDeleted(false)
        }
      } else {
        val rows = runCatching {
          context.contentResolver.delete(song.contentUri, null, null)
        }.getOrDefault(0)
        if (rows > 0) {
          libraryRepo.recordSongDeleted(song.id)
          rescanLibrary()
          onDeleted(true)
        } else {
          onDeleted(false)
        }
      }
    }
  }

  private var pendingDeleteSong: Song? = null
  private var pendingDeleteCallback: ((Boolean) -> Unit)? = null

  fun onDeleteRequestResult(resultCode: Int) {
    val song = pendingDeleteSong
    val cb = pendingDeleteCallback
    pendingDeleteSong = null
    pendingDeleteCallback = null
    if (resultCode == Activity.RESULT_OK && song != null) {
      viewModelScope.launch {
        libraryRepo.recordSongDeleted(song.id)
        rescanLibrary()
        cb?.invoke(true)
      }
    } else {
      cb?.invoke(false)
    }
  }

  fun selectRecapMonth(yearMonth: String) {
    _selectedRecapMonth.value = yearMonth
  }

  fun setThemeColor(id: String) {
    viewModelScope.launch { settingsRepo.setThemeColor(id) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepo.setThemeMode(mode) }
  }

  fun setMinSongDurationSec(seconds: Int) {
    viewModelScope.launch { settingsRepo.setMinSongDurationSec(seconds) }
  }

  fun toggleHiddenFolder(path: String) {
    viewModelScope.launch { settingsRepo.toggleHiddenFolder(path) }
  }

  fun setPauseOnHeadsetUnplug(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setPauseOnHeadsetUnplug(enabled) }
  }

  fun setPauseOnAudioFocusLoss(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setPauseOnAudioFocusLoss(enabled) }
  }

  fun setDuckOnNotifications(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setDuckOnNotifications(enabled) }
  }

  fun setResumeOnHeadsetConnect(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setResumeOnHeadsetConnect(enabled) }
  }

  private fun sortSongs(list: List<Song>, order: SortOrder): List<Song> {
    return when (order) {
      SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
      SortOrder.TITLE_DESC -> list.sortedByDescending { it.title.lowercase() }
      SortOrder.ARTIST_ASC -> list.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
      SortOrder.ALBUM_ASC -> list.sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
      SortOrder.DATE_ADDED_DESC -> list.sortedByDescending { it.dateAddedSec }
      SortOrder.DURATION_DESC -> list.sortedByDescending { it.durationMs }
    }
  }

  companion object {
    const val FAVORITES_PLAYLIST_ID = -999L

    fun factory(container: AppContainer): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MainViewModel(container) as T
        }
      }
    }
  }
}
