package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.LibraryDataRepository
import com.example.model.MonthlyRecapSummary
import com.example.model.RecapRankItem
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapScreen(
  recap: MonthlyRecapSummary,
  onSelectMonth: (String) -> Unit,
  onShareRecapCard: () -> Unit,
  bottomContentPadding: PaddingValues,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    TopAppBar(
      title = { Text("Monthly Recap", style = MaterialTheme.typography.headlineMedium) },
      actions = {
        if (recap.totalPlays > 0) {
          IconButton(
            onClick = onShareRecapCard,
            modifier = Modifier
              .size(48.dp)
              .testTag("share_recap_topbar_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = "Share recap card")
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
        start = 16.dp,
        end = 16.dp,
        top = 8.dp,
        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Month Navigator
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                onSelectMonth(LibraryDataRepository.adjacentYearMonth(recap.yearMonth, -1))
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = recap.monthDisplayLabel,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Stored strictly on this device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                val next = LibraryDataRepository.adjacentYearMonth(recap.yearMonth, 1)
                if (next <= LibraryDataRepository.currentYearMonth()) {
                  onSelectMonth(next)
                }
              },
              enabled = recap.yearMonth < LibraryDataRepository.currentYearMonth(),
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
          }
        }
      }

      if (recap.totalPlays == 0 && recap.totalListeningMs == 0L) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Headphones,
            title = "No Listening Stats Yet",
            message = "Play your offline songs during ${recap.monthDisplayLabel} to unlock top tracks, top artists, badges, and your shareable Recap card.",
          )
        }
      } else {
        // Overview Stats Card
        item {
          val totalMinutes = recap.totalListeningMs / 60000L
          val hours = totalMinutes / 60L
          val mins = totalMinutes % 60L
          val timeFormatted = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RecapMetric("Listening Time", timeFormatted)
                RecapMetric("Total Plays", "${recap.totalPlays}")
                RecapMetric("Unique Songs", "${recap.uniqueSongsCount}")
              }

              Spacer(modifier = Modifier.height(16.dp))

              Button(
                onClick = onShareRecapCard,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("share_recap_card_button"),
              ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Recap as Image", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }

        if (recap.topSongs.isNotEmpty()) {
          item {
            RecapRankingCard(
              title = "Top Songs",
              items = recap.topSongs,
              valueFormatter = { "${it.playCount} plays" },
            )
          }
        }

        if (recap.topArtists.isNotEmpty()) {
          item {
            RecapRankingCard(
              title = "Top Artists",
              items = recap.topArtists,
              valueFormatter = { "${it.totalMinutes.coerceAtLeast(1)}m" },
            )
          }
        }

        if (recap.topAlbums.isNotEmpty()) {
          item {
            RecapRankingCard(
              title = "Top Albums",
              items = recap.topAlbums,
              valueFormatter = { "${it.playCount} plays" },
            )
          }
        }
      }

      // Milestone Badges (always visible so users see goals)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Milestone Badges", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              recap.badges.forEach { badge ->
                Surface(
                  color = if (badge.unlocked) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                      shape = CircleShape,
                      modifier = Modifier.size(40.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = if (badge.unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                          contentDescription = null,
                          tint = if (badge.unlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (badge.unlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = badge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (badge.unlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Text(
                      text = if (badge.unlocked) "Unlocked" else badge.progressText,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun RecapMetric(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun RecapRankingCard(
  title: String,
  items: List<RecapRankItem>,
  valueFormatter: (RecapRankItem) -> String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleLarge)
      items.forEachIndexed { idx, item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "#${idx + 1}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(32.dp),
          )
          AlbumArtImage(
            albumArtUri = item.albumArtUri,
            contentDescription = item.title,
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(10.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = item.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = valueFormatter(item),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}
