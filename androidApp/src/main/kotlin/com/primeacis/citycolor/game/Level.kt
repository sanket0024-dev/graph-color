package com.primeacis.citycolor.game

/**
 * A level is just enough to deterministically reproduce its map — the
 * [CityMap] itself (districts, borders) and its palette size are always
 * derived at load time via [buildMap] and [ChromaticSolver.chromaticNumber],
 * never stored. Same `(regionCount, seed)` always reproduces the exact same
 * map and the exact same tight-minimum color count, so there's nothing to
 * hand-verify or keep in sync — see `CityMapGeneratorTest` for the
 * regression check that this holds for every level in [Levels.ALL].
 */
data class Level(
    val id: Int,
    val chapter: String,
    val title: String,
    val regionCount: Int,
    val seed: Long
) {
    /** Unique key `HighScoreManager` stores best-moves/best-time under for this level. */
    val scoreKey: String get() = "level_$id"

    fun buildMap(): CityMap = CityMapGenerator.generate(regionCount, seed)
}
