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

import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    secondary = NeonCyanSecondary,
    tertiary = GoldTertiary,
    background = DarkBackground,
    surface = DarkSurface,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onPrimary = DarkBackground,
    onSecondary = DarkBackground,
    error = AccentRed
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    secondary = NeonCyanSecondary,
    tertiary = GoldTertiary,
    background = Color(0xFFF1F5F9), // Slate 100/50 light gray background
    surface = Color(0xFFFFFFFF),    // Pure white for surface
    onBackground = Color(0xFF0F172A), // Dark slate text
    onSurface = Color(0xFF0F172A),    // Dark slate text
    onPrimary = Color.White,
    onSecondary = Color.White,
    error = Color(0xFFEF4444)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false, // Force custom branding colors
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
