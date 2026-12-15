package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val KsShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

fun buildKsColorScheme(accentTheme: KsAccentTheme, darkTheme: Boolean): ColorScheme {
  return if (darkTheme) {
    darkColorScheme(
      primary = accentTheme.accent,
      onPrimary = accentTheme.onAccent,
      primaryContainer = accentTheme.darkContainer,
      onPrimaryContainer = accentTheme.onDarkContainer,
      secondary = accentTheme.accent,
      onSecondary = accentTheme.onAccent,
      secondaryContainer = CharcoalSurfaceHigh,
      onSecondaryContainer = CharcoalOnSurface,
      tertiary = accentTheme.onDarkContainer,
      onTertiary = accentTheme.darkContainer,
      background = CharcoalBackground,
      onBackground = CharcoalOnSurface,
      surface = CharcoalSurface,
      onSurface = CharcoalOnSurface,
      surfaceVariant = CharcoalSurfaceContainer,
      onSurfaceVariant = CharcoalOnSurfaceVariant,
      surfaceContainerLowest = CharcoalBackground,
      surfaceContainerLow = CharcoalSurfaceLow,
      surfaceContainer = CharcoalSurfaceContainer,
      surfaceContainerHigh = CharcoalSurfaceHigh,
      surfaceContainerHighest = CharcoalSurfaceHighest,
      outline = CharcoalOutline,
      outlineVariant = CharcoalOutlineVariant,
      error = Color(0xFFEF4444),
      onError = Color.White,
    )
  } else {
    lightColorScheme(
      primary = accentTheme.accent,
      onPrimary = accentTheme.onAccent,
      primaryContainer = accentTheme.lightContainer,
      onPrimaryContainer = accentTheme.onLightContainer,
      secondary = accentTheme.accent,
      onSecondary = accentTheme.onAccent,
      secondaryContainer = LightSurfaceHigh,
      onSecondaryContainer = LightOnSurface,
      tertiary = accentTheme.onLightContainer,
      onTertiary = accentTheme.lightContainer,
      background = LightBackground,
      onBackground = LightOnSurface,
      surface = LightSurface,
      onSurface = LightOnSurface,
      surfaceVariant = LightSurfaceContainer,
      onSurfaceVariant = LightOnSurfaceVariant,
      surfaceContainerLowest = Color.White,
      surfaceContainerLow = LightSurfaceLow,
      surfaceContainer = LightSurfaceContainer,
      surfaceContainerHigh = LightSurfaceHigh,
      surfaceContainerHighest = LightSurfaceHighest,
      outline = LightOutline,
      outlineVariant = LightOutlineVariant,
      error = Color(0xFFDC2626),
      onError = Color.White,
    )
  }
}

@Composable
fun KsMusicTheme(
  accentTheme: KsAccentTheme = KsThemes.CoralPulse,
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val colorScheme = buildKsColorScheme(accentTheme = accentTheme, darkTheme = isDark)
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = KsTypography,
    shapes = KsShapes,
    content = content,
  )
}
