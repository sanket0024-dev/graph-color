package com.primeacis.citycolor.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTest {
    @Test
    fun `daily puzzles are expert sized, repeatable and solvable`() {
        for (day in 20_800..20_860) {
            val level = Daily.level(day)
            assertTrue(level.regionCount in 37..54)
            val map = level.buildMap()
            assertEquals(map, Daily.level(day).buildMap())
            assertEquals(level.regionCount, map.regions.size)
            assertTrue(ChromaticSolver.chromaticNumber(map.adjacency) in 2..4)
        }
    }

    @Test
    fun `archive lists past days newest first and never today`() {
        assertEquals(listOf(Daily.FIRST_DAY + 1, Daily.FIRST_DAY), Daily.archive(Daily.FIRST_DAY + 2))
        assertTrue(Daily.archive(Daily.FIRST_DAY).isEmpty())
    }

    @Test
    fun `streak grows on consecutive days and resets after a gap`() {
        assertEquals(1, Daily.streakAfter(lastDone = 0, streak = 0, day = 100))
        assertEquals(4, Daily.streakAfter(lastDone = 99, streak = 3, day = 100))
        assertEquals(3, Daily.streakAfter(lastDone = 100, streak = 3, day = 100))
        assertEquals(1, Daily.streakAfter(lastDone = 97, streak = 3, day = 100))
        assertEquals(3, Daily.liveStreak(lastDone = 99, streak = 3, today = 100))
        assertEquals(0, Daily.liveStreak(lastDone = 98, streak = 3, today = 100))
    }
}
