package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PlayMode
import com.example.model.SortOrder
import com.example.ui.theme.KsThemes
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ksDataStore: DataStore<Preferences> by preferencesDataStore(name = "ks_music_prefs")

data class UserSettings(
  val themeColorId: String = KsThemes.CoralPulse.id,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val minSongDurationSec: Int = 10,
  val hiddenFolders: Set<String> = emptySet(),
  val pauseOnHeadsetUnplug: Boolean = true,
  val pauseOnAudioFocusLoss: Boolean = true,
  val duckOnNotifications: Boolean = true,
  val resumeOnHeadsetConnect: Boolean = false,
  val sortOrder: SortOrder = SortOrder.TITLE_ASC,
  val playMode: PlayMode = PlayMode.SEQUENTIAL,
  val eqEnabled: Boolean = false,
  val eqPresetName: String = "Normal",
  val eqBandLevels: List<Int> = emptyList(),
  val bassBoostStrength: Int = 0,
  val virtualizerStrength: Int = 0,
  val reverbPreset: Int = 0,
)

data class PlaybackSnapshot(
  val lastSongId: Long = -1L,
  val lastQueueIds: List<Long> = emptyList(),
  val lastPositionMs: Long = 0L,
  val playMode: PlayMode = PlayMode.SEQUENTIAL,
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val THEME_COLOR_ID = stringPreferencesKey("theme_color_id")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
    val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folders")
    val PAUSE_HEADSET_UNPLUG = booleanPreferencesKey("pause_headset_unplug")
    val PAUSE_AUDIO_FOCUS = booleanPreferencesKey("pause_audio_focus")
    val DUCK_NOTIFICATIONS = booleanPreferencesKey("duck_notifications")
    val RESUME_HEADSET_CONNECT = booleanPreferencesKey("resume_headset_connect")
    val SORT_ORDER = stringPreferencesKey("sort_order")
    val PLAY_MODE = stringPreferencesKey("play_mode")
    val LAST_SONG_ID = longPreferencesKey("last_song_id")
    val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
    val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
    val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
    val EQ_BAND_LEVELS = stringPreferencesKey("eq_band_levels")
    val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
    val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
    val REVERB_PRESET = intPreferencesKey("reverb_preset")
  }

  val settingsFlow: Flow<UserSettings> = context.ksDataStore.data.map { prefs ->
    UserSettings(
      themeColorId = prefs[Keys.THEME_COLOR_ID] ?: KsThemes.CoralPulse.id,
      themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.id),
      minSongDurationSec = prefs[Keys.MIN_DURATION_SEC] ?: 10,
      hiddenFolders = prefs[Keys.HIDDEN_FOLDERS] ?: emptySet(),
      pauseOnHeadsetUnplug = prefs[Keys.PAUSE_HEADSET_UNPLUG] ?: true,
      pauseOnAudioFocusLoss = prefs[Keys.PAUSE_AUDIO_FOCUS] ?: true,
      duckOnNotifications = prefs[Keys.DUCK_NOTIFICATIONS] ?: true,
      resumeOnHeadsetConnect = prefs[Keys.RESUME_HEADSET_CONNECT] ?: false,
      sortOrder = runCatching {
        SortOrder.valueOf(prefs[Keys.SORT_ORDER] ?: SortOrder.TITLE_ASC.name)
      }.getOrDefault(SortOrder.TITLE_ASC),
      playMode = runCatching {
        PlayMode.valueOf(prefs[Keys.PLAY_MODE] ?: PlayMode.SEQUENTIAL.name)
      }.getOrDefault(PlayMode.SEQUENTIAL),
      eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
      eqPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "Normal",
      eqBandLevels = prefs[Keys.EQ_BAND_LEVELS]
        ?.split(",")
        ?.mapNotNull { it.toIntOrNull() }
        ?: emptyList(),
      bassBoostStrength = prefs[Keys.BASS_BOOST_STRENGTH] ?: 0,
      virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0,
      reverbPreset = prefs[Keys.REVERB_PRESET] ?: 0,
    )
  }

  suspend fun getPlaybackSnapshot(): PlaybackSnapshot {
    val prefs = context.ksDataStore.data.first()
    val queueIds = prefs[Keys.LAST_QUEUE_IDS]
      ?.split(",")
      ?.mapNotNull { it.toLongOrNull() }
      ?: emptyList()
    val playMode = runCatching {
      PlayMode.valueOf(prefs[Keys.PLAY_MODE] ?: PlayMode.SEQUENTIAL.name)
    }.getOrDefault(PlayMode.SEQUENTIAL)
    return PlaybackSnapshot(
      lastSongId = prefs[Keys.LAST_SONG_ID] ?: -1L,
      lastQueueIds = queueIds,
      lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
      playMode = playMode,
    )
  }

  suspend fun setThemeColor(id: String) {
    context.ksDataStore.edit { it[Keys.THEME_COLOR_ID] = id }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.ksDataStore.edit { it[Keys.THEME_MODE] = mode.id }
  }

  suspend fun setMinSongDurationSec(seconds: Int) {
    context.ksDataStore.edit { it[Keys.MIN_DURATION_SEC] = seconds }
  }

  suspend fun toggleHiddenFolder(folderPath: String) {
    context.ksDataStore.edit { prefs ->
      val current = prefs[Keys.HIDDEN_FOLDERS]?.toMutableSet() ?: mutableSetOf()
      if (!current.add(folderPath)) {
        current.remove(folderPath)
      }
      prefs[Keys.HIDDEN_FOLDERS] = current
    }
  }

  suspend fun setPauseOnHeadsetUnplug(enabled: Boolean) {
    context.ksDataStore.edit { it[Keys.PAUSE_HEADSET_UNPLUG] = enabled }
  }

  suspend fun setPauseOnAudioFocusLoss(enabled: Boolean) {
    context.ksDataStore.edit { it[Keys.PAUSE_AUDIO_FOCUS] = enabled }
  }

  suspend fun setDuckOnNotifications(enabled: Boolean) {
    context.ksDataStore.edit { it[Keys.DUCK_NOTIFICATIONS] = enabled }
  }

  suspend fun setResumeOnHeadsetConnect(enabled: Boolean) {
    context.ksDataStore.edit { it[Keys.RESUME_HEADSET_CONNECT] = enabled }
  }

  suspend fun setSortOrder(order: SortOrder) {
    context.ksDataStore.edit { it[Keys.SORT_ORDER] = order.name }
  }

  suspend fun setPlayMode(mode: PlayMode) {
    context.ksDataStore.edit { it[Keys.PLAY_MODE] = mode.name }
  }

  suspend fun savePlaybackSnapshot(songId: Long, queueIds: List<Long>, positionMs: Long) {
    context.ksDataStore.edit { prefs ->
      prefs[Keys.LAST_SONG_ID] = songId
      prefs[Keys.LAST_QUEUE_IDS] = queueIds.joinToString(",")
      prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }
  }

  suspend fun saveEqualizerSettings(
    enabled: Boolean,
    presetName: String,
    bandLevels: List<Int>,
    bassBoost: Int,
    virtualizer: Int,
    reverbPreset: Int,
  ) {
    context.ksDataStore.edit { prefs ->
      prefs[Keys.EQ_ENABLED] = enabled
      prefs[Keys.EQ_PRESET_NAME] = presetName
      prefs[Keys.EQ_BAND_LEVELS] = bandLevels.joinToString(",")
      prefs[Keys.BASS_BOOST_STRENGTH] = bassBoost
      prefs[Keys.VIRTUALIZER_STRENGTH] = virtualizer
      prefs[Keys.REVERB_PRESET] = reverbPreset
    }
  }
}
