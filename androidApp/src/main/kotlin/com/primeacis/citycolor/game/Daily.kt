package com.primeacis.citycolor.game

import java.util.TimeZone

/** One Expert-sized puzzle per calendar day, the same all day, plus the streak arithmetic. */
object Daily {
    /** 1 December 2026: the first day listed in the archive. */
    const val FIRST_DAY = 20_788

    /** Past days, newest first. */
    fun archive(today: Int): List<Int> = (today - 1 downTo FIRST_DAY).toList()

    /** Days since 1970-01-01 in the phone's own time zone. */
    fun today(now: Long = System.currentTimeMillis()): Int =
        Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86_400_000L).toInt()

    /** `id` is the negated day, which keeps its best scores apart from the level pack. */
    fun level(day: Int): Level = Level(
        id = -day,
        chapter = "Expert",
        title = "Daily Puzzle",
        // 37..54 districts (the Expert range); step 7 is coprime with 18, so every size comes up.
        regionCount = 37 + Math.floorMod(day * 7, 18),
        seed = day * 1000L + 13L
    )

    fun streakAfter(lastDone: Int, streak: Int, day: Int): Int = when (day) {
        lastDone -> streak
        lastDone + 1 -> streak + 1
        else -> 1
    }

    fun liveStreak(lastDone: Int, streak: Int, today: Int): Int = if (lastDone >= today - 1) streak else 0
}
