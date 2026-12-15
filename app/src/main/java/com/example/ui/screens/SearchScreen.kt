package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.Song
import com.example.ui.SearchResults
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
  recentSearches: List<String>,
  currentSongId: Long?,
  isPlaying: Boolean,
  favoriteIds: Set<Long>,
  onQuery: (String) -> SearchResults,
  onSaveSearch: (String) -> Unit,
  onRemoveRecentSearch: (String) -> Unit,
  onClearRecentSearches: () -> Unit,
  onPlaySongFromResults: (List<Song>, Int) -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onSongMoreClick: (Song) -> Unit,
  onArtistClick: (ArtistSummary) -> Unit,
  onAlbumClick: (AlbumSummary) -> Unit,
  onBack: () -> Unit,
  bottomContentPadding: PaddingValues,
) {
  var query by rememberSaveable { mutableStateOf("") }
  val results = remember(query) { onQuery(query) }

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
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search songs, artists, albums...") },
          singleLine = true,
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(onClick = { query = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { onSaveSearch(query) }),
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = 8.dp)
            .testTag("search_input"),
        )
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 12.dp,
        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (query.isBlank()) {
        if (recentSearches.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Search,
              title = "Find Your Music",
              message = "Search instantly across offline songs, artists, and albums.",
            )
          }
        } else {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Recent Searches",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              TextButton(
                onClick = onClearRecentSearches,
                modifier = Modifier.testTag("clear_recent_searches_button"),
              ) {
                Text("Clear All")
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              recentSearches.forEach { term ->
                InputChip(
                  selected = false,
                  onClick = { query = term },
                  label = { Text(term) },
                  leadingIcon = {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                  },
                  trailingIcon = {
                    Icon(
                      Icons.Rounded.Close,
                      contentDescription = "Remove",
                      modifier = Modifier
                        .size(16.dp)
                        .clickable { onRemoveRecentSearch(term) },
                    )
                  },
                )
              }
            }
          }
        }
      } else if (results.songs.isEmpty() && results.artists.isEmpty() && results.albums.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.SearchOff,
            title = "No Matches",
            message = "No songs, artists, or albums matched \"$query\".",
          )
        }
      } else {
        if (results.songs.isNotEmpty()) {
          item {
            Text(
              text = "Songs (${results.songs.size})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          itemsIndexed(results.songs, key = { _, s -> "song_${s.id}" }) { index, song ->
            SongRowItem(
              title = song.title,
              artist = song.artist,
              durationText = formatDuration(song.durationMs),
              albumArtUri = song.albumArtUri,
              isCurrentSong = song.id == currentSongId,
              isPlaying = isPlaying,
              isFavorite = song.id in favoriteIds,
              onClick = {
                onSaveSearch(query)
                onPlaySongFromResults(results.songs, index)
              },
              onToggleFavorite = { onToggleFavorite(song.id) },
              onMoreClick = { onSongMoreClick(song) },
            )
          }
        }

        if (results.artists.isNotEmpty()) {
          item {
            Text(
              text = "Artists (${results.artists.size})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(results.artists, key = { "artist_${it.name}" }) { artist ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSaveSearch(query)
                  onArtistClick(artist)
                },
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AlbumArtImage(
                  albumArtUri = artist.albumArtUri,
                  contentDescription = artist.name,
                  modifier = Modifier.size(46.dp),
                  shape = RoundedCornerShape(23.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    "${artist.songCount} songs • ${artist.albumCount} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        if (results.albums.isNotEmpty()) {
          item {
            Text(
              text = "Albums (${results.albums.size})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(results.albums, key = { "album_${it.albumId}_${it.name}" }) { album ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSaveSearch(query)
                  onAlbumClick(album)
                },
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AlbumArtImage(
                  albumArtUri = album.albumArtUri,
                  contentDescription = album.name,
                  modifier = Modifier.size(46.dp),
                  shape = RoundedCornerShape(10.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    "${album.artist} • ${album.songCount} tracks",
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
  }
}
