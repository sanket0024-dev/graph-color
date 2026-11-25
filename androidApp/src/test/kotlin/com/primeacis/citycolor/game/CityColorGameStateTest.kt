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

    /** Path 0-1-2-3-4 with 2 colors: tapping each block once never wins (all same color), so undo tests stay in play. */
    private fun pathState(n: Int = 5): CityColorGameState {
        val adjacency = (0 until n).associateWith { i -> setOfNotNull(i.takeIf { it > 0 }?.minus(1), (i + 1).takeIf { it < n }) }
        val map = CityMap(
            regions = adjacency.keys.map { Region(it, emptyList(), Point(0f, 0f)) },
            adjacency = adjacency
        )
        return CityColorGameState(Level(1, "Test", "Path", n, 0L), map, colorCount = 2)
    }

    @Test
    fun `labels number colored blocks 1 to N in order and leave uncolored blocks at 0`() {
        val state = pathState()
        state.tapRegion(2)
        state.tapRegion(0)
        state.tapRegion(4)
        assertEquals(listOf(2, 0, 1, 0, 3), state.labels().toList())
    }

    @Test
    fun `cycling one block several times keeps its single number`() {
        val state = pathState()
        state.tapRegion(1)
        state.tapRegion(3)
        state.tapRegion(3)
        state.tapRegion(3)
        assertEquals(listOf(0, 1, 0, 2, 0), state.labels().toList())
    }

    @Test
    fun `recoloring the first block after many others renumbers it to the highest and shifts the rest down`() {
        val state = pathState()
        // Color blocks 0..3 in order -> labels 1,2,3,4.
        (0..3).forEach { state.tapRegion(it) }
        assertEquals(listOf(1, 2, 3, 4, 0), state.labels().toList())

        // Go back and change the very first block: it becomes 4, the old 2..4 become 1..3.
        state.tapRegion(0)
        assertEquals(listOf(4, 1, 2, 3, 0), state.labels().toList())
    }

    @Test
    fun `labels are always a contiguous 1 to N with no gaps`() {
        val state = pathState()
        listOf(0, 3, 1, 3, 0, 2, 4, 1).forEach { state.tapRegion(it) }
        val nonZero = state.labels().filter { it > 0 }.sorted()
        assertEquals((1..nonZero.size).toList(), nonZero)
    }

    @Test
    fun `undo uncolors the highest-numbered block and repeated undo peels colors off in reverse`() {
        val state = pathState()
        state.tapRegion(0)
        state.tapRegion(1)
        state.tapRegion(2)

        assertTrue(state.undo())
        assertEquals(-1, state.colorOf[2])
        assertEquals(listOf(1, 2, 0, 0, 0), state.labels().toList())

        assertTrue(state.undo())
        assertEquals(-1, state.colorOf[1])

        assertTrue(state.undo())
        assertEquals(-1, state.colorOf[0])
        assertEquals(listOf(0, 0, 0, 0, 0), state.labels().toList())
    }

    @Test
    fun `undo after recoloring an early block removes that block first since it now has the highest number`() {
        val state = pathState()
        (0..2).forEach { state.tapRegion(it) }
        state.tapRegion(0) // block 0 is now the highest number
        state.undo()
        assertEquals(-1, state.colorOf[0])
        assertTrue(state.colorOf[1] != -1)
        assertTrue(state.colorOf[2] != -1)
    }

    @Test
    fun `undo does nothing and returns false when nothing is colored`() {
        val state = pathState()
        assertTrue(!state.undo())
        assertEquals(0, state.moves)
    }

    @Test
    fun `undo never changes the move count, and touching the undone block again is a new move`() {
        val state = pathState()
        state.tapRegion(0)
        state.tapRegion(1)
        assertEquals(2, state.moves)

        state.undo()
        assertEquals(2, state.moves)

        state.tapRegion(1) // same block as the undone one, but undo reset the streak: new move
        assertEquals(3, state.moves)
    }

    @Test
    fun `undo is disabled once the level is won`() {
        val state = triangleState()
        state.applyHint()
        state.applyHint()
        state.applyHint()
        assertTrue(state.won)
        assertTrue(!state.undo())
    }

    @Test
    fun `conflictingRegions is empty when nothing is colored`() {
        val state = pathState()
        assertEquals(emptySet<Int>(), state.conflictingRegions())
    }

    @Test
    fun `conflictingRegions picks out only the clashing pair, not every colored district`() {
        val state = pathState(4) // path 0-1-2-3, 2 colors
        state.tapRegion(0) // -1 -> 0
        state.tapRegion(1) // -1 -> 0
        state.tapRegion(1) // 0 -> 1 (still one touch; ends on color 1, differs from region 0 — no conflict there)
        state.tapRegion(2) // -1 -> 0 (differs from region 1's color 1 — no conflict)
        state.tapRegion(3) // -1 -> 0 (same as region 2's color 0 — conflict)
        assertEquals(setOf(2, 3), state.conflictingRegions())
    }

    @Test
    fun `conflictingRegions never includes an uncolored district even if its neighbors clash`() {
        val state = pathState(4)
        state.tapRegion(0) // color 0
        state.tapRegion(2) // color 0, no edge to region 0 so no conflict yet
        state.tapRegion(3) // color 0, same as region 2 — conflict (region 1 stays uncolored throughout)
        assertEquals(setOf(2, 3), state.conflictingRegions())
    }

    @Test
    fun `conflictingRegions covers multiple disjoint clashes at once`() {
        val state = pathState(5) // path 0-1-2-3-4
        listOf(0, 1, 2, 3, 4).forEach { state.tapRegion(it) } // every district becomes color 0 (first tap each)
        // Every adjacent pair now clashes: (0,1), (1,2), (2,3), (3,4) -> every district is in some conflict.
        assertEquals(setOf(0, 1, 2, 3, 4), state.conflictingRegions())
    }

    @Test
    fun `undoing the conflicting district clears the conflict`() {
        val state = pathState(4)
        state.tapRegion(0)
        state.tapRegion(1)
        state.tapRegion(1)
        state.tapRegion(2)
        state.tapRegion(3)
        assertEquals(setOf(2, 3), state.conflictingRegions())

        state.undo() // removes region 3, the highest-numbered (most recently touched)
        assertEquals(emptySet<Int>(), state.conflictingRegions())
    }

    @Test
    fun `conflictingRegions is empty on a won (fully valid) board`() {
        val state = triangleState()
        state.applyHint()
        state.applyHint()
        state.applyHint()
        assertTrue(state.won)
        assertEquals(emptySet<Int>(), state.conflictingRegions())
    }
}
