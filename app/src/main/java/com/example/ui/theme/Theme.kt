package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.core.GameThemePalette
import com.example.core.GameThemes

val LocalGamePalette = staticCompositionLocalOf { GameThemes.classicLight }

private val ArrowEscapeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun ArrowEscapeTheme(
    palette: GameThemePalette = GameThemes.classicLight,
    content: @Composable () -> Unit
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.secondaryText,
            error = palette.error,
            outline = palette.boardGridDot
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.primaryText,
            surface = palette.surface,
            onSurface = palette.primaryText,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.secondaryText,
            error = palette.error,
            outline = palette.boardGridDot
        )
    }

    CompositionLocalProvider(LocalGamePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ArrowEscapeTypography,
            shapes = ArrowEscapeShapes,
            content = content
        )
    }
}
