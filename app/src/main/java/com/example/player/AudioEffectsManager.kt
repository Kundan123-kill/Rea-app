package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.example.data.preferences.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class AudioEffectsState(
  val isAvailable: Boolean = false,
  val enabled: Boolean = false,
  val minBandLevelMb: Int = -1500,
  val maxBandLevelMb: Int = 1500,
  val bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
  val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
  val selectedPreset: String = "Normal",
  val bassBoostStrength: Int = 0,
  val virtualizerStrength: Int = 0,
  val reverbPreset: Int = PresetReverb.PRESET_NONE.toInt(),
) {
  companion object {
    val PRESET_NAMES = listOf(
      "Normal",
      "Classical",
      "Dance",
      "Flat",
      "Folk",
      "Heavy Metal",
      "Hip Hop",
      "Jazz",
      "Pop",
      "Rock",
      "Custom",
    )

    val REVERB_PRESETS = listOf(
      PresetReverb.PRESET_NONE.toInt() to "None",
      PresetReverb.PRESET_SMALLROOM.toInt() to "Small Room",
      PresetReverb.PRESET_MEDIUMROOM.toInt() to "Medium Room",
      PresetReverb.PRESET_LARGEROOM.toInt() to "Large Room",
      PresetReverb.PRESET_MEDIUMHALL.toInt() to "Medium Hall",
      PresetReverb.PRESET_LARGEHALL.toInt() to "Large Hall",
      PresetReverb.PRESET_PLATE.toInt() to "Plate",
    )
  }
}

class AudioEffectsManager(
  private val settingsRepository: SettingsRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _state = MutableStateFlow(AudioEffectsState())
  val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

  private var equalizer: Equalizer? = null
  private var bassBoost: BassBoost? = null
  private var virtualizer: Virtualizer? = null
  private var presetReverb: PresetReverb? = null
  private var currentSessionId: Int = 0

  init {
    scope.launch {
      val saved = settingsRepository.settingsFlow.first()
      _state.update {
        it.copy(
          enabled = saved.eqEnabled,
          selectedPreset = saved.eqPresetName,
          bandLevelsMb = if (saved.eqBandLevels.isNotEmpty()) saved.eqBandLevels else it.bandLevelsMb,
          bassBoostStrength = saved.bassBoostStrength,
          virtualizerStrength = saved.virtualizerStrength,
          reverbPreset = saved.reverbPreset,
        )
      }
    }
  }

  fun attachToSession(audioSessionId: Int) {
    if (audioSessionId == 0 || audioSessionId == currentSessionId && equalizer != null) return
    releaseEffects()
    currentSessionId = audioSessionId

    runCatching {
      val eq = Equalizer(0, audioSessionId)
      equalizer = eq
      val numBands = eq.numberOfBands.toInt().coerceAtLeast(5)
      val range = eq.bandLevelRange
      val minMb = range[0].toInt()
      val maxMb = range[1].toInt()
      val freqs = (0 until eq.numberOfBands.toInt()).map { band ->
        eq.getCenterFreq(band.toShort()) / 1000
      }

      val currentSaved = _state.value.bandLevelsMb
      val normalizedLevels = if (currentSaved.size == freqs.size) {
        currentSaved.map { it.coerceIn(minMb, maxMb) }
      } else {
        presetCurveFor(_state.value.selectedPreset, freqs.size, minMb, maxMb)
      }

      _state.update {
        it.copy(
          isAvailable = true,
          minBandLevelMb = minMb,
          maxBandLevelMb = maxMb,
          bandCenterFreqsHz = freqs.ifEmpty { listOf(60, 230, 910, 3600, 14000) },
          bandLevelsMb = normalizedLevels.ifEmpty { List(numBands) { 0 } },
        )
      }
    }.onFailure {
      equalizer = null
      _state.update { it.copy(isAvailable = false) }
    }

    runCatching {
      bassBoost = BassBoost(0, audioSessionId)
    }.onFailure { bassBoost = null }

    runCatching {
      virtualizer = Virtualizer(0, audioSessionId)
    }.onFailure { virtualizer = null }

    runCatching {
      presetReverb = PresetReverb(0, audioSessionId)
    }.onFailure { presetReverb = null }

    applyCurrentEffects()
  }

  fun setEnabled(enabled: Boolean) {
    _state.update { it.copy(enabled = enabled) }
    applyCurrentEffects()
    persistState()
  }

  fun selectPreset(presetName: String) {
    val st = _state.value
    val levels = if (presetName == "Custom") {
      st.bandLevelsMb
    } else {
      presetCurveFor(presetName, st.bandCenterFreqsHz.size, st.minBandLevelMb, st.maxBandLevelMb)
    }
    _state.update {
      it.copy(
        selectedPreset = presetName,
        bandLevelsMb = levels,
      )
    }
    applyCurrentEffects()
    persistState()
  }

  fun setBandLevel(bandIndex: Int, levelMb: Int) {
    val st = _state.value
    if (bandIndex !in st.bandLevelsMb.indices) return
    val clamped = levelMb.coerceIn(st.minBandLevelMb, st.maxBandLevelMb)
    val updated = st.bandLevelsMb.toMutableList().apply { set(bandIndex, clamped) }
    _state.update {
      it.copy(
        selectedPreset = "Custom",
        bandLevelsMb = updated,
      )
    }
    applyCurrentEffects()
    persistState()
  }

  fun setBassBoost(strength: Int) {
    _state.update { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    applyCurrentEffects()
    persistState()
  }

  fun setVirtualizer(strength: Int) {
    _state.update { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }
    applyCurrentEffects()
    persistState()
  }

  fun setReverbPreset(preset: Int) {
    _state.update { it.copy(reverbPreset = preset) }
    applyCurrentEffects()
    persistState()
  }

  private fun applyCurrentEffects() {
    val st = _state.value
    runCatching {
      equalizer?.let { eq ->
        eq.enabled = st.enabled
        val count = eq.numberOfBands.toInt()
        for (i in 0 until count) {
          val level = st.bandLevelsMb.getOrElse(i) { 0 }
            .coerceIn(st.minBandLevelMb, st.maxBandLevelMb)
          eq.setBandLevel(i.toShort(), level.toShort())
        }
      }
    }
    runCatching {
      bassBoost?.let { bb ->
        bb.enabled = st.enabled && st.bassBoostStrength > 0
        if (bb.strengthSupported) {
          bb.setStrength(st.bassBoostStrength.toShort())
        }
      }
    }
    runCatching {
      virtualizer?.let { virt ->
        virt.enabled = st.enabled && st.virtualizerStrength > 0
        if (virt.strengthSupported) {
          virt.setStrength(st.virtualizerStrength.toShort())
        }
      }
    }
    runCatching {
      presetReverb?.let { rev ->
        val active = st.enabled && st.reverbPreset != PresetReverb.PRESET_NONE.toInt()
        rev.enabled = active
        rev.preset = st.reverbPreset.toShort()
      }
    }
  }

  private fun persistState() {
    val st = _state.value
    scope.launch {
      settingsRepository.saveEqualizerSettings(
        enabled = st.enabled,
        presetName = st.selectedPreset,
        bandLevels = st.bandLevelsMb,
        bassBoost = st.bassBoostStrength,
        virtualizer = st.virtualizerStrength,
        reverbPreset = st.reverbPreset,
      )
    }
  }

  fun releaseEffects() {
    runCatching { equalizer?.release() }
    runCatching { bassBoost?.release() }
    runCatching { virtualizer?.release() }
    runCatching { presetReverb?.release() }
    equalizer = null
    bassBoost = null
    virtualizer = null
    presetReverb = null
    currentSessionId = 0
  }

  private fun presetCurveFor(
    presetName: String,
    bandCount: Int,
    minMb: Int,
    maxMb: Int,
  ): List<Int> {
    // Normalized weights from -1.0 to +1.0 across 5 reference bands
    val baseWeights = when (presetName) {
      "Normal" -> listOf(0.20f, 0.0f, 0.0f, 0.0f, 0.20f)
      "Classical" -> listOf(0.35f, 0.20f, -0.15f, 0.25f, 0.30f)
      "Dance" -> listOf(0.45f, 0.0f, 0.15f, 0.30f, 0.10f)
      "Flat" -> listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
      "Folk" -> listOf(0.20f, 0.0f, 0.0f, 0.15f, -0.10f)
      "Heavy Metal" -> listOf(0.30f, 0.10f, 0.55f, 0.20f, 0.0f)
      "Hip Hop" -> listOf(0.40f, 0.25f, 0.0f, 0.10f, 0.25f)
      "Jazz" -> listOf(0.30f, 0.15f, -0.15f, 0.15f, 0.35f)
      "Pop" -> listOf(-0.10f, 0.15f, 0.35f, 0.10f, -0.15f)
      "Rock" -> listOf(0.35f, 0.20f, -0.10f, 0.20f, 0.35f)
      else -> listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
    }

    val halfRange = ((maxMb - minMb) / 2f).coerceAtLeast(1000f)
    val mid = (maxMb + minMb) / 2f

    return (0 until bandCount.coerceAtLeast(5)).map { idx ->
      val pos = if (bandCount <= 1) 0f else idx.toFloat() / (bandCount - 1) * (baseWeights.size - 1)
      val lo = pos.toInt().coerceIn(0, baseWeights.lastIndex)
      val hi = (lo + 1).coerceIn(0, baseWeights.lastIndex)
      val frac = pos - lo
      val weight = baseWeights[lo] * (1f - frac) + baseWeights[hi] * frac
      (mid + weight * halfRange).roundToInt().coerceIn(minMb, maxMb)
    }
  }
}
