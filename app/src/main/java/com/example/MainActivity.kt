package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.Song
import com.example.ui.MainViewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AddSongsToPlaylistSheet
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PermissionScreen
import com.example.ui.screens.RecapScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepTimerSheet
import com.example.ui.screens.SongInfoDialog
import com.example.ui.screens.SongOptionsBottomSheet
import com.example.ui.theme.KsMusicTheme
import com.example.ui.theme.KsThemes
import com.example.util.MediaActionsHelper
import kotlinx.coroutines.launch

private object Routes {
  const val HOME = "home"
  const val LIBRARY = "library"
  const val RECAP = "recap"
  const val SETTINGS = "settings"
  const val SEARCH = "search"
  const val NOW_PLAYING = "now_playing"
  const val EQUALIZER = "equalizer"
  const val PRIVACY_POLICY = "privacy_policy"
  const val TERMS_OF_USE = "terms_of_use"
  const val ARTIST_DETAIL = "artist_detail/{artistName}"
  const val ALBUM_DETAIL = "album_detail/{albumId}/{albumName}"
  const val FOLDER_DETAIL = "folder_detail/{folderPath}"
  const val PLAYLIST_DETAIL = "playlist_detail/{playlistId}"

  fun artistDetail(name: String) = "artist_detail/${Uri.encode(name)}"
  fun albumDetail(albumId: Long, name: String) = "album_detail/$albumId/${Uri.encode(name)}"
  fun folderDetail(path: String) = "folder_detail/${Uri.encode(path)}"
  fun playlistDetail(id: Long) = "playlist_detail/$id"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels {
    MainViewModel.factory((application as KsMusicApplication).container)
  }

  private val openNowPlayingSignal = mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    if (intent?.getBooleanExtra("open_now_playing", false) == true) {
      openNowPlayingSignal.value = true
    }
    setContent {
      KsMusicRoot(
        viewModel = viewModel,
        openNowPlayingSignal = openNowPlayingSignal.value,
        onConsumedOpenNowPlaying = { openNowPlayingSignal.value = false },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.getBooleanExtra("open_now_playing", false)) {
      openNowPlayingSignal.value = true
    }
  }
}

@Composable
private fun KsMusicRoot(
  viewModel: MainViewModel,
  openNowPlayingSignal: Boolean,
  onConsumedOpenNowPlaying: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()

  val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    Manifest.permission.READ_MEDIA_AUDIO
  } else {
    Manifest.permission.READ_EXTERNAL_STORAGE
  }

  var permissionDeniedOnce by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (!granted) permissionDeniedOnce = true
    viewModel.onPermissionUpdated(granted)
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { /* optional for media notification visibility on API 33+ */ }

  fun checkAudioPermission(): Boolean {
    return ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.onPermissionUpdated(checkAudioPermission())
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    val granted = checkAudioPermission()
    viewModel.onPermissionUpdated(granted)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val notifGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!notifGranted && granted) {
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val accentTheme = KsThemes.findById(settings.themeColorId)

  KsMusicTheme(
    accentTheme = accentTheme,
    themeMode = settings.themeMode,
  ) {
    if (!hasAudioPermission) {
      PermissionScreen(
        wasDenied = permissionDeniedOnce,
        onGrantClick = { permissionLauncher.launch(audioPermission) },
      )
    } else {
      KsMusicMainApp(
        viewModel = viewModel,
        openNowPlayingSignal = openNowPlayingSignal,
        onConsumedOpenNowPlaying = onConsumedOpenNowPlaying,
      )
    }
  }
}

@Composable
private fun KsMusicMainApp(
  viewModel: MainViewModel,
  openNowPlayingSignal: Boolean,
  onConsumedOpenNowPlaying: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val songs by viewModel.songs.collectAsStateWithLifecycle()
  val artists by viewModel.artists.collectAsStateWithLifecycle()
  val albums by viewModel.albums.collectAsStateWithLifecycle()
  val folders by viewModel.folders.collectAsStateWithLifecycle()
  val discoveredFolders by viewModel.discoveredFolders.collectAsStateWithLifecycle()
  val playlists by viewModel.playlists.collectAsStateWithLifecycle()
  val playlistSongsMap by viewModel.playlistSongsMap.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
  val favoriteSongs by viewModel.favoriteSongs.collectAsStateWithLifecycle()
  val recentlyPlayed by viewModel.recentlyPlayedSongs.collectAsStateWithLifecycle()
  val mostPlayed by viewModel.mostPlayedSongs.collectAsStateWithLifecycle()
  val recentlyAdded by viewModel.recentlyAddedSongs.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
  val recap by viewModel.monthlyRecap.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val playerState by viewModel.playerState.collectAsStateWithLifecycle()
  val effectsState by viewModel.effectsState.collectAsStateWithLifecycle()
  val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

  var activeOptionsSong by remember { mutableStateOf<Song?>(null) }
  var infoSong by remember { mutableStateOf<Song?>(null) }
  var deleteConfirmSong by remember { mutableStateOf<Song?>(null) }
  var showSleepTimerSheet by remember { mutableStateOf(false) }
  var addSongsPlaylistId by remember { mutableStateOf<Long?>(null) }

  val deleteLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    viewModel.onDeleteRequestResult(result.resultCode)
  }

  LaunchedEffect(playerState.errorMessage) {
    playerState.errorMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.playerController.clearErrorMessage()
    }
  }

  LaunchedEffect(openNowPlayingSignal) {
    if (openNowPlayingSignal && playerState.currentSong != null) {
      navController.navigate(Routes.NOW_PLAYING) { launchSingleTop = true }
      onConsumedOpenNowPlaying()
    }
  }

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val fullScreenRoutes = setOf(
    Routes.NOW_PLAYING,
    Routes.EQUALIZER,
    Routes.PRIVACY_POLICY,
    Routes.TERMS_OF_USE,
  )
  val showBottomChrome = currentRoute !in fullScreenRoutes
  val bottomTabRoutes = setOf(Routes.HOME, Routes.LIBRARY, Routes.RECAP, Routes.SETTINGS)
  val showBottomNavBar = currentRoute in bottomTabRoutes

  val tabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomTab(Routes.LIBRARY, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    BottomTab(Routes.RECAP, "Recap", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    BottomTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
  )

  fun handleSetRingtone(song: Song) {
    val applied = MediaActionsHelper.setAsRingtone(context, song)
    scope.launch {
      snackbarHostState.showSnackbar(
        if (applied) {
          "\"${song.title}\" set as ringtone"
        } else {
          "Allow system settings permission to set ringtone"
        }
      )
    }
  }

  fun handleDeleteSong(song: Song) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      viewModel.deleteSongFromDevice(
        context = context,
        song = song,
        launchDeleteRequest = { req -> deleteLauncher.launch(req) },
        onDeleted = { ok ->
          scope.launch {
            snackbarHostState.showSnackbar(if (ok) "Deleted \"${song.title}\"" else "Could not delete file")
          }
        },
      )
    } else {
      deleteConfirmSong = song
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (showBottomChrome) {
        Column(
          modifier = if (!showBottomNavBar) Modifier.navigationBarsPadding() else Modifier,
        ) {
          AnimatedVisibility(
            visible = playerState.currentSong != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
          ) {
            playerState.currentSong?.let { song ->
              MiniPlayerBar(
                song = song,
                isPlaying = playerState.isPlaying,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                onClick = {
                  navController.navigate(Routes.NOW_PLAYING) { launchSingleTop = true }
                },
                onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                onNext = { viewModel.playerController.skipNext() },
              )
            }
          }

          if (showBottomNavBar) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              tonalElevation = 0.dp,
            ) {
              tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    navController.navigate(tab.route) {
                      popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                      }
                      launchSingleTop = true
                      restoreState = true
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  ),
                  modifier = Modifier.testTag("nav_tab_${tab.route}"),
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    val contentPad = PaddingValues(bottom = innerPadding.calculateBottomPadding())

    NavHost(
      navController = navController,
      startDestination = Routes.HOME,
      modifier = Modifier
        .fillMaxSize()
        .padding(top = innerPadding.calculateTopPadding()),
    ) {
      composable(Routes.HOME) {
        HomeScreen(
          allSongs = songs,
          recentlyPlayed = recentlyPlayed,
          mostPlayed = mostPlayed,
          favorites = favoriteSongs,
          recentlyAdded = recentlyAdded,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          isScanning = isScanning,
          onShuffleAll = { viewModel.playerController.shuffleAll(songs) },
          onPlaySongFromList = { list, idx -> viewModel.playerController.playSongs(list, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          onSearchClick = { navController.navigate(Routes.SEARCH) },
          onRescanClick = { viewModel.rescanLibrary() },
          bottomContentPadding = contentPad,
        )
      }

      composable(Routes.LIBRARY) {
        LibraryScreen(
          songs = songs,
          artists = artists,
          albums = albums,
          folders = folders,
          playlists = playlists,
          sortOrder = settings.sortOrder,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          onSortOrderChange = viewModel::setSortOrder,
          onSearchClick = { navController.navigate(Routes.SEARCH) },
          onPlaySongFromList = { list, idx -> viewModel.playerController.playSongs(list, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          onArtistClick = { artist -> navController.navigate(Routes.artistDetail(artist.name)) },
          onAlbumClick = { album -> navController.navigate(Routes.albumDetail(album.albumId, album.name)) },
          onFolderClick = { folder -> navController.navigate(Routes.folderDetail(folder.folderPath)) },
          onPlaylistClick = { playlist -> navController.navigate(Routes.playlistDetail(playlist.id)) },
          onCreatePlaylist = viewModel::createPlaylist,
          onRenamePlaylist = viewModel::renamePlaylist,
          onDeletePlaylist = viewModel::deletePlaylist,
          bottomContentPadding = contentPad,
        )
      }

      composable(Routes.RECAP) {
        RecapScreen(
          recap = recap,
          onSelectMonth = viewModel::selectRecapMonth,
          onShareRecapCard = {
            MediaActionsHelper.shareMonthlyRecapCard(
              context = context,
              recap = recap,
              accentTheme = KsThemes.findById(settings.themeColorId),
            )
          },
          bottomContentPadding = contentPad,
        )
      }

      composable(Routes.SETTINGS) {
        SettingsScreen(
          settings = settings,
          totalSongsCount = songs.size,
          discoveredFolders = discoveredFolders,
          onThemeModeChange = viewModel::setThemeMode,
          onThemeColorChange = viewModel::setThemeColor,
          onRescanLibrary = {
            viewModel.rescanLibrary()
            scope.launch { snackbarHostState.showSnackbar("Library rescanned") }
          },
          onMinDurationChange = viewModel::setMinSongDurationSec,
          onToggleHiddenFolder = viewModel::toggleHiddenFolder,
          onPauseHeadsetUnplugChange = viewModel::setPauseOnHeadsetUnplug,
          onPauseAudioFocusChange = viewModel::setPauseOnAudioFocusLoss,
          onDuckNotificationsChange = viewModel::setDuckOnNotifications,
          onResumeHeadsetConnectChange = viewModel::setResumeOnHeadsetConnect,
          onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY_POLICY) },
          onOpenTerms = { navController.navigate(Routes.TERMS_OF_USE) },
          bottomContentPadding = contentPad,
        )
      }

      composable(Routes.SEARCH) {
        SearchScreen(
          recentSearches = recentSearches,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          onQuery = viewModel::search,
          onSaveSearch = viewModel::saveSearchQuery,
          onRemoveRecentSearch = viewModel::removeRecentSearch,
          onClearRecentSearches = viewModel::clearRecentSearches,
          onPlaySongFromResults = { list, idx -> viewModel.playerController.playSongs(list, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          onArtistClick = { artist -> navController.navigate(Routes.artistDetail(artist.name)) },
          onAlbumClick = { album -> navController.navigate(Routes.albumDetail(album.albumId, album.name)) },
          onBack = { navController.popBackStack() },
          bottomContentPadding = contentPad,
        )
      }

      composable(
        route = Routes.ARTIST_DETAIL,
        arguments = listOf(navArgument("artistName") { type = NavType.StringType }),
      ) { entry ->
        val artistName = Uri.decode(entry.arguments?.getString("artistName").orEmpty())
        val artistSongs = songs.filter { it.artist == artistName }
        CollectionDetailScreen(
          title = artistName,
          subtitle = "Artist",
          headerArtUri = artistSongs.firstNotNullOfOrNull { it.albumArtUri },
          songs = artistSongs,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          onBack = { navController.popBackStack() },
          onPlayAll = { viewModel.playerController.playSongs(artistSongs, 0) },
          onShuffleAll = { viewModel.playerController.shuffleAll(artistSongs) },
          onPlaySongAt = { idx -> viewModel.playerController.playSongs(artistSongs, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          bottomContentPadding = contentPad,
        )
      }

      composable(
        route = Routes.ALBUM_DETAIL,
        arguments = listOf(
          navArgument("albumId") { type = NavType.LongType },
          navArgument("albumName") { type = NavType.StringType },
        ),
      ) { entry ->
        val albumId = entry.arguments?.getLong("albumId") ?: 0L
        val albumName = Uri.decode(entry.arguments?.getString("albumName").orEmpty())
        val albumSongs = songs.filter { it.albumId == albumId && it.album == albumName }
        CollectionDetailScreen(
          title = albumName,
          subtitle = albumSongs.firstOrNull()?.artist ?: "Album",
          headerArtUri = albumSongs.firstNotNullOfOrNull { it.albumArtUri },
          songs = albumSongs,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          onBack = { navController.popBackStack() },
          onPlayAll = { viewModel.playerController.playSongs(albumSongs, 0) },
          onShuffleAll = { viewModel.playerController.shuffleAll(albumSongs) },
          onPlaySongAt = { idx -> viewModel.playerController.playSongs(albumSongs, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          bottomContentPadding = contentPad,
        )
      }

      composable(
        route = Routes.FOLDER_DETAIL,
        arguments = listOf(navArgument("folderPath") { type = NavType.StringType }),
      ) { entry ->
        val folderPath = Uri.decode(entry.arguments?.getString("folderPath").orEmpty())
        val folderSongs = songs.filter { it.folderPath == folderPath }
        val folderName = folderSongs.firstOrNull()?.folderName ?: folderPath.substringAfterLast('/')
        CollectionDetailScreen(
          title = folderName,
          subtitle = folderPath,
          headerArtUri = folderSongs.firstNotNullOfOrNull { it.albumArtUri },
          songs = folderSongs,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          onBack = { navController.popBackStack() },
          onPlayAll = { viewModel.playerController.playSongs(folderSongs, 0) },
          onShuffleAll = { viewModel.playerController.shuffleAll(folderSongs) },
          onPlaySongAt = { idx -> viewModel.playerController.playSongs(folderSongs, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          bottomContentPadding = contentPad,
        )
      }

      composable(
        route = Routes.PLAYLIST_DETAIL,
        arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
      ) { entry ->
        val playlistId = entry.arguments?.getLong("playlistId") ?: MainViewModel.FAVORITES_PLAYLIST_ID
        val isFavorites = playlistId == MainViewModel.FAVORITES_PLAYLIST_ID
        val playlistMeta = playlists.firstOrNull { it.id == playlistId }
        val pSongs = if (isFavorites) favoriteSongs else playlistSongsMap[playlistId].orEmpty()
        CollectionDetailScreen(
          title = playlistMeta?.name ?: if (isFavorites) "Favorites" else "Playlist",
          subtitle = if (isFavorites) "Built-in Favorites" else "Playlist",
          headerArtUri = pSongs.firstNotNullOfOrNull { it.albumArtUri },
          songs = pSongs,
          currentSongId = playerState.currentSong?.id,
          isPlaying = playerState.isPlaying,
          favoriteIds = favoriteIds,
          isPlaylist = true,
          isCustomPlaylist = !isFavorites,
          onBack = { navController.popBackStack() },
          onPlayAll = { viewModel.playerController.playSongs(pSongs, 0) },
          onShuffleAll = { viewModel.playerController.shuffleAll(pSongs) },
          onPlaySongAt = { idx -> viewModel.playerController.playSongs(pSongs, idx) },
          onToggleFavorite = viewModel::toggleFavorite,
          onSongMoreClick = { activeOptionsSong = it },
          onAddSongsToPlaylist = { addSongsPlaylistId = playlistId },
          onRemoveFromPlaylist = { songId -> viewModel.removeSongFromPlaylist(playlistId, songId) },
          onMovePlaylistSong = { from, to -> viewModel.movePlaylistSong(playlistId, from, to) },
          bottomContentPadding = contentPad,
        )
      }

      composable(Routes.NOW_PLAYING) {
        NowPlayingScreen(
          playerState = playerState,
          favoriteIds = favoriteIds,
          playlists = playlists,
          onBack = { navController.popBackStack() },
          onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
          onSeekTo = { viewModel.playerController.seekTo(it) },
          onRewind10s = { viewModel.playerController.rewind10s() },
          onForward10s = { viewModel.playerController.forward10s() },
          onPrevious = { viewModel.playerController.skipPrevious() },
          onNext = { viewModel.playerController.skipNext() },
          onCyclePlayMode = { viewModel.playerController.cyclePlayMode() },
          onToggleFavorite = viewModel::toggleFavorite,
          onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
          onOpenSleepTimer = { showSleepTimerSheet = true },
          onJumpToQueueIndex = { viewModel.playerController.jumpToQueueIndex(it) },
          onRemoveFromQueue = { viewModel.playerController.removeFromQueue(it) },
          onMoveQueueItem = { from, to -> viewModel.playerController.moveQueueItem(from, to) },
          onAddToPlaylist = { song, plId ->
            viewModel.addSongsToPlaylist(plId, listOf(song.id))
            scope.launch { snackbarHostState.showSnackbar("Added to playlist") }
          },
          onSetAsRingtone = ::handleSetRingtone,
          onShareSong = { MediaActionsHelper.shareSong(context, it) },
          onShowSongInfo = { infoSong = it },
          onDeleteSong = ::handleDeleteSong,
        )
      }

      composable(Routes.EQUALIZER) {
        EqualizerScreen(
          effectsState = effectsState,
          onBack = { navController.popBackStack() },
          onToggleEnabled = viewModel.audioEffectsManager::setEnabled,
          onSelectPreset = viewModel.audioEffectsManager::selectPreset,
          onBandLevelChange = viewModel.audioEffectsManager::setBandLevel,
          onBassBoostChange = viewModel.audioEffectsManager::setBassBoost,
          onVirtualizerChange = viewModel.audioEffectsManager::setVirtualizer,
          onReverbPresetChange = viewModel.audioEffectsManager::setReverbPreset,
        )
      }

      composable(Routes.PRIVACY_POLICY) {
        LegalDocumentScreen(
          isPrivacyPolicy = true,
          onBack = { navController.popBackStack() },
        )
      }

      composable(Routes.TERMS_OF_USE) {
        LegalDocumentScreen(
          isPrivacyPolicy = false,
          onBack = { navController.popBackStack() },
        )
      }
    }
  }

  activeOptionsSong?.let { song ->
    SongOptionsBottomSheet(
      song = song,
      playlists = playlists,
      onDismiss = { activeOptionsSong = null },
      onPlayNext = {
        viewModel.playerController.playNextInQueue(song)
        scope.launch { snackbarHostState.showSnackbar("Playing next") }
      },
      onAddToQueue = {
        viewModel.playerController.addToQueueEnd(song)
        scope.launch { snackbarHostState.showSnackbar("Added to queue") }
      },
      onAddToPlaylist = { plId ->
        viewModel.addSongsToPlaylist(plId, listOf(song.id))
        scope.launch { snackbarHostState.showSnackbar("Added to playlist") }
      },
      onSetAsRingtone = { handleSetRingtone(song) },
      onShare = { MediaActionsHelper.shareSong(context, song) },
      onShowInfo = { infoSong = song },
      onDelete = { handleDeleteSong(song) },
    )
  }

  infoSong?.let { song ->
    SongInfoDialog(
      song = song,
      onDismiss = { infoSong = null },
    )
  }

  deleteConfirmSong?.let { song ->
    AlertDialog(
      onDismissRequest = { deleteConfirmSong = null },
      title = { Text("Delete Audio File?") },
      text = { Text("Permanently remove \"${song.title}\" from your device storage?") },
      confirmButton = {
        TextButton(onClick = {
          val target = song
          deleteConfirmSong = null
          viewModel.deleteSongFromDevice(
            context = context,
            song = target,
            launchDeleteRequest = { req -> deleteLauncher.launch(req) },
            onDeleted = { ok ->
              scope.launch {
                snackbarHostState.showSnackbar(if (ok) "Deleted \"${target.title}\"" else "Could not delete file")
              }
            },
          )
        }) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmSong = null }) { Text("Cancel") }
      },
    )
  }

  if (showSleepTimerSheet) {
    SleepTimerSheet(
      sleepTimer = playerState.sleepTimer,
      onDismiss = { showSleepTimerSheet = false },
      onStartTimer = { mins, finishSong ->
        viewModel.playerController.startSleepTimer(mins, finishSong)
      },
      onCancelTimer = {
        viewModel.playerController.cancelSleepTimer()
      },
    )
  }

  addSongsPlaylistId?.let { plId ->
    val existing = if (plId == MainViewModel.FAVORITES_PLAYLIST_ID) {
      favoriteIds
    } else {
      playlistSongsMap[plId].orEmpty().map { it.id }.toSet()
    }
    AddSongsToPlaylistSheet(
      allSongs = songs,
      alreadyInPlaylistIds = existing,
      onDismiss = { addSongsPlaylistId = null },
      onConfirmAdd = { selectedIds ->
        viewModel.addSongsToPlaylist(plId, selectedIds)
        addSongsPlaylistId = null
      },
    )
  }
}
