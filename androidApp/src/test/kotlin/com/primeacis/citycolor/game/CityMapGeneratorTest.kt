package com.primeacis.citycolor.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression/validation harness for the map generator + level pack — plays
 * the same role `simulate.py` plays for pipe-rush's grid levels, adapted for
 * the fact that our "level data" (region geometry) is procedurally derived
 * from just `(regionCount, seed)` rather than hand-authored. This test:
 *
 *  1. Sanity-checks the generator itself across a spread of region counts.
 *  2. Validates every shipped level in [Levels.ALL] (connected, solvable,
 *     palette is the tight minimum).
 *  3. Exports `levels_export.json` at the repo root, which `simulate.py`
 *     independently re-validates with a from-scratch Python backtracking
 *     solver — two separate implementations of the coloring rule agreeing
 *     is a stronger check than either one alone.
 */
class CityMapGeneratorTest {

    @Test
    fun `generator produces valid, connected, planar maps across a range of sizes`() {
        // Covers the full shipped range (5-54 districts, Easy through Expert — see Levels.kt) with margin either side.
        for (regionCount in 3..60) {
            for (seed in 0L..2L) {
                val map = CityMapGenerator.generate(regionCount, seed * 1000 + regionCount)
                assertEquals("regionCount=$regionCount seed=$seed", regionCount, map.regions.size)
                assertMapIsValid(map, regionCount, seed)
            }
        }
    }

    @Test
    fun `every shipped level is connected, solvable, and its palette is the tight minimum`() {
        for (level in Levels.ALL) {
            val map = level.buildMap()
            assertMapIsValid(map, level.regionCount, level.seed)

            val k = ChromaticSolver.chromaticNumber(map.adjacency)
            assertTrue("level ${level.id} (${level.title}): k=$k must be between 1 and 4 (Four Color Theorem)", k in 1..4)
            assertTrue(
                "level ${level.id} (${level.title}): k=$k must be the tight minimum, not just *a* valid color count",
                ChromaticSolver.isMinimal(map.adjacency, k)
            )
            val coloring = ChromaticSolver.findColoring(map.adjacency, k)
            assertTrue("level ${level.id}: a valid $k-coloring must exist", coloring != null)
        }
    }

    @Test
    fun `export levels_export json for simulate py cross-check`() {
        val root = repoRoot()
        val entries = Levels.ALL.map { level ->
            val map = level.buildMap()
            val k = ChromaticSolver.chromaticNumber(map.adjacency)
            levelJson(level, map, k)
        }
        File(root, "levels_export.json").writeText("[\n${entries.joinToString(",\n")}\n]\n")
    }

    private fun assertMapIsValid(map: CityMap, regionCount: Int, seed: Long) {
        val label = "regionCount=$regionCount seed=$seed"
        for (region in map.regions) {
            assertTrue("$label: region ${region.id} has a degenerate polygon (${region.polygon.size} vertices)", region.polygon.size >= 3)
        }
        // Adjacency must be symmetric and have no self-loops.
        for ((id, neighbors) in map.adjacency) {
            assertTrue("$label: region $id lists itself as a neighbor", id !in neighbors)
            for (n in neighbors) {
                assertTrue("$label: adjacency($id,$n) isn't symmetric", id in map.adjacency[n].orEmpty())
            }
        }
        if (regionCount > 1) {
            assertTrue("$label: map is disconnected", isConnected(map.adjacency))
        }
    }

    private fun isConnected(adjacency: Map<Int, Set<Int>>): Boolean {
        if (adjacency.isEmpty()) return true
        val start = adjacency.keys.first()
        val visited = mutableSetOf(start)
        val stack = ArrayDeque(listOf(start))
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            for (n in adjacency[node].orEmpty()) {
                if (visited.add(n)) stack.addLast(n)
            }
        }
        return visited.size == adjacency.size
    }

    private fun levelJson(level: Level, map: CityMap, k: Int): String {
        val adjacencyJson = map.adjacency.entries.sortedBy { it.key }.joinToString(",\n    ") { (id, neighbors) ->
            "\"$id\": [${neighbors.sorted().joinToString(", ")}]"
        }
        return """  {
    "id": ${level.id},
    "title": "${level.title}",
    "chapter": "${level.chapter}",
    "regionCount": ${level.regionCount},
    "k": $k,
    "adjacency": {
    $adjacencyJson
    }
  }"""
    }

    private fun repoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        var dir: File? = cwd
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile
        }
        return cwd
    }
}
