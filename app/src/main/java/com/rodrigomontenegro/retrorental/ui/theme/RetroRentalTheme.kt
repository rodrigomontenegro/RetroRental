package com.rodrigomontenegro.retrorental.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.rodrigomontenegro.retrorental.data.theme.BuiltInThemes
import com.rodrigomontenegro.retrorental.data.theme.ThemeDefinition

@Composable
fun RetroRentalTheme(
    theme: ThemeDefinition = BuiltInThemes.videoStore,
    content: @Composable () -> Unit,
) {
    val primary = theme.primary.color()
    val secondary = theme.secondary.color()
    val background = theme.background.color()
    val surface = theme.surface.color()
    val surfaceVariant = theme.surfaceVariant.color()
    val text = theme.text.color()
    val mutedText = theme.mutedText.color()
    val error = theme.error.color()

    val scheme = if (theme.dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = primary.contrastColor(),
            secondary = secondary,
            onSecondary = secondary.contrastColor(),
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = mutedText,
            error = error,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = primary.contrastColor(),
            secondary = secondary,
            onSecondary = secondary.contrastColor(),
            background = background,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = mutedText,
            error = error,
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content,
    )
}

private fun String.color(): Color = Color(AndroidColor.parseColor(this))

private fun Color.contrastColor(): Color =
    if (luminance() > 0.48f) Color(0xFF15110C) else Color(0xFFF9F6EF)
