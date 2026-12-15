package com.example.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.LibraryDataRepository
import com.example.model.PlayMode
import com.example.model.Song
import com.example.widget.KsMusicWidgetUpdater
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SleepTimerState(
  val isActive: Boolean = false,
  val totalSeconds: Int = 0,
  val remainingSeconds: Int = 0,
  val finishCurrentSong: Boolean = false,
  val waitingForSongEnd: Boolean = false,
)

data class PlayerUiState(
  val queue: List<Song> = emptyList(),
  val currentIndex: Int = -1,
  val currentSong: Song? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playMode: PlayMode = PlayMode.SEQUENTIAL,
  val sleepTimer: SleepTimerState = SleepTimerState(),
  val errorMessage: String? = null,
)

class MusicPlayerController(
  private val context: Context,
  private val settingsRepository: SettingsRepository,
  private val libraryRepository: LibraryDataRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _uiState = MutableStateFlow(PlayerUiState())
  val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null

  private var positionJob: Job? = null
  private var sleepTimerJob: Job? = null

  private var allLibrarySongsMap: Map<Long, Song> = emptyMap()
  private var restoredOnce = false

  // Active listening session tracker for Monthly Recap & play counts
  private var activeSongForStats: Song? = null
  private var accumulatedPlayMs: Long = 0L
  private var playCountedForSession: Boolean = false
  private var lastTickTimeMs: Long = 0L
  private var snapshotCounter = 0

  fun connect() {
    if (controllerFuture != null) return
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    val future = MediaController.Builder(context, token).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching {
          val ctrl = future.get()
          mediaController = ctrl
          attachControllerListener(ctrl)
          syncFromController(ctrl)
          if (!restoredOnce && allLibrarySongsMap.isNotEmpty() && ctrl.mediaItemCount == 0) {
            scope.launch { restoreLastSessionInternal() }
          }
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  fun updateLibraryCatalog(songs: List<Song>) {
    allLibrarySongsMap = songs.associateBy { it.id }
    val currentQueue = _uiState.value.queue
    if (currentQueue.isEmpty() && !restoredOnce && songs.isNotEmpty()) {
      scope.launch { restoreLastSessionInternal() }
    } else if (currentQueue.isNotEmpty()) {
      // Remove any deleted songs from live queue state
      val validIds = allLibrarySongsMap.keys
      val updatedQueue = currentQueue.mapNotNull { allLibrarySongsMap[it.id] }
      if (updatedQueue.size != currentQueue.size) {
        val currentId = _uiState.value.currentSong?.id
        val newIdx = updatedQueue.indexOfFirst { it.id == currentId }
          .let { if (it >= 0) it else 0.coerceAtMost(updatedQueue.lastIndex) }
        _uiState.update {
          it.copy(
            queue = updatedQueue,
            currentIndex = if (updatedQueue.isEmpty()) -1 else newIdx,
            currentSong = updatedQueue.getOrNull(newIdx),
          )
        }
        if (updatedQueue.isEmpty() || validIds.isEmpty()) {
          mediaController?.clearMediaItems()
        }
      }
    }
  }

  private suspend fun restoreLastSessionInternal() {
    if (restoredOnce) return
    restoredOnce = true
    val snapshot = settingsRepository.getPlaybackSnapshot()
    applyPlayModeToController(snapshot.playMode)
    _uiState.update { it.copy(playMode = snapshot.playMode) }

    if (snapshot.lastQueueIds.isEmpty() || allLibrarySongsMap.isEmpty()) return
    val restoredQueue = snapshot.lastQueueIds.mapNotNull { allLibrarySongsMap[it] }
    if (restoredQueue.isEmpty()) return

    val startIdx = restoredQueue.indexOfFirst { it.id == snapshot.lastSongId }
      .takeIf { it >= 0 } ?: 0
    val startPos = snapshot.lastPositionMs.coerceAtLeast(0L)

    val ctrl = mediaController
    if (ctrl != null && ctrl.mediaItemCount == 0) {
      val mediaItems = restoredQueue.map { it.toMediaItem() }
      ctrl.setMediaItems(mediaItems, startIdx, startPos)
      ctrl.prepare()
      ctrl.pause()
      _uiState.update {
        it.copy(
          queue = restoredQueue,
          currentIndex = startIdx,
          currentSong = restoredQueue[startIdx],
          positionMs = startPos,
          durationMs = restoredQueue[startIdx].durationMs,
          isPlaying = false,
        )
      }
      pushWidgetUpdate()
    }
  }

  private fun attachControllerListener(ctrl: MediaController) {
    ctrl.addListener(object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
          lastTickTimeMs = System.currentTimeMillis()
          startPositionTicker()
        } else {
          flushAccumulatedListeningTime(forceRecord = false)
          stopPositionTicker()
          persistPlaybackSnapshot()
        }
        _uiState.update { it.copy(isPlaying = isPlaying) }
        pushWidgetUpdate()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        flushAccumulatedListeningTime(forceRecord = true)
        val sleep = _uiState.value.sleepTimer
        if (sleep.waitingForSongEnd) {
          ctrl.pause()
          _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
        }
        syncFromController(ctrl)
        persistPlaybackSnapshot()
        pushWidgetUpdate()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED) {
          flushAccumulatedListeningTime(forceRecord = true)
          val sleep = _uiState.value.sleepTimer
          if (sleep.waitingForSongEnd) {
            ctrl.pause()
            _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
          }
        }
        syncFromController(ctrl)
      }
    })
  }

  private fun syncFromController(ctrl: MediaController) {
    val idx = ctrl.currentMediaItemIndex
    val queue = _uiState.value.queue
    val song = queue.getOrNull(idx) ?: ctrl.currentMediaItem?.mediaId?.toLongOrNull()?.let { allLibrarySongsMap[it] }
    if (song != null && activeSongForStats?.id != song.id) {
      activeSongForStats = song
      accumulatedPlayMs = 0L
      playCountedForSession = false
      lastTickTimeMs = System.currentTimeMillis()
    }
    val duration = ctrl.duration.takeIf { it > 0L } ?: song?.durationMs ?: 0L
    _uiState.update {
      it.copy(
        currentIndex = if (queue.isNotEmpty()) idx.coerceIn(0, queue.lastIndex) else -1,
        currentSong = song,
        isPlaying = ctrl.isPlaying,
        positionMs = ctrl.currentPosition.coerceAtLeast(0L),
        durationMs = duration,
      )
    }
  }

  private fun startPositionTicker() {
    positionJob?.cancel()
    positionJob = scope.launch {
      while (true) {
        val ctrl = mediaController
        if (ctrl != null && ctrl.isPlaying) {
          val now = System.currentTimeMillis()
          val delta = (now - lastTickTimeMs).coerceIn(0L, 2000L)
          lastTickTimeMs = now
          accumulatedPlayMs += delta

          val song = _uiState.value.currentSong
          if (song != null && !playCountedForSession && accumulatedPlayMs >= 5000L) {
            playCountedForSession = true
            val chunk = accumulatedPlayMs
            accumulatedPlayMs = 0L
            launch(Dispatchers.IO) {
              libraryRepository.recordListeningSession(
                song = song,
                listenedMs = chunk,
                countAsPlay = true,
              )
            }
          }

          val duration = ctrl.duration.takeIf { it > 0L } ?: song?.durationMs ?: 0L
          _uiState.update {
            it.copy(
              positionMs = ctrl.currentPosition.coerceAtLeast(0L),
              durationMs = duration,
            )
          }

          snapshotCounter++
          if (snapshotCounter % 10 == 0) {
            persistPlaybackSnapshot()
          }
        }
        delay(500L)
      }
    }
  }

  private fun stopPositionTicker() {
    positionJob?.cancel()
    positionJob = null
  }

  private fun flushAccumulatedListeningTime(forceRecord: Boolean) {
    val song = activeSongForStats ?: return
    val delta = accumulatedPlayMs
    if (delta >= 3000L || (forceRecord && delta > 0L && playCountedForSession)) {
      accumulatedPlayMs = 0L
      val shouldCountPlay = !playCountedForSession && delta >= 5000L
      if (shouldCountPlay) playCountedForSession = true
      scope.launch(Dispatchers.IO) {
        libraryRepository.recordListeningSession(
          song = song,
          listenedMs = delta,
          countAsPlay = shouldCountPlay,
        )
      }
    } else if (forceRecord) {
      accumulatedPlayMs = 0L
    }
  }

  fun playSongs(songs: List<Song>, startIndex: Int = 0, forceMode: PlayMode? = null) {
    if (songs.isEmpty()) return
    connect()
    val ctrl = mediaController ?: return
    flushAccumulatedListeningTime(forceRecord = true)

    val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
    val mode = forceMode ?: _uiState.value.playMode
    applyPlayModeToController(mode)

    val mediaItems = songs.map { it.toMediaItem() }
    ctrl.setMediaItems(mediaItems, safeIndex, 0L)
    ctrl.prepare()
    ctrl.play()

    activeSongForStats = songs[safeIndex]
    accumulatedPlayMs = 0L
    playCountedForSession = false
    lastTickTimeMs = System.currentTimeMillis()

    _uiState.update {
      it.copy(
        queue = songs,
        currentIndex = safeIndex,
        currentSong = songs[safeIndex],
        positionMs = 0L,
        durationMs = songs[safeIndex].durationMs,
        playMode = mode,
        isPlaying = true,
      )
    }
    persistPlaybackSnapshot()
    pushWidgetUpdate()
  }

  fun shuffleAll(songs: List<Song>) {
    if (songs.isEmpty()) return
    val shuffled = songs.shuffled()
    playSongs(shuffled, startIndex = 0, forceMode = PlayMode.SHUFFLE)
  }

  fun togglePlayPause() {
    val ctrl = mediaController ?: return
    if (ctrl.mediaItemCount == 0 && _uiState.value.queue.isNotEmpty()) {
      playSongs(_uiState.value.queue, _uiState.value.currentIndex.coerceAtLeast(0))
      return
    }
    if (ctrl.isPlaying) {
      ctrl.pause()
    } else {
      if (ctrl.playbackState == Player.STATE_IDLE) {
        ctrl.prepare()
      }
      ctrl.play()
    }
  }

  fun seekTo(positionMs: Long) {
    val ctrl = mediaController ?: return
    val target = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(0L))
    ctrl.seekTo(target)
    _uiState.update { it.copy(positionMs = target) }
  }

  fun rewind10s() {
    val current = mediaController?.currentPosition ?: _uiState.value.positionMs
    seekTo((current - 10_000L).coerceAtLeast(0L))
  }

  fun forward10s() {
    val current = mediaController?.currentPosition ?: _uiState.value.positionMs
    val max = _uiState.value.durationMs.coerceAtLeast(0L)
    seekTo((current + 10_000L).coerceAtMost(max))
  }

  fun skipNext() {
    val ctrl = mediaController ?: return
    if (ctrl.hasNextMediaItem()) {
      ctrl.seekToNextMediaItem()
    } else if (_uiState.value.queue.isNotEmpty()) {
      ctrl.seekTo(0, 0L)
    }
    if (!ctrl.isPlaying && ctrl.mediaItemCount > 0) {
      ctrl.play()
    }
  }

  fun skipPrevious() {
    val ctrl = mediaController ?: return
    if (ctrl.currentPosition > 3500L) {
      ctrl.seekTo(0L)
    } else if (ctrl.hasPreviousMediaItem()) {
      ctrl.seekToPreviousMediaItem()
    } else {
      ctrl.seekTo(0L)
    }
  }

  fun cyclePlayMode() {
    val next = _uiState.value.playMode.next()
    applyPlayModeToController(next)
    _uiState.update { it.copy(playMode = next) }
    scope.launch { settingsRepository.setPlayMode(next) }
  }

  private fun applyPlayModeToController(mode: PlayMode) {
    val ctrl = mediaController ?: return
    when (mode) {
      PlayMode.SEQUENTIAL -> {
        ctrl.shuffleModeEnabled = false
        ctrl.repeatMode = Player.REPEAT_MODE_OFF
      }
      PlayMode.SHUFFLE -> {
        ctrl.shuffleModeEnabled = true
        ctrl.repeatMode = Player.REPEAT_MODE_ALL
      }
      PlayMode.LOOP_ONE -> {
        ctrl.shuffleModeEnabled = false
        ctrl.repeatMode = Player.REPEAT_MODE_ONE
      }
      PlayMode.LOOP_ALL -> {
        ctrl.shuffleModeEnabled = false
        ctrl.repeatMode = Player.REPEAT_MODE_ALL
      }
    }
  }

  fun jumpToQueueIndex(index: Int) {
    val queue = _uiState.value.queue
    if (index !in queue.indices) return
    val ctrl = mediaController ?: return
    ctrl.seekTo(index, 0L)
    ctrl.prepare()
    ctrl.play()
  }

  fun playNextInQueue(song: Song) {
    val ctrl = mediaController ?: return
    val currentQueue = _uiState.value.queue.toMutableList()
    if (currentQueue.isEmpty()) {
      playSongs(listOf(song), 0)
      return
    }
    val insertPos = (_uiState.value.currentIndex + 1).coerceIn(0, currentQueue.size)
    currentQueue.add(insertPos, song)
    ctrl.addMediaItem(insertPos, song.toMediaItem())
    _uiState.update { it.copy(queue = currentQueue) }
    persistPlaybackSnapshot()
  }

  fun addToQueueEnd(song: Song) {
    val ctrl = mediaController ?: return
    val currentQueue = _uiState.value.queue.toMutableList()
    if (currentQueue.isEmpty()) {
      playSongs(listOf(song), 0)
      return
    }
    currentQueue.add(song)
    ctrl.addMediaItem(song.toMediaItem())
    _uiState.update { it.copy(queue = currentQueue) }
    persistPlaybackSnapshot()
  }

  fun removeFromQueue(index: Int) {
    val ctrl = mediaController ?: return
    val currentQueue = _uiState.value.queue.toMutableList()
    if (index !in currentQueue.indices) return
    currentQueue.removeAt(index)
    ctrl.removeMediaItem(index)
    val newIdx = ctrl.currentMediaItemIndex.let {
      if (currentQueue.isEmpty()) -1 else it.coerceIn(0, currentQueue.lastIndex)
    }
    _uiState.update {
      it.copy(
        queue = currentQueue,
        currentIndex = newIdx,
        currentSong = currentQueue.getOrNull(newIdx),
      )
    }
    persistPlaybackSnapshot()
  }

  fun moveQueueItem(fromIndex: Int, toIndex: Int) {
    val ctrl = mediaController ?: return
    val currentQueue = _uiState.value.queue.toMutableList()
    if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices || fromIndex == toIndex) return
    val moved = currentQueue.removeAt(fromIndex)
    currentQueue.add(toIndex, moved)
    ctrl.moveMediaItem(fromIndex, toIndex)
    val newIdx = ctrl.currentMediaItemIndex.coerceIn(0, currentQueue.lastIndex)
    _uiState.update {
      it.copy(
        queue = currentQueue,
        currentIndex = newIdx,
        currentSong = currentQueue.getOrNull(newIdx),
      )
    }
    persistPlaybackSnapshot()
  }

  fun startSleepTimer(minutes: Int, finishCurrentSong: Boolean) {
    val totalSec = (minutes * 60).coerceAtLeast(10)
    sleepTimerJob?.cancel()
    _uiState.update {
      it.copy(
        sleepTimer = SleepTimerState(
          isActive = true,
          totalSeconds = totalSec,
          remainingSeconds = totalSec,
          finishCurrentSong = finishCurrentSong,
          waitingForSongEnd = false,
        )
      )
    }
    sleepTimerJob = scope.launch {
      var remaining = totalSec
      while (remaining > 0) {
        delay(1000L)
        remaining--
        _uiState.update {
          it.copy(sleepTimer = it.sleepTimer.copy(remainingSeconds = remaining))
        }
      }
      val st = _uiState.value.sleepTimer
      if (st.finishCurrentSong && mediaController?.isPlaying == true) {
        _uiState.update {
          it.copy(sleepTimer = st.copy(waitingForSongEnd = true, remainingSeconds = 0))
        }
      } else {
        mediaController?.pause()
        _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
      }
    }
  }

  fun cancelSleepTimer() {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
  }

  fun notifyPlaybackError(message: String) {
    _uiState.update { it.copy(errorMessage = message) }
  }

  fun clearErrorMessage() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  private fun persistPlaybackSnapshot() {
    val st = _uiState.value
    val songId = st.currentSong?.id ?: -1L
    val queueIds = st.queue.map { it.id }
    val pos = mediaController?.currentPosition ?: st.positionMs
    scope.launch(Dispatchers.IO) {
      settingsRepository.savePlaybackSnapshot(songId, queueIds, pos)
    }
  }

  private fun pushWidgetUpdate() {
    val st = _uiState.value
    scope.launch(Dispatchers.IO) {
      KsMusicWidgetUpdater.updateWidget(
        context = context,
        title = st.currentSong?.title ?: "KS Music",
        artist = st.currentSong?.artist ?: "Tap to play offline music",
        albumArtUri = st.currentSong?.albumArtUri?.toString() ?: "",
        isPlaying = st.isPlaying,
      )
    }
  }

  private fun Song.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
      putLong("song_id", id)
      putLong("album_id", albumId)
    }
    val metadata = MediaMetadata.Builder()
      .setTitle(title)
      .setArtist(artist)
      .setAlbumTitle(album)
      .setArtworkUri(albumArtUri)
      .setExtras(extras)
      .build()
    return MediaItem.Builder()
      .setMediaId(id.toString())
      .setUri(contentUri)
      .setMediaMetadata(metadata)
      .build()
  }
}
