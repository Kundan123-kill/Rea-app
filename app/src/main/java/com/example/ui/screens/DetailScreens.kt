package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.PlaylistUi
import com.example.model.Song
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration
import com.example.util.MediaActionsHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
  title: String,
  subtitle: String,
  headerArtUri: Uri?,
  songs: List<Song>,
  currentSongId: Long?,
  isPlaying: Boolean,
  favoriteIds: Set<Long>,
  isPlaylist: Boolean = false,
  isCustomPlaylist: Boolean = false,
  onBack: () -> Unit,
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onPlaySongAt: (Int) -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onSongMoreClick: (Song) -> Unit,
  onAddSongsToPlaylist: (() -> Unit)? = null,
  onRemoveFromPlaylist: ((Long) -> Unit)? = null,
  onMovePlaylistSong: ((Int, Int) -> Unit)? = null,
  bottomContentPadding: PaddingValues,
) {
  val haptics = LocalHapticFeedback.current
  var draggedIndex by remember { mutableStateOf<Int?>(null) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    TopAppBar(
      navigationIcon = {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
      },
      title = {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      actions = {
        if (onAddSongsToPlaylist != null) {
          IconButton(
            onClick = onAddSongsToPlaylist,
            modifier = Modifier
              .size(48.dp)
              .testTag("add_songs_to_playlist_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add songs")
          }
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 12.dp,
        end = 12.dp,
        top = 8.dp,
        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              AlbumArtImage(
                albumArtUri = headerArtUri,
                contentDescription = title,
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(16.dp),
              )
              Spacer(modifier = Modifier.width(16.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val totalDur = songs.sumOf { it.durationMs }
                Text(
                  text = "$subtitle • ${songs.size} songs • ${formatDuration(totalDur)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isCustomPlaylist && songs.size > 1) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Hold & drag handle or use arrows to reorder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            if (songs.isNotEmpty()) {
              Spacer(modifier = Modifier.height(16.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Button(
                  onClick = onPlayAll,
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_play_button"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Play", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                  onClick = onShuffleAll,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("detail_shuffle_button"),
                ) {
                  Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }
      }

      if (songs.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.MusicNote,
            title = if (isPlaylist) "Playlist Is Empty" else "No Tracks Found",
            message = if (isPlaylist) {
              "Add songs from your library to build this mix."
            } else {
              "No matching audio files were found here."
            },
            actionLabel = if (onAddSongsToPlaylist != null) "Add Songs" else null,
            onAction = onAddSongsToPlaylist,
          )
        }
      } else {
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
          val isDragging = draggedIndex == index
          SongRowItem(
            title = song.title,
            artist = song.artist,
            durationText = formatDuration(song.durationMs),
            albumArtUri = song.albumArtUri,
            isCurrentSong = song.id == currentSongId,
            isPlaying = isPlaying,
            isFavorite = song.id in favoriteIds,
            onClick = { onPlaySongAt(index) },
            onToggleFavorite = if (isCustomPlaylist) null else {
              { onToggleFavorite(song.id) }
            },
            onMoreClick = { onSongMoreClick(song) },
            leadingContent = if (isCustomPlaylist) {
              {
                Icon(
                  imageVector = Icons.Rounded.DragHandle,
                  contentDescription = "Drag to reorder",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier
                    .size(24.dp)
                    .pointerInput(index, songs.size) {
                      detectDragGesturesAfterLongPress(
                        onDragStart = {
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          draggedIndex = index
                          dragOffsetY = 0f
                        },
                        onDragEnd = {
                          draggedIndex = null
                          dragOffsetY = 0f
                        },
                        onDragCancel = {
                          draggedIndex = null
                          dragOffsetY = 0f
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          dragOffsetY += dragAmount.y
                          val thresholdPx = 110f
                          val currentIdx = draggedIndex ?: return@detectDragGesturesAfterLongPress
                          if (dragOffsetY > thresholdPx && currentIdx < songs.lastIndex) {
                            onMovePlaylistSong?.invoke(currentIdx, currentIdx + 1)
                            draggedIndex = currentIdx + 1
                            dragOffsetY -= thresholdPx
                          } else if (dragOffsetY < -thresholdPx && currentIdx > 0) {
                            onMovePlaylistSong?.invoke(currentIdx, currentIdx - 1)
                            draggedIndex = currentIdx - 1
                            dragOffsetY += thresholdPx
                          }
                        },
                      )
                    },
                )
              }
            } else null,
            trailingExtra = if (isCustomPlaylist) {
              {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (index > 0) {
                    IconButton(
                      onClick = { onMovePlaylistSong?.invoke(index, index - 1) },
                      modifier = Modifier.size(36.dp),
                    ) {
                      Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Move up",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  if (index < songs.lastIndex) {
                    IconButton(
                      onClick = { onMovePlaylistSong?.invoke(index, index + 1) },
                      modifier = Modifier.size(36.dp),
                    ) {
                      Icon(
                        Icons.Rounded.ArrowDownward,
                        contentDescription = "Move down",
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                  IconButton(
                    onClick = { onRemoveFromPlaylist?.invoke(song.id) },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(
                      Icons.Rounded.RemoveCircleOutline,
                      contentDescription = "Remove from playlist",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            } else null,
            modifier = Modifier
              .zIndex(if (isDragging) 1f else 0f)
              .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
              },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongsToPlaylistSheet(
  allSongs: List<Song>,
  alreadyInPlaylistIds: Set<Long>,
  onDismiss: () -> Unit,
  onConfirmAdd: (List<Long>) -> Unit,
) {
  val selectedIds = remember { mutableStateListOf<Long>() }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Add Songs", style = MaterialTheme.typography.headlineSmall)
        Button(
          onClick = { onConfirmAdd(selectedIds.toList()) },
          enabled = selectedIds.isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add (${selectedIds.size})")
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      if (allSongs.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Rounded.MusicNote,
          title = "No Songs Available",
          message = "Scan your device audio first.",
        )
      } else {
        LazyColumn(
          modifier = Modifier.height(420.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          items(allSongs, key = { it.id }) { song ->
            val alreadyAdded = song.id in alreadyInPlaylistIds
            val isChecked = alreadyAdded || song.id in selectedIds
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !alreadyAdded) {
                  if (song.id in selectedIds) selectedIds.remove(song.id) else selectedIds.add(song.id)
                }
                .padding(vertical = 8.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = isChecked,
                enabled = !alreadyAdded,
                onCheckedChange = { checked ->
                  if (checked) selectedIds.add(song.id) else selectedIds.remove(song.id)
                },
              )
              AlbumArtImage(
                albumArtUri = song.albumArtUri,
                contentDescription = song.title,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(10.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = song.title,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (alreadyAdded) "${song.artist} • Already added" else song.artist,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOptionsBottomSheet(
  song: Song,
  playlists: List<PlaylistUi>,
  onDismiss: () -> Unit,
  onPlayNext: () -> Unit,
  onAddToQueue: () -> Unit,
  onAddToPlaylist: (Long) -> Unit,
  onSetAsRingtone: () -> Unit,
  onShare: () -> Unit,
  onShowInfo: () -> Unit,
  onDelete: () -> Unit,
) {
  var showPlaylistPicker by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AlbumArtImage(
          albumArtUri = song.albumArtUri,
          contentDescription = song.title,
          modifier = Modifier.size(52.dp),
          shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = song.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${song.artist} • ${song.album}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      if (!showPlaylistPicker) {
        SheetActionRow(Icons.Rounded.QueuePlayNext, "Play Next") {
          onPlayNext()
          onDismiss()
        }
        SheetActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue") {
          onAddToQueue()
          onDismiss()
        }
        SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") {
          showPlaylistPicker = true
        }
        SheetActionRow(Icons.Rounded.NotificationsActive, "Set as Ringtone") {
          onSetAsRingtone()
          onDismiss()
        }
        SheetActionRow(Icons.Rounded.Share, "Share Audio File") {
          onShare()
          onDismiss()
        }
        SheetActionRow(Icons.Rounded.Info, "Song Info") {
          onShowInfo()
          onDismiss()
        }
        SheetActionRow(
          icon = Icons.Rounded.Delete,
          label = "Delete from Device",
          isDestructive = true,
        ) {
          onDelete()
          onDismiss()
        }
      } else {
        Text(
          text = "Select Playlist",
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        playlists.forEach { playlist ->
          SheetActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, playlist.name) {
            onAddToPlaylist(playlist.id)
            onDismiss()
          }
        }
      }
    }
  }
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  isDestructive: Boolean = false,
  onClick: () -> Unit,
) {
  val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.width(16.dp))
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
  }
}

@Composable
fun SongInfoDialog(
  song: Song,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Song Details", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoRow("Title", song.title)
        InfoRow("Artist", song.artist)
        InfoRow("Album", song.album)
        InfoRow("Duration", formatDuration(song.durationMs))
        InfoRow("Format", song.mimeType)
        InfoRow("Size", MediaActionsHelper.formatFileSize(song.sizeBytes))
        InfoRow("Folder", song.folderName)
        InfoRow("Path", song.dataPath.ifBlank { song.contentUri.toString() })
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun InfoRow(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
