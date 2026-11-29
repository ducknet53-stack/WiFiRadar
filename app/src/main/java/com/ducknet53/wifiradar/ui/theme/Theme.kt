package com.ducknet53.wifiradar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NeonCyan = Color(0xFF00E5FF)
val NeonPink = Color(0xFFFF2E9A)
val NeonViolet = Color(0xFF7C4DFF)
val NeonGreen = Color(0xFF00E676)
val DarkBackground = Color(0xFF050510)
val DarkSurface = Color(0xFF0E0E1E)
val DarkSurfaceHigh = Color(0xFF17172E)

private val DarkColors = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color.Black,
    secondary = NeonViolet,
    onSecondary = Color.White,
    tertiary = NeonPink,
    background = DarkBackground,
    onBackground = Color.White,
    surface = DarkSurface,
    onSurface = Color.White,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB0B0C8),
    error = Color(0xFFFF5252)
)

@Composable
fun WiFiRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
