package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.player.AudioEffectsState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
  effectsState: AudioEffectsState,
  onBack: () -> Unit,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectPreset: (String) -> Unit,
  onBandLevelChange: (Int, Int) -> Unit,
  onBassBoostChange: (Int) -> Unit,
  onVirtualizerChange: (Int) -> Unit,
  onReverbPresetChange: (Int) -> Unit,
) {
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
      title = { Text("Equalizer", style = MaterialTheme.typography.headlineMedium) },
      actions = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(end = 12.dp),
        ) {
          Text(
            text = if (effectsState.enabled) "ON" else "OFF",
            style = MaterialTheme.typography.labelLarge,
            color = if (effectsState.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Switch(
            checked = effectsState.enabled,
            onCheckedChange = onToggleEnabled,
            modifier = Modifier.testTag("eq_master_switch"),
          )
        }
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      if (!effectsState.isAvailable) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Start playing a track to bind live hardware audio effects. Any adjustments made now will apply automatically.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
      }

      // Presets row
      item {
        Text("Presets", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(AudioEffectsState.PRESET_NAMES) { preset ->
            FilterChip(
              selected = effectsState.selectedPreset == preset,
              onClick = { onSelectPreset(preset) },
              enabled = effectsState.enabled,
              label = { Text(preset) },
              modifier = Modifier.testTag("eq_preset_${preset.lowercase().replace(" ", "_")}"),
            )
          }
        }
      }

      // 5+ Band Sliders
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Frequency Bands", style = MaterialTheme.typography.titleMedium)
              Text(
                text = effectsState.selectedPreset,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              effectsState.bandCenterFreqsHz.forEachIndexed { idx, freqHz ->
                val levelMb = effectsState.bandLevelsMb.getOrElse(idx) { 0 }
                val db = levelMb / 100f
                val freqLabel = if (freqHz >= 1000) "${freqHz / 1000}kHz" else "${freqHz}Hz"
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = "%+.0fdB".format(db),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (effectsState.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  VerticalEqFader(
                    value = levelMb.toFloat(),
                    minValue = effectsState.minBandLevelMb.toFloat(),
                    maxValue = effectsState.maxBandLevelMb.toFloat(),
                    enabled = effectsState.enabled,
                    onValueChange = { newVal ->
                      onBandLevelChange(idx, newVal.roundToInt())
                    },
                    modifier = Modifier
                      .width(44.dp)
                      .weight(1f),
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = freqLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Bass Boost & Virtualizer
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Bass Boost", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${(effectsState.bassBoostStrength / 10)}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = effectsState.bassBoostStrength.toFloat(),
              onValueChange = { onBassBoostChange(it.roundToInt()) },
              valueRange = 0f..1000f,
              enabled = effectsState.enabled,
              modifier = Modifier.testTag("bass_boost_slider"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Virtualizer", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${(effectsState.virtualizerStrength / 10)}%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = effectsState.virtualizerStrength.toFloat(),
              onValueChange = { onVirtualizerChange(it.roundToInt()) },
              valueRange = 0f..1000f,
              enabled = effectsState.enabled,
              modifier = Modifier.testTag("virtualizer_slider"),
            )
          }
        }
      }

      // Reverb
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text("Reverb Environment", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AudioEffectsState.REVERB_PRESETS.forEach { (presetId, label) ->
                FilterChip(
                  selected = effectsState.reverbPreset == presetId,
                  onClick = { onReverbPresetChange(presetId) },
                  enabled = effectsState.enabled,
                  label = { Text(label) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VerticalEqFader(
  value: Float,
  minValue: Float,
  maxValue: Float,
  enabled: Boolean,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val thumbColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface

  val range = (maxValue - minValue).coerceAtLeast(1f)
  val normalized = ((value - minValue) / range).coerceIn(0f, 1f)

  Box(
    modifier = modifier
      .pointerInput(enabled, minValue, maxValue) {
        if (!enabled) return@pointerInput
        detectTapGestures { offset ->
          val h = size.height.toFloat().coerceAtLeast(1f)
          val frac = 1f - (offset.y / h).coerceIn(0f, 1f)
          onValueChange(minValue + frac * range)
        }
      }
      .pointerInput(enabled, minValue, maxValue) {
        if (!enabled) return@pointerInput
        detectVerticalDragGestures { change, _ ->
          change.consume()
          val h = size.height.toFloat().coerceAtLeast(1f)
          val frac = 1f - (change.position.y / h).coerceIn(0f, 1f)
          onValueChange(minValue + frac * range)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val trackWidth = 6.dp.toPx()
      val centerX = size.width / 2f
      val pad = 12.dp.toPx()
      val usableHeight = (size.height - pad * 2f).coerceAtLeast(1f)

      // Background track
      drawRoundRect(
        color = trackColor,
        topLeft = Offset(centerX - trackWidth / 2f, pad),
        size = Size(trackWidth, usableHeight),
        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
      )

      val thumbY = pad + (1f - normalized) * usableHeight
      val bottomY = pad + usableHeight

      // Active fill
      drawRoundRect(
        color = activeColor,
        topLeft = Offset(centerX - trackWidth / 2f, thumbY),
        size = Size(trackWidth, (bottomY - thumbY).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
      )

      // Thumb
      val outerRadius = 11.dp.toPx()
      val innerRadius = 5.dp.toPx()
      drawCircle(
        color = activeColor,
        radius = outerRadius,
        center = Offset(centerX, thumbY),
      )
      drawCircle(
        color = thumbColor,
        radius = innerRadius,
        center = Offset(centerX, thumbY),
      )
    }
  }
}
