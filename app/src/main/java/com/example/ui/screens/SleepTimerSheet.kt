package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.player.SleepTimerState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
  sleepTimer: SleepTimerState,
  onDismiss: () -> Unit,
  onStartTimer: (minutes: Int, finishCurrentSong: Boolean) -> Unit,
  onCancelTimer: () -> Unit,
) {
  var customMinutes by remember { mutableFloatStateOf(25f) }
  var finishCurrentSong by remember(sleepTimer.finishCurrentSong) {
    mutableStateOf(sleepTimer.finishCurrentSong)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text("Sleep Timer", style = MaterialTheme.typography.headlineSmall)

      if (sleepTimer.isActive) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = if (sleepTimer.waitingForSongEnd) {
                  "Finishing current song..."
                } else {
                  val mins = sleepTimer.remainingSeconds / 60
                  val secs = sleepTimer.remainingSeconds % 60
                  "%02d:%02d remaining".format(mins, secs)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              if (sleepTimer.finishCurrentSong) {
                Text(
                  text = "Will pause after current song finishes",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            OutlinedButton(
              onClick = onCancelTimer,
              modifier = Modifier.testTag("cancel_sleep_timer_button"),
            ) {
              Text("Cancel")
            }
          }
        }
      }

      // Quick Presets
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(15, 30, 45, 60).forEach { mins ->
          FilledTonalButton(
            onClick = {
              onStartTimer(mins, finishCurrentSong)
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("sleep_preset_${mins}m"),
          ) {
            Text("${mins}m")
          }
        }
      }

      // Finish current song toggle
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Finish current song", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Wait for the playing track to end before pausing",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Switch(
            checked = finishCurrentSong,
            onCheckedChange = { finishCurrentSong = it },
            modifier = Modifier.testTag("sleep_finish_song_switch"),
          )
        }
      }

      // Custom minutes
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Custom Duration", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${customMinutes.roundToInt()} min",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Slider(
            value = customMinutes,
            onValueChange = { customMinutes = it },
            valueRange = 5f..120f,
          )
          Button(
            onClick = {
              onStartTimer(customMinutes.roundToInt(), finishCurrentSong)
              onDismiss()
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("start_custom_sleep_timer_button"),
          ) {
            Text("Set Timer for ${customMinutes.roundToInt()} Minutes")
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
