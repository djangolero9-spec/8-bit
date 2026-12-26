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
import com.example.model.RetroPalette
import com.example.model.RetroPalettes
import com.example.model.RetroThemeId

val LocalRetroPalette = staticCompositionLocalOf {
    RetroPalettes.get(RetroThemeId.GAMEBOY, batterySaver = false)
}

private val BitBoyShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(2.dp),
)

@Composable
fun BitBoyTheme(
    themeId: RetroThemeId = RetroThemeId.GAMEBOY,
    batterySaver: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = RetroPalettes.get(themeId, batterySaver)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            tertiary = palette.accent,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.onSurface,
            outline = palette.outline,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            tertiary = palette.accent,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.onSurface,
            outline = palette.outline,
        )
    }

    CompositionLocalProvider(LocalRetroPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BitBoyTypography,
            shapes = BitBoyShapes,
            content = content,
        )
    }
}

val RetroColors: RetroPalette
    @Composable get() = LocalRetroPalette.current
