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
    val regionPalette: List<Color>,
    /** Text/icons drawn on [accent] (e.g. the Play/Next Level buttons) — kept separate from textPrimary since accent isn't always dark-on-light or light-on-dark the same way the background is. */
    val onAccent: Color,
    /** Slow floating orbs drawn by [GameBackground]. */
    val orbColors: List<Color>,
    val isStarry: Boolean = false,
    val isLight: Boolean = false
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
    ),
    onAccent = Color(0xFF1B140D),
    orbColors = listOf(Color(0xFFD9A441), Color(0xFF6E8B58), Color(0xFF4A7A96))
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
    ),
    onAccent = Color(0xFF05010D),
    orbColors = listOf(Color(0xFF39FF14), Color(0xFFD500F9), Color(0xFF00E5FF))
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
    ),
    onAccent = Color(0xFFFFFFFF),
    orbColors = listOf(Color(0xFF3949AB), Color(0xFF0097A7), Color(0xFFC2185B)),
    isLight = true
)

val SunsetTheme = GameTheme(
    name = "Sunset",
    background = Color(0xFF1A0F1F),
    surface = Color(0xFF2B1830),
    accent = Color(0xFFFF7043),
    textPrimary = Color(0xFFFFF3E0),
    textSecondary = Color(0xFFCE93D8),
    regionUncolored = Color(0xFF3A2440),
    regionBorder = Color(0xFF1A0F1F),
    regionPalette = listOf(
        Color(0xFFFF5252), // red
        Color(0xFFFFD54F), // yellow
        Color(0xFF7E57C2), // purple
        Color(0xFF26A69A)  // teal
    ),
    onAccent = Color(0xFF1A0F1F),
    orbColors = listOf(Color(0xFFFF7043), Color(0xFFAB47BC), Color(0xFFEC407A))
)

val OceanTheme = GameTheme(
    name = "Ocean",
    background = Color(0xFF04202B),
    surface = Color(0xFF0A3442),
    accent = Color(0xFF5EE6C5),
    textPrimary = Color(0xFFEAFBFF),
    textSecondary = Color(0xFF9CC7D3),
    regionUncolored = Color(0xFF123B49),
    regionBorder = Color(0xFF04202B),
    regionPalette = listOf(
        Color(0xFF5EE6C5), // teal
        Color(0xFF2D9CDB), // blue
        Color(0xFFFF8A65), // coral
        Color(0xFFFFD54F)  // sandy gold
    ),
    onAccent = Color(0xFF04202B),
    orbColors = listOf(Color(0xFF5EE6C5), Color(0xFF2D9CDB), Color(0xFF1B6F8C))
)

val ForestTheme = GameTheme(
    name = "Forest",
    background = Color(0xFF0F1A12),
    surface = Color(0xFF1B2C1F),
    accent = Color(0xFFA5D66B),
    textPrimary = Color(0xFFF1F7E8),
    textSecondary = Color(0xFFAFC3A2),
    regionUncolored = Color(0xFF263B2B),
    regionBorder = Color(0xFF0F1A12),
    regionPalette = listOf(
        Color(0xFFA5D66B), // lime
        Color(0xFFC9A227), // amber
        Color(0xFF6D4C41), // bark brown
        Color(0xFF4FC3F7)  // sky blue
    ),
    onAccent = Color(0xFF0F1A12),
    orbColors = listOf(Color(0xFFA5D66B), Color(0xFF4E8F5A), Color(0xFFC9A227))
)

val CandyTheme = GameTheme(
    name = "Candy",
    background = Color(0xFFFFF0F6),
    surface = Color(0xFFFFFFFF),
    accent = Color(0xFFC2185B),
    textPrimary = Color(0xFF3B1230),
    textSecondary = Color(0xFF7D4A6C),
    regionUncolored = Color(0xFFF3DCE8),
    regionBorder = Color(0xFFFFFFFF),
    regionPalette = listOf(
        Color(0xFFF48FB1), // pink
        Color(0xFFB39DDB), // lavender
        Color(0xFF81D4FA), // sky blue
        Color(0xFFFFD54F)  // lemon
    ),
    onAccent = Color(0xFFFFFFFF),
    orbColors = listOf(Color(0xFFF48FB1), Color(0xFFB39DDB), Color(0xFF81D4FA)),
    isLight = true
)

val GalaxyTheme = GameTheme(
    name = "Galaxy",
    background = Color(0xFF0A0820),
    surface = Color(0xFF1A1640),
    accent = Color(0xFFFFC857),
    textPrimary = Color(0xFFF4F1FF),
    textSecondary = Color(0xFFB4ADDD),
    regionUncolored = Color(0xFF261F55),
    regionBorder = Color(0xFF0A0820),
    regionPalette = listOf(
        Color(0xFF7C4DFF), // violet
        Color(0xFFFF4FA3), // magenta
        Color(0xFF3DD5F3), // cyan
        Color(0xFFFFC857)  // gold
    ),
    onAccent = Color(0xFF0A0820),
    orbColors = listOf(Color(0xFF7C4DFF), Color(0xFFFF4FA3), Color(0xFF3DD5F3)),
    isStarry = true
)

val AllThemes = listOf(
    ClassicTheme, NeonTheme, LightTheme, SunsetTheme,
    OceanTheme, ForestTheme, CandyTheme, GalaxyTheme
)

fun themeByName(name: String): GameTheme = AllThemes.firstOrNull { it.name == name } ?: ClassicTheme
