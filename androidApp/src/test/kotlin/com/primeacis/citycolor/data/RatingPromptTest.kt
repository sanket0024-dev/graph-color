package com.primeacis.citycolor.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RatingPromptTest {
    @Test
    fun `asks on every other level from level 6, at most 3 times, never on the daily puzzle`() {
        val asked = (1..50).filter { RatingPrompt.due(it, asks = 0) }
        assertEquals((6..50 step 2).toList(), asked)
        assertEquals(false, RatingPrompt.due(8, asks = 3))
        assertEquals(false, RatingPrompt.due(-20_800, asks = 0))
    }
}
