package com.rafi.pblocker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import com.rafi.pblocker.ui.design.LocalTactilePalette
import com.rafi.pblocker.ui.design.TactilePalettes

private val TactileLightScheme = lightColorScheme(
    primary = TactilePalettes.Light.charcoal,
    onPrimary = TactilePalettes.Light.onCharcoal,
    secondary = TactilePalettes.Light.orange,
    onSecondary = Color.White,
    error = TactilePalettes.Light.orange,
    background = TactilePalettes.Light.canvas,
    onBackground = TactilePalettes.Light.textPrimary,
    surface = TactilePalettes.Light.surface,
    onSurface = TactilePalettes.Light.textPrimary,
    surfaceVariant = TactilePalettes.Light.insetTrack,
    onSurfaceVariant = TactilePalettes.Light.textSecondary,
    outline = TactilePalettes.Light.outline
)

private val TactileDarkScheme = darkColorScheme(
    primary = TactilePalettes.Dark.charcoal,
    onPrimary = TactilePalettes.Dark.onCharcoal,
    secondary = TactilePalettes.Dark.orange,
    onSecondary = Color.White,
    error = TactilePalettes.Dark.orange,
    background = TactilePalettes.Dark.canvas,
    onBackground = TactilePalettes.Dark.textPrimary,
    surface = TactilePalettes.Dark.surface,
    onSurface = TactilePalettes.Dark.textPrimary,
    surfaceVariant = TactilePalettes.Dark.insetTrack,
    onSurfaceVariant = TactilePalettes.Dark.textSecondary,
    outline = TactilePalettes.Dark.outline
)

@Composable
fun PblockerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) TactilePalettes.Dark else TactilePalettes.Light
    val scheme = if (darkTheme) TactileDarkScheme else TactileLightScheme

    CompositionLocalProvider(LocalTactilePalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
