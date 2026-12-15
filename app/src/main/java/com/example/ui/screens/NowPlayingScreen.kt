package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlayMode
import com.example.model.PlaylistUi
import com.example.model.Song
import com.example.player.PlayerUiState
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.AnimatedScaleButton
import com.example.ui.components.PlayingVisualizerBars
import com.example.ui.components.formatDuration

@Composable
fun NowPlayingScreen(
  playerState: PlayerUiState,
  favoriteIds: Set<Long>,
  playlists: List<PlaylistUi>,
  onBack: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onRewind10s: () -> Unit,
  onForward10s: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onCyclePlayMode: () -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenSleepTimer: () -> Unit,
  onJumpToQueueIndex: (Int) -> Unit,
  onRemoveFromQueue: (Int) -> Unit,
  onMoveQueueItem: (Int, Int) -> Unit,
  onAddToPlaylist: (Song, Long) -> Unit,
  onSetAsRingtone: (Song) -> Unit,
  onShareSong: (Song) -> Unit,
  onShowSongInfo: (Song) -> Unit,
  onDeleteSong: (Song) -> Unit,
) {
  val song = playerState.currentSong
  val haptics = LocalHapticFeedback.current
  var showMenu by remember { mutableStateOf(false) }
  var showPlaylistSubmenu by remember { mutableStateOf(false) }
  var showQueueSheet by remember { mutableStateOf(false) }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubValue by remember { mutableFloatStateOf(0f) }

  val displayPos = if (isScrubbing) {
    (scrubValue * playerState.durationMs).toLong()
  } else {
    playerState.positionMs
  }
  val sliderProgress = if (isScrubbing) {
    scrubValue
  } else if (playerState.durationMs > 0L) {
    (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
  } else 0f

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .size(48.dp)
            .testTag("now_playing_collapse_button"),
        ) {
          Icon(
            Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Minimize player",
            modifier = Modifier.size(30.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "NOW PLAYING",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          if (song != null) {
            Text(
              text = song.album,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Box {
          IconButton(
            onClick = {
              showPlaylistSubmenu = false
              showMenu = true
            },
            enabled = song != null,
            modifier = Modifier
              .size(48.dp)
              .testTag("now_playing_more_menu"),
          ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
          }
          if (song != null) {
            DropdownMenu(
              expanded = showMenu,
              onDismissRequest = { showMenu = false },
            ) {
              if (!showPlaylistSubmenu) {
                DropdownMenuItem(
                  leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                  text = { Text("Add to Playlist") },
                  onClick = { showPlaylistSubmenu = true },
                )
                DropdownMenuItem(
                  leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null) },
                  text = { Text("Set as Ringtone") },
                  onClick = {
                    showMenu = false
                    onSetAsRingtone(song)
                  },
                )
                DropdownMenuItem(
                  leadingIcon = { Icon(Icons.Rounded.Share, null) },
                  text = { Text("Share Audio") },
                  onClick = {
                    showMenu = false
                    onShareSong(song)
                  },
                )
                DropdownMenuItem(
                  leadingIcon = { Icon(Icons.Rounded.Info, null) },
                  text = { Text("Song Info") },
                  onClick = {
                    showMenu = false
                    onShowSongInfo(song)
                  },
                )
                DropdownMenuItem(
                  leadingIcon = {
                    Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                  },
                  text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                  onClick = {
                    showMenu = false
                    onDeleteSong(song)
                  },
                )
              } else {
                playlists.forEach { pl ->
                  DropdownMenuItem(
                    text = { Text(pl.name) },
                    onClick = {
                      onAddToPlaylist(song, pl.id)
                      showMenu = false
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Large Album Art
      val artScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1f else 0.94f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "art_scale",
      )
      AlbumArtImage(
        albumArtUri = song?.albumArtUri,
        contentDescription = song?.title ?: "Album Art",
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
          .fillMaxWidth(0.86f)
          .aspectRatio(1f)
          .scale(artScale),
      )

      // Title, Artist & Favorite Heart
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = song?.title ?: "Nothing Playing",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = song?.artist ?: "Pick a track from your library",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (song != null) {
          val isFav = song.id in favoriteIds
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleFavorite(song.id)
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("now_playing_favorite_button"),
          ) {
            Icon(
              imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = if (isFav) "Remove favorite" else "Favorite",
              tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }

      // Seek bar with Rewind-10s and Forward-10s on either side
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onRewind10s()
            },
            enabled = song != null,
            modifier = Modifier
              .size(48.dp)
              .testTag("rewind_10s_button"),
          ) {
            Icon(
              Icons.Rounded.Replay10,
              contentDescription = "Rewind 10 seconds",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }

          Slider(
            value = sliderProgress,
            onValueChange = {
              isScrubbing = true
              scrubValue = it
            },
            onValueChangeFinished = {
              isScrubbing = false
              onSeekTo((scrubValue * playerState.durationMs).toLong())
            },
            enabled = song != null && playerState.durationMs > 0L,
            colors = SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
              inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("now_playing_seekbar"),
          )

          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onForward10s()
            },
            enabled = song != null,
            modifier = Modifier
              .size(48.dp)
              .testTag("forward_10s_button"),
          ) {
            Icon(
              Icons.Rounded.Forward10,
              contentDescription = "Forward 10 seconds",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatDuration(displayPos),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatDuration(playerState.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Main Transport Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCyclePlayMode()
          },
          modifier = Modifier
            .size(48.dp)
            .testTag("play_mode_button"),
        ) {
          val (icon, tint) = when (playerState.playMode) {
            PlayMode.SHUFFLE -> Icons.Rounded.Shuffle to MaterialTheme.colorScheme.primary
            PlayMode.LOOP_ONE -> Icons.Rounded.RepeatOne to MaterialTheme.colorScheme.primary
            PlayMode.LOOP_ALL -> Icons.Rounded.Repeat to MaterialTheme.colorScheme.primary
            PlayMode.SEQUENTIAL -> Icons.Rounded.Repeat to MaterialTheme.colorScheme.onSurfaceVariant
          }
          Icon(
            imageVector = icon,
            contentDescription = "Play mode: ${playerState.playMode.label}",
            tint = tint,
          )
        }

        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onPrevious()
          },
          enabled = song != null,
          modifier = Modifier
            .size(56.dp)
            .testTag("previous_button"),
        ) {
          Icon(
            Icons.Rounded.SkipPrevious,
            contentDescription = "Previous track",
            modifier = Modifier.size(36.dp),
          )
        }

        AnimatedScaleButton(
          onClick = onTogglePlayPause,
          modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .testTag("now_playing_play_pause_button"),
        ) {
          Icon(
            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playerState.isPlaying) "Pause" else "Play",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(38.dp),
          )
        }

        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onNext()
          },
          enabled = song != null,
          modifier = Modifier
            .size(56.dp)
            .testTag("next_button"),
        ) {
          Icon(
            Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            modifier = Modifier.size(36.dp),
          )
        }

        // Play mode badge label spacer / quick queue button
        IconButton(
          onClick = { showQueueSheet = true },
          modifier = Modifier
            .size(48.dp)
            .testTag("queue_sheet_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = "Queue",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Utility Shortcuts Bar
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = playerState.playMode.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          IconButton(
            onClick = onOpenSleepTimer,
            modifier = Modifier
              .size(48.dp)
              .testTag("sleep_timer_shortcut"),
          ) {
            BadgedBox(
              badge = {
                if (playerState.sleepTimer.isActive) {
                  Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    val m = (playerState.sleepTimer.remainingSeconds / 60).coerceAtLeast(1)
                    Text("${m}m")
                  }
                }
              },
            ) {
              Icon(
                Icons.Rounded.Bedtime,
                contentDescription = "Sleep timer",
                tint = if (playerState.sleepTimer.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          IconButton(
            onClick = onOpenEqualizer,
            modifier = Modifier
              .size(48.dp)
              .testTag("equalizer_shortcut"),
          ) {
            Icon(
              Icons.Rounded.Equalizer,
              contentDescription = "Equalizer",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }

  if (showQueueSheet) {
    QueueBottomSheet(
      queue = playerState.queue,
      currentIndex = playerState.currentIndex,
      isPlaying = playerState.isPlaying,
      onDismiss = { showQueueSheet = false },
      onJumpToIndex = { idx ->
        onJumpToQueueIndex(idx)
        showQueueSheet = false
      },
      onRemoveAt = onRemoveFromQueue,
      onMoveItem = onMoveQueueItem,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
  queue: List<Song>,
  currentIndex: Int,
  isPlaying: Boolean,
  onDismiss: () -> Unit,
  onJumpToIndex: (Int) -> Unit,
  onRemoveAt: (Int) -> Unit,
  onMoveItem: (Int, Int) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    ) {
      Text(
        text = "Up Next (${queue.size})",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(bottom = 12.dp),
      )
      LazyColumn(
        modifier = Modifier.height(420.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        itemsIndexed(queue, key = { idx, s -> "${idx}_${s.id}" }) { index, item ->
          val isCurrent = index == currentIndex
          Surface(
            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onJumpToIndex(index) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AlbumArtImage(
                albumArtUri = item.albumArtUri,
                contentDescription = item.title,
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(8.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = item.artist,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (isCurrent) {
                PlayingVisualizerBars(isPlaying = isPlaying, maxHeight = 14.dp)
                Spacer(modifier = Modifier.width(6.dp))
              }
              if (index > 0) {
                IconButton(onClick = { onMoveItem(index, index - 1) }, modifier = Modifier.size(36.dp)) {
                  Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                }
              }
              if (index < queue.lastIndex) {
                IconButton(onClick = { onMoveItem(index, index + 1) }, modifier = Modifier.size(36.dp)) {
                  Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                }
              }
              if (!isCurrent) {
                IconButton(onClick = { onRemoveAt(index) }, modifier = Modifier.size(36.dp)) {
                  Icon(Icons.Rounded.Close, "Remove from queue", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
