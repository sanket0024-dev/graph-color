package com.primeacis.citycolor.game

/**
 * Backtracking graph-coloring solver. Fine for our small district counts —
 * districts come from a planar Voronoi diagram (§CityMapGenerator), so by
 * the Four Color Theorem [chromaticNumber] never needs to search past k=4,
 * and degree-descending vertex order keeps the backtracking search tiny.
 *
 * This is also the level generator's *guarantee* mechanism: a level's color
 * palette is always exactly `chromaticNumber(map.adjacency)` — never more —
 * per the "always the true minimum, no slack" rules decision in PLAN.md.
 */
object ChromaticSolver {

    /** Minimum number of colors needed to properly color this graph. */
    fun chromaticNumber(adjacency: Map<Int, Set<Int>>): Int {
        val nodeCount = adjacency.size
        if (nodeCount == 0) return 0
        for (k in 1..nodeCount) {
            if (findColoring(adjacency, k) != null) return k
        }
        return nodeCount
    }

    /**
     * A valid coloring using exactly [k] available colors (0-indexed), or
     * null if none exists. Also doubles as the hint-system solver: replay
     * with `k = level.k` starting from the player's partial coloring to
     * suggest a next move (see `ui/GameScreen.kt`'s hint button).
     */
    fun findColoring(adjacency: Map<Int, Set<Int>>, k: Int): Map<Int, Int>? {
        val nodes = adjacency.keys.sortedByDescending { adjacency[it]?.size ?: 0 }
        if (nodes.isEmpty()) return emptyMap()
        if (k <= 0) return null
        val colorOf = HashMap<Int, Int>(nodes.size)

        fun isSafe(node: Int, color: Int): Boolean =
            adjacency[node].orEmpty().none { colorOf[it] == color }

        fun backtrack(pos: Int): Boolean {
            if (pos == nodes.size) return true
            val node = nodes[pos]
            for (color in 0 until k) {
                if (isSafe(node, color)) {
                    colorOf[node] = color
                    if (backtrack(pos + 1)) return true
                    colorOf.remove(node)
                }
            }
            return false
        }

        return if (backtrack(0)) colorOf.toMap() else null
    }

    /** True iff [k] is the tight minimum — no valid coloring exists with `k - 1` colors. */
    fun isMinimal(adjacency: Map<Int, Set<Int>>, k: Int): Boolean =
        k <= 1 || findColoring(adjacency, k - 1) == null

    /**
     * A valid [k]-coloring that keeps every node in [fixed] locked to its
     * given color, or null if the fixed assignment can't be extended to a
     * full valid coloring (including the trivial case of two adjacent fixed
     * nodes sharing a color). Backs the in-game hint system — see
     * `CityColorGameState.hint()`, which passes the player's current
     * district colors as [fixed] so a hint never contradicts progress
     * that's still consistent with some valid solution.
     */
    fun findColoringExtending(adjacency: Map<Int, Set<Int>>, k: Int, fixed: Map<Int, Int>): Map<Int, Int>? {
        val nodes = adjacency.keys.sortedByDescending { adjacency[it]?.size ?: 0 }
        if (nodes.isEmpty()) return emptyMap()
        if (k <= 0) return null
        val colorOf = HashMap<Int, Int>(nodes.size)

        fun isSafe(node: Int, color: Int): Boolean =
            adjacency[node].orEmpty().none { colorOf[it] == color }

        fun backtrack(pos: Int): Boolean {
            if (pos == nodes.size) return true
            val node = nodes[pos]
            val candidates = fixed[node]?.let { listOf(it) } ?: (0 until k)
            for (color in candidates) {
                if (isSafe(node, color)) {
                    colorOf[node] = color
                    if (backtrack(pos + 1)) return true
                    colorOf.remove(node)
                }
            }
            return false
        }

        return if (backtrack(0)) colorOf.toMap() else null
    }
}
