package com.primeacis.citycolor.data

import android.content.Context
import android.content.SharedPreferences
import com.primeacis.citycolor.game.Daily

/**
 * Persisted best (fewest) moves and best (fastest) completion time per
 * level, keyed by `Level.scoreKey`. Every valid solve is already
 * color-optimal by construction (the palette is always the tight minimum —
 * see PLAN.md's rules decision), so unlike a game with a slack color
 * budget, "best" here only ever means fewest taps / fastest clock, tracked
 * completely independently of each other. Initialize with [init] before use.
 */
object HighScoreManager {
    private const val PREFS_NAME = "citycolor_scores"
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun ratingAsks(): Int = prefs.getInt("rating_asks", 0)

    fun countRatingAsk() {
        prefs.edit().putInt("rating_asks", ratingAsks() + 1).apply()
    }

    fun bestMoves(scoreKey: String): Int? {
        val value = prefs.getInt(movesKey(scoreKey), -1)
        return if (value == -1) null else value
    }

    fun reportMoves(scoreKey: String, moves: Int) {
        val current = bestMoves(scoreKey)
        if (current == null || moves < current) {
            prefs.edit().putInt(movesKey(scoreKey), moves).apply()
        }
    }

    fun bestTimeMillis(scoreKey: String): Long? {
        val value = prefs.getLong(timeKey(scoreKey), -1L)
        return if (value == -1L) null else value
    }

    fun reportTimeMillis(scoreKey: String, elapsedMillis: Long) {
        val current = bestTimeMillis(scoreKey)
        if (current == null || elapsedMillis < current) {
            prefs.edit().putLong(timeKey(scoreKey), elapsedMillis).apply()
        }
    }

    val dailyLastDone: Int get() = prefs.getInt("daily_last", 0)
    val dailyStreak: Int get() = prefs.getInt("daily_streak", 0)

    fun reportDaily(day: Int) {
        if (day < dailyLastDone) return
        val streak = Daily.streakAfter(dailyLastDone, dailyStreak, day)
        prefs.edit().putInt("daily_last", day).putInt("daily_streak", streak).apply()
    }

    private fun movesKey(scoreKey: String) = "best_moves_$scoreKey"
    private fun timeKey(scoreKey: String) = "best_time_$scoreKey"
}
