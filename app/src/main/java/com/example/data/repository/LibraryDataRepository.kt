package com.example.data.repository

import android.net.Uri
import com.example.data.local.FavoriteSongEntity
import com.example.data.local.KsDao
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SongStatsEntity
import com.example.model.MilestoneBadge
import com.example.model.MonthlyRecapSummary
import com.example.model.RecapRankItem
import com.example.model.Song
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LibraryDataRepository(private val dao: KsDao) {

  val favoriteSongIds: Flow<List<Long>> = dao.observeFavoriteSongIds()
  val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
  val allPlaylistSongs: Flow<List<PlaylistSongCrossRef>> = dao.observeAllPlaylistSongs()
  val songStats: Flow<List<SongStatsEntity>> = dao.observeAllSongStats()
  val listeningHistory: Flow<List<ListeningHistoryEntity>> = dao.observeAllListeningHistory()
  val availableMonths: Flow<List<String>> = dao.observeAvailableMonths()
  val recentSearches: Flow<List<RecentSearchEntity>> = dao.observeRecentSearches()

  suspend fun toggleFavorite(songId: Long): Boolean {
    val isCurrentlyFav = dao.isFavorite(songId)
    if (isCurrentlyFav) {
      dao.deleteFavorite(songId)
      return false
    } else {
      dao.insertFavorite(FavoriteSongEntity(songId = songId))
      return true
    }
  }

  suspend fun createPlaylist(name: String): Long {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return -1L
    return dao.insertPlaylist(PlaylistEntity(name = trimmed))
  }

  suspend fun renamePlaylist(playlistId: Long, newName: String) {
    val trimmed = newName.trim()
    if (trimmed.isNotEmpty()) {
      dao.renamePlaylist(playlistId, trimmed)
    }
  }

  suspend fun deletePlaylist(playlistId: Long) {
    dao.deletePlaylist(playlistId)
  }

  suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
    var nextPos = dao.getMaxPosition(playlistId) + 1
    songIds.forEach { songId ->
      dao.insertPlaylistSong(
        PlaylistSongCrossRef(
          playlistId = playlistId,
          songId = songId,
          position = nextPos++,
        )
      )
    }
  }

  suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
    dao.removeSongFromPlaylist(playlistId, songId)
  }

  suspend fun reorderPlaylist(playlistId: Long, orderedSongIds: List<Long>) {
    dao.reorderPlaylistSongs(playlistId, orderedSongIds)
  }

  suspend fun recordSongDeleted(songId: Long) {
    dao.deleteFavorite(songId)
    dao.removeSongFromAllPlaylists(songId)
    dao.deleteSongStats(songId)
  }

  suspend fun recordListeningSession(
    song: Song,
    listenedMs: Long,
    countAsPlay: Boolean,
  ) {
    val now = System.currentTimeMillis()
    val yearMonth = currentYearMonth(now)
    val existing = dao.getSongStats(song.id)
    val newStats = SongStatsEntity(
      songId = song.id,
      playCount = (existing?.playCount ?: 0) + if (countAsPlay) 1 else 0,
      lastPlayedAt = now,
      totalDurationMs = (existing?.totalDurationMs ?: 0L) + listenedMs.coerceAtLeast(0L),
    )
    dao.upsertSongStats(newStats)

    if (listenedMs >= 3000L || countAsPlay) {
      dao.insertListeningHistory(
        ListeningHistoryEntity(
          songId = song.id,
          songTitle = song.title,
          artist = song.artist,
          album = song.album,
          albumId = song.albumId,
          playedAt = now,
          durationListenedMs = listenedMs.coerceAtLeast(0L),
          isPlayCounted = countAsPlay,
          yearMonth = yearMonth,
        )
      )
    }
  }

  suspend fun saveSearchQuery(query: String) {
    val trimmed = query.trim()
    if (trimmed.isNotEmpty()) {
      dao.upsertRecentSearch(RecentSearchEntity(query = trimmed))
    }
  }

  suspend fun removeSearchQuery(query: String) {
    dao.deleteRecentSearch(query)
  }

  suspend fun clearRecentSearches() {
    dao.clearRecentSearches()
  }

  fun buildMonthlyRecap(
    yearMonth: String,
    entries: List<ListeningHistoryEntity>,
    songLookup: Map<Long, Song>,
  ): MonthlyRecapSummary {
    val monthEntries = entries.filter { it.yearMonth == yearMonth }
    val totalListeningMs = monthEntries.sumOf { it.durationListenedMs }
    val totalPlays = monthEntries.count { it.isPlayCounted }.coerceAtLeast(
      if (monthEntries.isNotEmpty()) monthEntries.size else 0
    )
    val uniqueSongs = monthEntries.map { it.songId }.toSet().size

    val topSongs = monthEntries
      .groupBy { it.songId }
      .map { (songId, list) ->
        val first = list.first()
        val live = songLookup[songId]
        val plays = list.count { it.isPlayCounted }.coerceAtLeast(1)
        val mins = list.sumOf { it.durationListenedMs } / 60000L
        RecapRankItem(
          id = songId,
          title = live?.title ?: first.songTitle,
          subtitle = live?.artist ?: first.artist,
          playCount = plays,
          totalMinutes = mins,
          albumArtUri = live?.albumArtUri ?: albumArtUriFromId(first.albumId),
        )
      }
      .sortedWith(compareByDescending<RecapRankItem> { it.playCount }.thenByDescending { it.totalMinutes })
      .take(5)

    val topArtists = monthEntries
      .groupBy { it.artist }
      .map { (artistName, list) ->
        val plays = list.count { it.isPlayCounted }.coerceAtLeast(1)
        val mins = list.sumOf { it.durationListenedMs } / 60000L
        val firstSong = list.first()
        val art = songLookup[firstSong.songId]?.albumArtUri ?: albumArtUriFromId(firstSong.albumId)
        RecapRankItem(
          id = artistName.hashCode().toLong(),
          title = artistName,
          subtitle = "${list.map { it.songId }.distinct().size} tracks",
          playCount = plays,
          totalMinutes = mins,
          albumArtUri = art,
        )
      }
      .sortedWith(compareByDescending<RecapRankItem> { it.totalMinutes }.thenByDescending { it.playCount })
      .take(5)

    val topAlbums = monthEntries
      .groupBy { it.albumId to it.album }
      .map { (key, list) ->
        val (albumId, albumName) = key
        val plays = list.count { it.isPlayCounted }.coerceAtLeast(1)
        val mins = list.sumOf { it.durationListenedMs } / 60000L
        val firstSong = list.first()
        val art = songLookup[firstSong.songId]?.albumArtUri ?: albumArtUriFromId(albumId)
        RecapRankItem(
          id = albumId,
          title = albumName,
          subtitle = firstSong.artist,
          playCount = plays,
          totalMinutes = mins,
          albumArtUri = art,
        )
      }
      .sortedWith(compareByDescending<RecapRankItem> { it.totalMinutes }.thenByDescending { it.playCount })
      .take(5)

    val totalMinutes = totalListeningMs / 60000L
    val badges = listOf(
      MilestoneBadge(
        id = "first_spin",
        title = "First Spin",
        description = "Played your first track this month",
        unlocked = totalPlays >= 1,
        progressText = "${totalPlays.coerceAtMost(1)}/1 plays",
      ),
      MilestoneBadge(
        id = "one_hour",
        title = "Hour Groove",
        description = "Listened for 60 minutes in one month",
        unlocked = totalMinutes >= 60,
        progressText = "${totalMinutes.coerceAtMost(60)}/60 min",
      ),
      MilestoneBadge(
        id = "five_hours",
        title = "Deep Focus",
        description = "Reached 5 hours of offline playback",
        unlocked = totalMinutes >= 300,
        progressText = "${totalMinutes.coerceAtMost(300)}/300 min",
      ),
      MilestoneBadge(
        id = "explorer",
        title = "Crate Digger",
        description = "Explored 25 unique songs",
        unlocked = uniqueSongs >= 25,
        progressText = "${uniqueSongs.coerceAtMost(25)}/25 tracks",
      ),
      MilestoneBadge(
        id = "devoted",
        title = "On Repeat",
        description = "Logged 50 plays in a month",
        unlocked = totalPlays >= 50,
        progressText = "${totalPlays.coerceAtMost(50)}/50 plays",
      ),
      MilestoneBadge(
        id = "audiophile",
        title = "Audiophile",
        description = "Reached 10 hours of pure offline sound",
        unlocked = totalMinutes >= 600,
        progressText = "${totalMinutes.coerceAtMost(600)}/600 min",
      ),
    )

    return MonthlyRecapSummary(
      yearMonth = yearMonth,
      monthDisplayLabel = formatYearMonthLabel(yearMonth),
      totalListeningMs = totalListeningMs,
      totalPlays = totalPlays,
      uniqueSongsCount = uniqueSongs,
      topSongs = topSongs,
      topArtists = topArtists,
      topAlbums = topAlbums,
      badges = badges,
    )
  }

  private fun albumArtUriFromId(albumId: Long): Uri? {
    return if (albumId > 0L) {
      Uri.parse("content://media/external/audio/albumart/$albumId")
    } else null
  }

  companion object {
    fun currentYearMonth(timestampMs: Long = System.currentTimeMillis()): String {
      val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
      return sdf.format(Date(timestampMs))
    }

    fun formatYearMonthLabel(yearMonth: String): String {
      return runCatching {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val date = parser.parse(yearMonth)
        if (date != null) formatter.format(date) else yearMonth
      }.getOrDefault(yearMonth)
    }

    fun adjacentYearMonth(yearMonth: String, deltaMonths: Int): String {
      return runCatching {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val date = parser.parse(yearMonth) ?: Date()
        val cal = Calendar.getInstance()
        cal.time = date
        cal.add(Calendar.MONTH, deltaMonths)
        parser.format(cal.time)
      }.getOrDefault(currentYearMonth())
    }
  }
}
