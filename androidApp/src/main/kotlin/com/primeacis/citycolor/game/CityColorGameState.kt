package com.primeacis.citycolor.game

/**
 * Holds the in-progress coloring for one level and enforces the win
 * condition. Plain Kotlin, no Compose dependency — `ui/GameScreen.kt` keeps
 * a Compose-observable mirror in sync after every mutation (same pattern as
 * knight-circuit's `TourState`, adopted specifically to avoid the
 * silent-recompose bug Pipe Rush hit first — see its PLAN.md §4).
 */
class CityColorGameState(val level: Level, val map: CityMap, val colorCount: Int) {
    /** -1 = uncolored, otherwise 0 until `colorCount - 1`. */
    private val _colorOf = IntArray(map.regions.size) { -1 }
    val colorOf: IntArray get() = _colorOf

    var moves: Int = 0
        private set

    /**
     * The region last touched (tapped or hinted). A "move" is counted once
     * per switch of attention to a *different* region, not once per tap —
     * cycling the same untouched-since region through several colors in a
     * row (deciding on its final color) is one move; tapping it again
     * later, after touching some other region in between, is a new move.
     * User-requested behavior change (2026-09-15) — the original "every tap
     * is a move" counted a player cycling through colors on one district as
     * several moves, which didn't match what "move" should mean here.
     */
    private var lastTouchedRegion: Int = -1

    var won: Boolean = false
        private set

    /** Tap a district: cycles it to the next color (wrapping, including back to uncolored). Returns true if this tap won the level. */
    fun tapRegion(regionId: Int): Boolean {
        if (won) return false
        _colorOf[regionId] = (_colorOf[regionId] + 1) % colorCount
        recordTouch(regionId)
        won = checkWin()
        return won
    }

    private fun recordTouch(regionId: Int) {
        if (regionId != lastTouchedRegion) {
            moves++
            lastTouchedRegion = regionId
        }
    }

    private fun checkWin(): Boolean {
        for (regionId in _colorOf.indices) {
            val c = _colorOf[regionId]
            if (c == -1) return false
            for (neighbor in map.adjacency[regionId].orEmpty()) {
                if (_colorOf[neighbor] == c) return false
            }
        }
        return true
    }

    /**
     * Next region+color to set — null once already solved. First tries to
     * *extend* the player's current colors (so a hint never contradicts a
     * district they already placed correctly); only if that's impossible
     * (they've boxed themselves into an unextendable state) does it fall
     * back to an from-scratch solution and point at the first mismatching
     * district, effectively suggesting "reconsider this one."
     */
    fun hint(): Pair<Int, Int>? {
        if (won) return null
        val fixed = _colorOf.indices.filter { _colorOf[it] != -1 }.associateWith { _colorOf[it] }

        val extended = ChromaticSolver.findColoringExtending(map.adjacency, colorCount, fixed)
        if (extended != null) {
            val next = _colorOf.indices.firstOrNull { _colorOf[it] == -1 } ?: return null
            return next to extended.getValue(next)
        }

        val fromScratch = ChromaticSolver.findColoring(map.adjacency, colorCount) ?: return null
        val mismatch = _colorOf.indices.firstOrNull { _colorOf[it] != fromScratch.getValue(it) } ?: return null
        return mismatch to fromScratch.getValue(mismatch)
    }

    /** Applies [hint] directly (counts as touching that region, same rule as [tapRegion]) — mirrors pipe-rush's "auto-completes the next unsolved pipe" hint pattern. Returns true if this won the level. */
    fun applyHint(): Boolean {
        val (regionId, color) = hint() ?: return false
        _colorOf[regionId] = color
        recordTouch(regionId)
        won = checkWin()
        return won
    }
}
