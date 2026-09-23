package com.primeacis.citycolor.game

/**
 * The shipped level pack — 50 levels across 4 chapters. Chapters differ by
 * district count only; the color palette is never a difficulty knob since
 * it's always exactly the level's true chromatic number (never more) — see
 * the rules decision in PLAN.md and `ChromaticSolver`. District count runs
 * 5→54 in lockstep with level id (`regionCount = id + 4`), so difficulty
 * ramps in one continuous line across chapter boundaries rather than
 * resetting at the start of each chapter.
 *
 * All levels are unlocked from the start — no sequential lock/unlock (an
 * earlier version had that; removed at the user's request).
 *
 * Each level just needs a region count and a seed (see [Level.buildMap]) —
 * `CityMapGeneratorTest` regenerates and validates every one of these
 * (connected, solvable, palette size is the tight minimum) as a regression
 * check, same role `simulate.py` plays via the JSON it exports. That test's
 * sanity sweep already covers region counts up to 40 in well under a
 * second with zero failures, so Expert's up-to-54-district levels are
 * known-safe territory, not a leap into the unknown.
 */
object Levels {
    private const val EASY = "Easy"
    private const val MEDIUM = "Medium"
    private const val HARD = "Hard"
    private const val EXPERT = "Expert"

    val CHAPTERS = listOf(EASY, MEDIUM, HARD, EXPERT)

    val ALL: List<Level> = listOf(
        // Easy — 6 levels, 5-10 districts
        Level(1, EASY, "First Blocks", 5, seed(1)),
        Level(2, EASY, "Neighborhood", 6, seed(2)),
        Level(3, EASY, "Corner Lots", 7, seed(3)),
        Level(4, EASY, "Main Street", 8, seed(4)),
        Level(5, EASY, "Old Town", 9, seed(5)),
        Level(6, EASY, "Riverside", 10, seed(6)),

        // Medium — 8 levels, 11-18 districts
        Level(7, MEDIUM, "Downtown", 11, seed(7)),
        Level(8, MEDIUM, "Suburbs", 12, seed(8)),
        Level(9, MEDIUM, "Industrial Park", 13, seed(9)),
        Level(10, MEDIUM, "Harbor District", 14, seed(10)),
        Level(11, MEDIUM, "University Row", 15, seed(11)),
        Level(12, MEDIUM, "Market Square", 16, seed(12)),
        Level(13, MEDIUM, "Arts Quarter", 17, seed(13)),
        Level(14, MEDIUM, "Tech Corridor", 18, seed(14)),

        // Hard — 18 levels, 19-36 districts
        Level(15, HARD, "Financial Center", 19, seed(15)),
        Level(16, HARD, "Uptown Sprawl", 20, seed(16)),
        Level(17, HARD, "Transit Hub", 21, seed(17)),
        Level(18, HARD, "The Grid", 22, seed(18)),
        Level(19, HARD, "Metro Basin", 23, seed(19)),
        Level(20, HARD, "Skyline Heights", 24, seed(20)),
        Level(21, HARD, "Docklands", 25, seed(21)),
        Level(22, HARD, "Central Exchange", 26, seed(22)),
        Level(23, HARD, "North Terminus", 27, seed(23)),
        Level(24, HARD, "South Terminus", 28, seed(24)),
        Level(25, HARD, "East Gate", 29, seed(25)),
        Level(26, HARD, "West Gate", 30, seed(26)),
        Level(27, HARD, "Grand Boulevard", 31, seed(27)),
        Level(28, HARD, "Capital District", 32, seed(28)),
        Level(29, HARD, "Metro Sprawl", 33, seed(29)),
        Level(30, HARD, "Old Quarter Expanded", 34, seed(30)),
        Level(31, HARD, "Riverside Expansion", 35, seed(31)),
        Level(32, HARD, "Greater City", 36, seed(32)),

        // Expert — 18 levels, 37-54 districts. Genuinely brutal: the color
        // count is still only ever 3-4 (Four Color Theorem caps it no
        // matter how large the map gets), so all the difficulty comes from
        // sheer district/border count.
        Level(33, EXPERT, "Megalopolis", 37, seed(33)),
        Level(34, EXPERT, "The Sprawl", 38, seed(34)),
        Level(35, EXPERT, "Continental Hub", 39, seed(35)),
        Level(36, EXPERT, "World Trade Zone", 40, seed(36)),
        Level(37, EXPERT, "Infinite City", 41, seed(37)),
        Level(38, EXPERT, "Labyrinth District", 42, seed(38)),
        Level(39, EXPERT, "The Maze", 43, seed(39)),
        Level(40, EXPERT, "Gridlock", 44, seed(40)),
        Level(41, EXPERT, "Urban Vortex", 45, seed(41)),
        Level(42, EXPERT, "The Colossus", 46, seed(42)),
        Level(43, EXPERT, "Endless Blocks", 47, seed(43)),
        Level(44, EXPERT, "Chromatic Nightmare", 48, seed(44)),
        Level(45, EXPERT, "The Impossible Grid", 49, seed(45)),
        Level(46, EXPERT, "Four Color Hell", 50, seed(46)),
        Level(47, EXPERT, "Beyond the Grid", 51, seed(47)),
        Level(48, EXPERT, "The Final District", 52, seed(48)),
        Level(49, EXPERT, "Ultimate Metropolis", 53, seed(49)),
        Level(50, EXPERT, "City of a Thousand Borders", 54, seed(50))
    )

    fun byId(id: Int): Level? = ALL.firstOrNull { it.id == id }

    private fun seed(levelId: Int): Long = levelId * 1000L + 7L
}
