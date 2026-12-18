package com.rodrigomontenegro.retrorental.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VideoStoreColors = darkColorScheme(
    primary = Color(0xFFFFC857),
    onPrimary = Color(0xFF241A0B),
    secondary = Color(0xFF6DD3CE),
    onSecondary = Color(0xFF071F1E),
    background = Color(0xFF10141C),
    onBackground = Color(0xFFF4EFE2),
    surface = Color(0xFF1A202B),
    onSurface = Color(0xFFF4EFE2),
    surfaceVariant = Color(0xFF272F3D),
    onSurfaceVariant = Color(0xFFC8CED8),
    error = Color(0xFFFF6B6B),
)

@Composable
fun RetroRentalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VideoStoreColors,
        typography = Typography(),
        content = content,
    )
}
