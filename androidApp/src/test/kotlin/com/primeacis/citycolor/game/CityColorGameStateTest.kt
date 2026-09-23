package com.primeacis.citycolor.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CityColorGameStateTest {

    /** Triangle: 0-1-2 all mutually adjacent, needs exactly 3 colors. */
    private fun triangleState(): CityColorGameState {
        val adjacency = mapOf(0 to setOf(1, 2), 1 to setOf(0, 2), 2 to setOf(0, 1))
        val map = CityMap(
            regions = adjacency.keys.map { Region(it, emptyList(), Point(0f, 0f)) },
            adjacency = adjacency
        )
        return CityColorGameState(Level(1, "Test", "Triangle", 3, 0L), map, colorCount = 3)
    }

    @Test
    fun `cycling the same untouched region through several colors counts as one move`() {
        val state = triangleState()
        state.tapRegion(0)
        state.tapRegion(0)
        state.tapRegion(0)
        state.tapRegion(0)
        state.tapRegion(0)
        // Five taps, all on region 0, none of them touching another region in between.
        assertEquals(1, state.moves)
    }

    @Test
    fun `switching to a different region counts as a new move`() {
        val state = triangleState()
        state.tapRegion(0) // move 1
        state.tapRegion(1) // move 2
        assertEquals(2, state.moves)
    }

    @Test
    fun `revisiting a region after touching another one counts as a new move`() {
        val state = triangleState()
        state.tapRegion(0) // move 1 (region 0)
        state.tapRegion(1) // move 2 (region 1)
        state.tapRegion(0) // move 3 (back to region 0, but region 1 was touched in between)
        assertEquals(3, state.moves)
    }

    @Test
    fun `several taps within a region session don't inflate the move count even mixed with switches`() {
        val state = triangleState()
        state.tapRegion(0) // move 1
        state.tapRegion(0)
        state.tapRegion(0)
        state.tapRegion(1) // move 2
        state.tapRegion(1)
        state.tapRegion(2) // move 3
        assertEquals(3, state.moves)
    }

    @Test
    fun `solving entirely via repeated hints counts one move per distinct region touched`() {
        val state = triangleState()
        // Each hint call targets the next unset region (there are 3), so
        // solving the whole triangle via hints alone touches 3 distinct
        // regions — exactly 3 moves, same counting rule as manual taps.
        state.applyHint()
        state.applyHint()
        state.applyHint()
        assertTrue(state.won)
        assertEquals(3, state.moves)
    }

    @Test
    fun `win condition and move count still resolve correctly with the new counting rule`() {
        val state = triangleState()
        // Solve it: region 0 -> color 0, region 1 -> color 1, region 2 -> color 2.
        state.tapRegion(0) // -1 -> 0, move 1
        state.tapRegion(1) // -1 -> 0, move 2
        state.tapRegion(1) // 0 -> 1, still region 1, no new move
        state.tapRegion(2) // -1 -> 0, move 3
        state.tapRegion(2) // 0 -> 1, still region 2
        state.tapRegion(2) // 1 -> 2, still region 2, no new move
        assertTrue(state.won)
        assertEquals(3, state.moves)
    }
}
