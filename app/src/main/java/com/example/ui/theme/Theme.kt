package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumiSortColorScheme =
  darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF052E16),
    secondary = SkyAccent,
    onSecondary = Color(0xFF082F49),
    tertiary = GoldAccent,
    onTertiary = Color(0xFF1F1600),
    background = Color(0xFF111827),
    onBackground = TextPrimary,
    surface = Color(0xFF172242),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = TextMuted,
    outline = PanelBorder,
  )

@Composable
fun LumiSortTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LumiSortColorScheme,
    typography = LumiSortTypography,
    content = content,
  )
}
