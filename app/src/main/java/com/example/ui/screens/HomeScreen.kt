package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Song
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlayingVisualizerBars
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  allSongs: List<Song>,
  recentlyPlayed: List<Song>,
  mostPlayed: List<Song>,
  favorites: List<Song>,
  recentlyAdded: List<Song>,
  currentSongId: Long?,
  isPlaying: Boolean,
  favoriteIds: Set<Long>,
  isScanning: Boolean,
  onShuffleAll: () -> Unit,
  onPlaySongFromList: (List<Song>, Int) -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onSongMoreClick: (Song) -> Unit,
  onSearchClick: () -> Unit,
  onRescanClick: () -> Unit,
  bottomContentPadding: PaddingValues,
) {
  val haptics = LocalHapticFeedback.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    TopAppBar(
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Image(
            painter = painterResource(id = R.drawable.img_ks_music_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(32.dp)
              .clip(RoundedCornerShape(8.dp)),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "KS Music",
            style = MaterialTheme.typography.headlineMedium,
          )
        }
      },
      actions = {
        IconButton(
          onClick = onRescanClick,
          modifier = Modifier
            .size(48.dp)
            .testTag("home_rescan_button"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "Rescan library")
        }
        IconButton(
          onClick = onSearchClick,
          modifier = Modifier
            .size(48.dp)
            .testTag("home_search_button"),
        ) {
          Icon(Icons.Rounded.Search, contentDescription = "Search music")
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    if (isScanning) {
      LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (allSongs.isEmpty() && !isScanning) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(bottom = bottomContentPadding.calculateBottomPadding()),
        contentAlignment = Alignment.Center,
      ) {
        EmptyStateCard(
          icon = Icons.Rounded.LibraryMusic,
          title = "No Audio Files Found",
          message = "Add MP3, FLAC, WAV, AAC, M4A, OGG, or MIDI files to your device and tap Rescan.",
          actionLabel = "Rescan Device",
          onAction = onRescanClick,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          top = 8.dp,
          bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        // Hero Shuffle-All Card
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${allSongs.size} Offline Tracks",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Ready for pure offline listening",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Button(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onShuffleAll()
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("home_shuffle_all_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shuffle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Shuffle All", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }

        // Recently Played (hidden while empty)
        if (recentlyPlayed.isNotEmpty()) {
          item {
            HorizontalSongSection(
              title = "Recently Played",
              songs = recentlyPlayed,
              currentSongId = currentSongId,
              isPlaying = isPlaying,
              onSongClick = { idx -> onPlaySongFromList(recentlyPlayed, idx) },
            )
          }
        }

        // Most Played (hidden while empty)
        if (mostPlayed.isNotEmpty()) {
          item {
            HorizontalSongSection(
              title = "Most Played",
              songs = mostPlayed,
              currentSongId = currentSongId,
              isPlaying = isPlaying,
              onSongClick = { idx -> onPlaySongFromList(mostPlayed, idx) },
            )
          }
        }

        // Favorites (hidden while empty)
        if (favorites.isNotEmpty()) {
          item {
            HorizontalSongSection(
              title = "Favorites",
              songs = favorites,
              currentSongId = currentSongId,
              isPlaying = isPlaying,
              onSongClick = { idx -> onPlaySongFromList(favorites, idx) },
            )
          }
        }

        // Recently Added (hidden while empty)
        if (recentlyAdded.isNotEmpty()) {
          item {
            Column(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "Recently Added",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Column(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                recentlyAdded.take(8).forEachIndexed { index, song ->
                  SongRowItem(
                    title = song.title,
                    artist = song.artist,
                    durationText = formatDuration(song.durationMs),
                    albumArtUri = song.albumArtUri,
                    isCurrentSong = song.id == currentSongId,
                    isPlaying = isPlaying,
                    isFavorite = song.id in favoriteIds,
                    onClick = { onPlaySongFromList(recentlyAdded, index) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onMoreClick = { onSongMoreClick(song) },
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

@Composable
private fun HorizontalSongSection(
  title: String,
  songs: List<Song>,
  currentSongId: Long?,
  isPlaying: Boolean,
  onSongClick: (Int) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(horizontal = 16.dp),
    )
    Spacer(modifier = Modifier.height(10.dp))
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
        val isCurrent = song.id == currentSongId
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSongClick(index) },
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.size(122.dp)) {
              AlbumArtImage(
                albumArtUri = song.albumArtUri,
                contentDescription = "${song.title} art",
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
              )
              if (isCurrent) {
                Surface(
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
                ) {
                  PlayingVisualizerBars(
                    isPlaying = isPlaying,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    maxHeight = 14.dp,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = song.title,
              style = MaterialTheme.typography.titleSmall,
              color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = song.artist,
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
