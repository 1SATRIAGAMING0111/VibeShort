package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = PrimaryNeon,
  secondary = SecondaryNeon,
  tertiary = AccentBlue,
  background = DarkBg,
  surface = DarkSurface,
  surfaceVariant = DarkSurfaceVariant,
  outline = GrayBorder,
  onPrimary = White,
  onSecondary = DarkBg,
  onBackground = White,
  onSurface = White,
  onSurfaceVariant = GrayText
)

private val LightColorScheme = lightColorScheme(
  primary = PrimaryNeon,
  secondary = SecondaryNeon,
  tertiary = AccentPurple,
  background = LightBg,
  surface = LightSurface,
  onPrimary = White,
  onSecondary = White,
  onBackground = DarkGray,
  onSurface = DarkGray
)

@Composable
fun VibeShortTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false, // Use our brand colors by default for consistent gorgeous vibe!
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}

