package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.FolderSummary
import com.example.model.PlaylistUi
import com.example.model.Song
import com.example.model.SortOrder
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
  songs: List<Song>,
  artists: List<ArtistSummary>,
  albums: List<AlbumSummary>,
  folders: List<FolderSummary>,
  playlists: List<PlaylistUi>,
  sortOrder: SortOrder,
  currentSongId: Long?,
  isPlaying: Boolean,
  favoriteIds: Set<Long>,
  onSortOrderChange: (SortOrder) -> Unit,
  onSearchClick: () -> Unit,
  onPlaySongFromList: (List<Song>, Int) -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onSongMoreClick: (Song) -> Unit,
  onArtistClick: (ArtistSummary) -> Unit,
  onAlbumClick: (AlbumSummary) -> Unit,
  onFolderClick: (FolderSummary) -> Unit,
  onPlaylistClick: (PlaylistUi) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onRenamePlaylist: (Long, String) -> Unit,
  onDeletePlaylist: (Long) -> Unit,
  bottomContentPadding: PaddingValues,
) {
  val tabs = listOf("Songs", "Artists", "Albums", "Folders", "Playlists")
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showSortMenu by remember { mutableStateOf(false) }
  var showCreatePlaylistDialog by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<PlaylistUi?>(null) }
  var deleteTarget by remember { mutableStateOf<PlaylistUi?>(null) }

  // Local secondary sort toggles for Artists/Albums/Folders/Playlists
  var reverseSecondary by rememberSaveable { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      TopAppBar(
        title = {
          Text(
            text = "Library",
            style = MaterialTheme.typography.headlineMedium,
          )
        },
        actions = {
          Box {
            IconButton(
              onClick = { showSortMenu = true },
              modifier = Modifier
                .size(48.dp)
                .testTag("library_sort_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort")
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
            ) {
              if (selectedTab == 0) {
                SortOrder.entries.forEach { order ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = if (order == sortOrder) "✓ ${order.label}" else order.label,
                        color = if (order == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      )
                    },
                    onClick = {
                      onSortOrderChange(order)
                      showSortMenu = false
                    },
                  )
                }
              } else {
                DropdownMenuItem(
                  text = { Text(if (!reverseSecondary) "✓ Name (A–Z)" else "Name (A–Z)") },
                  onClick = {
                    reverseSecondary = false
                    showSortMenu = false
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (reverseSecondary) "✓ Name (Z–A)" else "Name (Z–A)") },
                  onClick = {
                    reverseSecondary = true
                    showSortMenu = false
                  },
                )
              }
            }
          }
          IconButton(
            onClick = onSearchClick,
            modifier = Modifier
              .size(48.dp)
              .testTag("library_search_button"),
          ) {
            Icon(Icons.Rounded.Search, contentDescription = "Search library")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )

      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        edgePadding = 16.dp,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.primary,
        divider = {},
      ) {
        tabs.forEachIndexed { index, title ->
          Tab(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            text = {
              Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
              )
            },
            modifier = Modifier.testTag("library_tab_${title.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      val bottomPad = bottomContentPadding.calculateBottomPadding() + 80.dp

      when (selectedTab) {
        0 -> {
          if (songs.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.MusicNote,
              title = "No Songs Yet",
              message = "Songs stored on your device will appear here automatically.",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp).let {
                PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = bottomPad)
              },
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                SongRowItem(
                  title = song.title,
                  artist = song.artist,
                  durationText = formatDuration(song.durationMs),
                  albumArtUri = song.albumArtUri,
                  isCurrentSong = song.id == currentSongId,
                  isPlaying = isPlaying,
                  isFavorite = song.id in favoriteIds,
                  onClick = { onPlaySongFromList(songs, index) },
                  onToggleFavorite = { onToggleFavorite(song.id) },
                  onMoreClick = { onSongMoreClick(song) },
                )
              }
            }
          }
        }

        1 -> {
          val displayArtists = if (reverseSecondary) artists.reversed() else artists
          if (displayArtists.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.Person,
              title = "No Artists",
              message = "Artists from your local music tags will show up here.",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(displayArtists, key = { it.name }) { artist ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onArtistClick(artist) },
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    AlbumArtImage(
                      albumArtUri = artist.albumArtUri,
                      contentDescription = artist.name,
                      modifier = Modifier.size(54.dp),
                      shape = RoundedCornerShape(27.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${artist.songCount} songs • ${artist.albumCount} albums",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        2 -> {
          val displayAlbums = if (reverseSecondary) albums.reversed() else albums
          if (displayAlbums.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.Album,
              title = "No Albums",
              message = "Albums extracted from your audio files will appear here.",
            )
          } else {
            LazyVerticalGrid(
              columns = GridCells.Adaptive(minSize = 156.dp),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
              verticalArrangement = Arrangement.spacedBy(14.dp),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(displayAlbums, key = { "${it.albumId}_${it.name}" }) { album ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onAlbumClick(album) },
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    AlbumArtImage(
                      albumArtUri = album.albumArtUri,
                      contentDescription = album.name,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                      shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                      text = album.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${album.artist} • ${album.songCount} tracks",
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
        }

        3 -> {
          val displayFolders = if (reverseSecondary) folders.reversed() else folders
          if (displayFolders.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.Folder,
              title = "No Folders",
              message = "Folders containing audio tracks will appear here.",
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(displayFolders, key = { it.folderPath }) { folder ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onFolderClick(folder) },
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.size(48.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Rounded.Folder,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = folder.folderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${folder.songCount} songs • ${formatDuration(folder.totalDurationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = folder.folderPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        4 -> {
          val fav = playlists.firstOrNull { it.isBuiltInFavorites }
          val custom = playlists.filter { !it.isBuiltInFavorites }
            .let { if (reverseSecondary) it.reversed() else it }
          val displayPlaylists = listOfNotNull(fav) + custom
          if (displayPlaylists.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Rounded.LibraryMusic,
              title = "No Playlists",
              message = "Create your first playlist to organize your favorite tracks.",
              actionLabel = "Create Playlist",
              onAction = { showCreatePlaylistDialog = true },
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(displayPlaylists, key = { it.id }) { playlist ->
                var showMenu by remember { mutableStateOf(false) }
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPlaylistClick(playlist) },
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (playlist.isBuiltInFavorites) {
                      Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(54.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                          )
                        }
                      }
                    } else if (playlist.previewArtUri != null) {
                      AlbumArtImage(
                        albumArtUri = playlist.previewArtUri,
                        contentDescription = playlist.name,
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(12.dp),
                      )
                    } else {
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(54.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = if (playlist.isBuiltInFavorites) {
                          "${playlist.songCount} favorite songs"
                        } else {
                          "${playlist.songCount} songs"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    if (!playlist.isBuiltInFavorites) {
                      Box {
                        IconButton(
                          onClick = { showMenu = true },
                          modifier = Modifier.size(48.dp),
                        ) {
                          Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options")
                        }
                        DropdownMenu(
                          expanded = showMenu,
                          onDismissRequest = { showMenu = false },
                        ) {
                          DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                            text = { Text("Rename") },
                            onClick = {
                              showMenu = false
                              renameTarget = playlist
                            },
                          )
                          DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            text = { Text("Delete") },
                            onClick = {
                              showMenu = false
                              deleteTarget = playlist
                            },
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    if (selectedTab == 4) {
      ExtendedFloatingActionButton(
        onClick = { showCreatePlaylistDialog = true },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("New Playlist") },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(
            end = 16.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
          )
          .testTag("create_playlist_fab"),
      )
    }
  }

  if (showCreatePlaylistDialog) {
    PlaylistNameDialog(
      title = "New Playlist",
      initialName = "",
      confirmLabel = "Create",
      onDismiss = { showCreatePlaylistDialog = false },
      onConfirm = { name ->
        onCreatePlaylist(name)
        showCreatePlaylistDialog = false
      },
    )
  }

  renameTarget?.let { target ->
    PlaylistNameDialog(
      title = "Rename Playlist",
      initialName = target.name,
      confirmLabel = "Save",
      onDismiss = { renameTarget = null },
      onConfirm = { name ->
        onRenamePlaylist(target.id, name)
        renameTarget = null
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Playlist?") },
      text = { Text("Remove \"${target.name}\"? Your audio files on the device will not be deleted.") },
      confirmButton = {
        TextButton(onClick = {
          onDeletePlaylist(target.id)
          deleteTarget = null
        }) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
fun PlaylistNameDialog(
  title: String,
  initialName: String,
  confirmLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Playlist name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(
        onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
        enabled = name.isNotBlank(),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
