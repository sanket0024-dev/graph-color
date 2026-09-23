package com.primeacis.citycolor.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromaticSolverTest {

    @Test
    fun `triangle needs exactly 3 colors`() {
        // 0-1-2 all mutually adjacent
        val adjacency = mapOf(0 to setOf(1, 2), 1 to setOf(0, 2), 2 to setOf(0, 1))
        assertEquals(3, ChromaticSolver.chromaticNumber(adjacency))
        assertNull(ChromaticSolver.findColoring(adjacency, 2))
        assertNotNull(ChromaticSolver.findColoring(adjacency, 3))
    }

    @Test
    fun `bipartite graph needs exactly 2 colors`() {
        // 0-1, 1-2, 2-3, 3-0 (a 4-cycle — bipartite)
        val adjacency = mapOf(0 to setOf(1, 3), 1 to setOf(0, 2), 2 to setOf(1, 3), 3 to setOf(2, 0))
        assertEquals(2, ChromaticSolver.chromaticNumber(adjacency))
    }

    @Test
    fun `K4 (complete graph on 4 nodes) needs exactly 4 colors`() {
        val nodes = 0..3
        val adjacency = nodes.associateWith { i -> nodes.filter { it != i }.toSet() }
        assertEquals(4, ChromaticSolver.chromaticNumber(adjacency))
    }

    @Test
    fun `disconnected graph needs only as many colors as its densest component`() {
        // triangle (0,1,2) plus an isolated pair (3-4)
        val adjacency = mapOf(
            0 to setOf(1, 2), 1 to setOf(0, 2), 2 to setOf(0, 1),
            3 to setOf(4), 4 to setOf(3)
        )
        assertEquals(3, ChromaticSolver.chromaticNumber(adjacency))
    }

    @Test
    fun `single isolated node needs 1 color`() {
        assertEquals(1, ChromaticSolver.chromaticNumber(mapOf(0 to emptySet())))
    }

    @Test
    fun `isMinimal is true at the true chromatic number and false above it`() {
        val adjacency = mapOf(0 to setOf(1, 2), 1 to setOf(0, 2), 2 to setOf(0, 1))
        assertTrue(ChromaticSolver.isMinimal(adjacency, 3))
        assertTrue(!ChromaticSolver.isMinimal(adjacency, 4))
    }

    @Test
    fun `findColoringExtending keeps fixed colors and fails when they conflict`() {
        val adjacency = mapOf(0 to setOf(1, 2), 1 to setOf(0, 2), 2 to setOf(0, 1))
        val extended = ChromaticSolver.findColoringExtending(adjacency, 3, mapOf(0 to 0, 1 to 1))
        assertNotNull(extended)
        assertEquals(0, extended!!.getValue(0))
        assertEquals(1, extended.getValue(1))
        assertNotEquals(0, extended.getValue(2))
        assertNotEquals(1, extended.getValue(2))

        // Forcing two adjacent nodes to the same color must fail (no valid extension).
        assertNull(ChromaticSolver.findColoringExtending(adjacency, 3, mapOf(0 to 0, 1 to 0)))
    }

    private fun assertNotEquals(unexpected: Int, actual: Int) {
        assertTrue("expected not $unexpected but was $actual", unexpected != actual)
    }
}
