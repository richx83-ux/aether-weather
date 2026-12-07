package com.aether.weather.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Scheme = lightColorScheme(
    primary = Cruising67,
    onPrimary = Color.White,
    secondary = Strato67,
    onSecondary = Color.White,
    background = Cloud0,
    onBackground = Ink,
    surface = Color.White.copy(alpha = 0.72f),
    onSurface = Ink,
    onSurfaceVariant = InkMuted
)

@Composable
fun AetherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        typography = AetherTypography,
        content = content
    )
}
