package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val id: String, val label: String) {
  SYSTEM("system", "System"),
  LIGHT("light", "Light"),
  DARK("dark", "Dark");

  companion object {
    fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
  }
}

data class KsAccentTheme(
  val id: String,
  val name: String,
  val accent: Color,
  val onAccent: Color,
  val darkContainer: Color,
  val onDarkContainer: Color,
  val lightContainer: Color,
  val onLightContainer: Color,
)

object KsThemes {
  val CoralPulse = KsAccentTheme(
    id = "coral_pulse",
    name = "Coral Pulse",
    accent = Color(0xFFFF5A36),
    onAccent = Color(0xFFFFFFFF),
    darkContainer = Color(0xFF3E1B14),
    onDarkContainer = Color(0xFFFFB4A1),
    lightContainer = Color(0xFFFFE5DF),
    onLightContainer = Color(0xFF5D1708),
  )

  val EmeraldMint = KsAccentTheme(
    id = "emerald_mint",
    name = "Emerald Mint",
    accent = Color(0xFF10B981),
    onAccent = Color(0xFF032318),
    darkContainer = Color(0xFF0E3327),
    onDarkContainer = Color(0xFF8EF0C9),
    lightContainer = Color(0xFFD9F7EB),
    onLightContainer = Color(0xFF06402B),
  )

  val CobaltSky = KsAccentTheme(
    id = "cobalt_sky",
    name = "Cobalt Sky",
    accent = Color(0xFF3B82F6),
    onAccent = Color(0xFFFFFFFF),
    darkContainer = Color(0xFF162B4E),
    onDarkContainer = Color(0xFFB3CEFF),
    lightContainer = Color(0xFFDCEAFF),
    onLightContainer = Color(0xFF0C2B5E),
  )

  val AmberGold = KsAccentTheme(
    id = "amber_gold",
    name = "Amber Gold",
    accent = Color(0xFFF59E0B),
    onAccent = Color(0xFF261700),
    darkContainer = Color(0xFF3A280A),
    onDarkContainer = Color(0xFFFFD88A),
    lightContainer = Color(0xFFFFF0D1),
    onLightContainer = Color(0xFF4D3100),
  )

  val CrimsonRose = KsAccentTheme(
    id = "crimson_rose",
    name = "Crimson Rose",
    accent = Color(0xFFF43F5E),
    onAccent = Color(0xFFFFFFFF),
    darkContainer = Color(0xFF3F1620),
    onDarkContainer = Color(0xFFFFB3C0),
    lightContainer = Color(0xFFFFE0E6),
    onLightContainer = Color(0xFF5C0C1E),
  )

  val VioletDusk = KsAccentTheme(
    id = "violet_dusk",
    name = "Violet Dusk",
    accent = Color(0xFF8B5CF6),
    onAccent = Color(0xFFFFFFFF),
    darkContainer = Color(0xFF281D48),
    onDarkContainer = Color(0xFFD5C4FF),
    lightContainer = Color(0xFFEDE6FF),
    onLightContainer = Color(0xFF2E1663),
  )

  val CyanWave = KsAccentTheme(
    id = "cyan_wave",
    name = "Cyan Wave",
    accent = Color(0xFF06B6D4),
    onAccent = Color(0xFF00242B),
    darkContainer = Color(0xFF0B313A),
    onDarkContainer = Color(0xFF8CEAFF),
    lightContainer = Color(0xFFD8F7FC),
    onLightContainer = Color(0xFF023842),
  )

  val LimeVolt = KsAccentTheme(
    id = "lime_volt",
    name = "Lime Volt",
    accent = Color(0xFF84CC16),
    onAccent = Color(0xFF172600),
    darkContainer = Color(0xFF24360B),
    onDarkContainer = Color(0xFFCFF58C),
    lightContainer = Color(0xFFEBFAD1),
    onLightContainer = Color(0xFF294200),
  )

  val TealJade = KsAccentTheme(
    id = "teal_jade",
    name = "Teal Jade",
    accent = Color(0xFF14B8A6),
    onAccent = Color(0xFF002420),
    darkContainer = Color(0xFF0C332F),
    onDarkContainer = Color(0xFF8DF2E6),
    lightContainer = Color(0xFFD9F9F5),
    onLightContainer = Color(0xFF043D36),
  )

  val MagentaNeon = KsAccentTheme(
    id = "magenta_neon",
    name = "Magenta Neon",
    accent = Color(0xFFEC4899),
    onAccent = Color(0xFFFFFFFF),
    darkContainer = Color(0xFF3E162B),
    onDarkContainer = Color(0xFFFFB2D8),
    lightContainer = Color(0xFFFFE1F0),
    onLightContainer = Color(0xFF5A0A33),
  )

  val all: List<KsAccentTheme> = listOf(
    CoralPulse,
    EmeraldMint,
    CobaltSky,
    AmberGold,
    CrimsonRose,
    VioletDusk,
    CyanWave,
    LimeVolt,
    TealJade,
    MagentaNeon,
  )

  fun findById(id: String): KsAccentTheme = all.firstOrNull { it.id == id } ?: CoralPulse
}

// Deep charcoal dark surfaces (solid colors, zero gradients)
val CharcoalBackground = Color(0xFF101216)
val CharcoalSurface = Color(0xFF15181F)
val CharcoalSurfaceLow = Color(0xFF181B22)
val CharcoalSurfaceContainer = Color(0xFF1E222B)
val CharcoalSurfaceHigh = Color(0xFF252A35)
val CharcoalSurfaceHighest = Color(0xFF2E3442)
val CharcoalOnSurface = Color(0xFFF3F4F6)
val CharcoalOnSurfaceVariant = Color(0xFFA2A8B4)
val CharcoalOutline = Color(0xFF323846)
val CharcoalOutlineVariant = Color(0xFF242934)

// Clean crisp light surfaces (solid colors, zero gradients)
val LightBackground = Color(0xFFF5F6F8)
val LightSurface = Color(0xFFF5F6F8)
val LightSurfaceLow = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFECEEF2)
val LightSurfaceHigh = Color(0xFFE3E6EC)
val LightSurfaceHighest = Color(0xFFD9DDE5)
val LightOnSurface = Color(0xFF13161C)
val LightOnSurfaceVariant = Color(0xFF5A6170)
val LightOutline = Color(0xFFC5CAD4)
val LightOutlineVariant = Color(0xFFE0E3EA)
