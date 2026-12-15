package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import com.example.ui.theme.KsThemes
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: UserSettings,
  totalSongsCount: Int,
  discoveredFolders: List<Pair<String, String>>,
  onThemeModeChange: (ThemeMode) -> Unit,
  onThemeColorChange: (String) -> Unit,
  onRescanLibrary: () -> Unit,
  onMinDurationChange: (Int) -> Unit,
  onToggleHiddenFolder: (String) -> Unit,
  onPauseHeadsetUnplugChange: (Boolean) -> Unit,
  onPauseAudioFocusChange: (Boolean) -> Unit,
  onDuckNotificationsChange: (Boolean) -> Unit,
  onResumeHeadsetConnectChange: (Boolean) -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onOpenTerms: () -> Unit,
  bottomContentPadding: PaddingValues,
) {
  var showHideFoldersDialog by remember { mutableStateOf(false) }
  var showMinDurationDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    TopAppBar(
      title = { Text("Settings", style = MaterialTheme.typography.headlineMedium) },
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
      // Appearance: Mode + 10 Color Themes
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                  selected = settings.themeMode == mode,
                  onClick = { onThemeModeChange(mode) },
                  shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                  modifier = Modifier.testTag("theme_mode_${mode.id}"),
                ) {
                  Text(mode.label, style = MaterialTheme.typography.labelLarge)
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Accent Theme", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              KsThemes.all.forEach { theme ->
                val selected = theme.id == settings.themeColorId
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onThemeColorChange(theme.id) }
                    .padding(vertical = 4.dp)
                    .testTag("theme_color_${theme.id}"),
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                      .background(theme.accent)
                      .then(
                        if (selected) {
                          Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else Modifier
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = theme.onAccent,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = theme.name.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // Library
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
              text = "Library",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
            SettingsActionItem(
              icon = Icons.Rounded.Refresh,
              title = "Rescan Music Library",
              subtitle = "$totalSongsCount songs currently indexed",
              onClick = onRescanLibrary,
              testTag = "settings_rescan_button",
            )
            SettingsActionItem(
              icon = Icons.Rounded.Timer,
              title = "Minimum Song Length",
              subtitle = if (settings.minSongDurationSec == 0) {
                "Show all audio files"
              } else {
                "Hide clips shorter than ${settings.minSongDurationSec}s"
              },
              onClick = { showMinDurationDialog = true },
              testTag = "settings_min_duration_button",
            )
            SettingsActionItem(
              icon = Icons.Rounded.FolderOff,
              title = "Hidden Folders",
              subtitle = "${settings.hiddenFolders.size} folders hidden",
              onClick = { showHideFoldersDialog = true },
              testTag = "settings_hidden_folders_button",
            )
          }
        }
      }

      // Headset & Audio Focus
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
              text = "Playback & Audio Focus",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
            SettingsSwitchItem(
              icon = Icons.Rounded.Headphones,
              title = "Pause on Headset Unplug",
              subtitle = "Stop playback when wired headphones disconnect",
              checked = settings.pauseOnHeadsetUnplug,
              onCheckedChange = onPauseHeadsetUnplugChange,
            )
            SettingsSwitchItem(
              icon = Icons.Rounded.Headphones,
              title = "Resume on Headset Connect",
              subtitle = "Automatically resume when wired headphones plug in",
              checked = settings.resumeOnHeadsetConnect,
              onCheckedChange = onResumeHeadsetConnectChange,
            )
            SettingsSwitchItem(
              icon = Icons.Rounded.Info,
              title = "Pause on Calls & Audio Focus",
              subtitle = "Pause automatically for phone calls or other media",
              checked = settings.pauseOnAudioFocusLoss,
              onCheckedChange = onPauseAudioFocusChange,
            )
            SettingsSwitchItem(
              icon = Icons.Rounded.Info,
              title = "Duck for Notifications",
              subtitle = "Temporarily lower music volume for system alerts",
              checked = settings.duckOnNotifications,
              onCheckedChange = onDuckNotificationsChange,
            )
          }
        }
      }

      // About & Legal
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
              text = "About & Legal",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
            SettingsActionItem(
              icon = Icons.Rounded.PrivacyTip,
              title = "Privacy Policy",
              subtitle = "Zero data collection, zero ads, 100% offline",
              onClick = onOpenPrivacyPolicy,
              testTag = "settings_privacy_policy_button",
            )
            SettingsActionItem(
              icon = Icons.Rounded.Description,
              title = "Terms of Use",
              subtitle = "Offline personal playback terms",
              onClick = onOpenTerms,
              testTag = "settings_terms_button",
            )
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
              Text("KS Music • v1.0", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Built by Kundan Sharma • Completely free & ad-free",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }

  if (showMinDurationDialog) {
    val options = listOf(0, 10, 30, 60)
    AlertDialog(
      onDismissRequest = { showMinDurationDialog = false },
      title = { Text("Minimum Song Length") },
      text = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          options.forEach { sec ->
            FilterChip(
              selected = settings.minSongDurationSec == sec,
              onClick = {
                onMinDurationChange(sec)
                showMinDurationDialog = false
              },
              label = { Text(if (sec == 0) "All" else "${sec}s") },
            )
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showMinDurationDialog = false }) { Text("Close") }
      },
    )
  }

  if (showHideFoldersDialog) {
    AlertDialog(
      onDismissRequest = { showHideFoldersDialog = false },
      title = { Text("Hide Folders") },
      text = {
        if (discoveredFolders.isEmpty()) {
          Text("No audio folders found yet.")
        } else {
          Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            discoveredFolders.forEach { (path, name) ->
              val isHidden = path in settings.hiddenFolders
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onToggleHiddenFolder(path) }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = isHidden,
                  onCheckedChange = { onToggleHiddenFolder(path) },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    path,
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
      },
      confirmButton = {
        TextButton(onClick = { showHideFoldersDialog = false }) { Text("Done") }
      },
    )
  }
}

@Composable
private fun SettingsActionItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 18.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SettingsSwitchItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 18.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
  isPrivacyPolicy: Boolean,
  onBack: () -> Unit,
) {
  val title = if (isPrivacyPolicy) "Privacy Policy" else "Terms of Use"
  val sections = if (isPrivacyPolicy) {
    listOf(
      "Zero Data Collection" to "KS Music collects, transmits, sells, or shares zero personal or usage data. All playlists, favorites, play counts, equalizer presets, and Monthly Recap statistics stay strictly on your device.",
      "No Ads & No Trackers" to "KS Music contains zero advertising SDKs, banners, pop-ups, interstitials, analytics libraries, or crash telemetry.",
      "100% Offline Operation" to "KS Music does not request internet access and never connects to remote servers. It only reads audio files already stored on your device.",
      "Permissions Used" to "Audio storage access is used exclusively to scan and play your local music files. System Settings write permission is requested only if you choose to set a song as your device ringtone.",
    )
  } else {
    listOf(
      "Personal Offline Playback" to "KS Music is an offline audio player built by Kundan Sharma for playing music and audio files stored locally on your Android device. It is not a music downloader or streaming service.",
      "User Content" to "You are solely responsible for the audio files stored on your device and for ensuring you have the right to play, share, or assign them as ringtones.",
      "Free & Open Availability" to "KS Music is provided completely free of charge without subscriptions, paywalls, or advertisements.",
      "Disclaimer" to "This software is provided as-is without warranties of any kind. Developer: Kundan Sharma.",
    )
  }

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
      title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      sections.forEach { (heading, body) ->
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(heading, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.height(6.dp))
              Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
    }
  }
}
