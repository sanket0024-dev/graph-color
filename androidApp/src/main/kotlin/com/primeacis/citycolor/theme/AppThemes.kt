package com.primeacis.citycolor.theme

import androidx.compose.ui.graphics.Color

/**
 * All colors a screen needs, plus [regionPalette] — the actual fill colors
 * used to paint districts in-game, indexed by the 0-based color id
 * `CityColorGameState` cycles through. Four entries is enough for any level:
 * districts come from a planar map, so by the Four Color Theorem no level
 * ever needs more than 4 (see `ChromaticSolver`/`CityMapGeneratorTest`).
 */
data class GameTheme(
    val name: String,
    val background: Color,
    val surface: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val regionUncolored: Color,
    val regionBorder: Color,
    val regionPalette: List<Color>
)

val ClassicTheme = GameTheme(
    name = "Classic",
    background = Color(0xFF1B140D),
    surface = Color(0xFF2A2015),
    accent = Color(0xFFD9A441),
    textPrimary = Color(0xFFF5EFE3),
    textSecondary = Color(0xFFBBA98A),
    regionUncolored = Color(0xFF3A3020),
    regionBorder = Color(0xFF1B140D),
    regionPalette = listOf(
        Color(0xFFD9A441), // amber
        Color(0xFF6E8B58), // olive green
        Color(0xFFB2543A), // terracotta
        Color(0xFF4A7A96)  // slate blue
    )
)

val NeonTheme = GameTheme(
    name = "Neon",
    background = Color(0xFF05010D),
    surface = Color(0xFF120A29),
    accent = Color(0xFF39FF14),
    textPrimary = Color(0xFFF2F0FF),
    textSecondary = Color(0xFFB39DDB),
    regionUncolored = Color(0xFF1B1240),
    regionBorder = Color(0xFF05010D),
    regionPalette = listOf(
        Color(0xFF39FF14), // green
        Color(0xFFD500F9), // magenta
        Color(0xFF00E5FF), // cyan
        Color(0xFFFF1744)  // red
    )
)

val LightTheme = GameTheme(
    name = "Light",
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    accent = Color(0xFF3949AB),
    textPrimary = Color(0xFF1B1F27),
    textSecondary = Color(0xFF5C6470),
    regionUncolored = Color(0xFFE3E1D8),
    regionBorder = Color(0xFFFFFFFF),
    regionPalette = listOf(
        Color(0xFF3949AB), // indigo
        Color(0xFFE0A324), // gold
        Color(0xFF9FC48F), // sage green
        Color(0xFFC2185B)  // magenta-pink
    )
)

val AllThemes = listOf(ClassicTheme, NeonTheme, LightTheme)

fun themeByName(name: String): GameTheme = AllThemes.firstOrNull { it.name == name } ?: ClassicTheme
