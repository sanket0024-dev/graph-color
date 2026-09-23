package com.primeacis.citycolor.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalGameTheme = staticCompositionLocalOf { ClassicTheme }

@Composable
fun CityColorTheme(theme: GameTheme, content: @Composable () -> Unit) {
    val colorScheme = if (theme == LightTheme) {
        lightColorScheme(
            primary = theme.accent,
            background = theme.background,
            surface = theme.surface,
            onPrimary = theme.textPrimary,
            onBackground = theme.textPrimary,
            onSurface = theme.textPrimary
        )
    } else {
        darkColorScheme(
            primary = theme.accent,
            background = theme.background,
            surface = theme.surface,
            onPrimary = theme.textPrimary,
            onBackground = theme.textPrimary,
            onSurface = theme.textPrimary
        )
    }

    CompositionLocalProvider(LocalGameTheme provides theme) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
