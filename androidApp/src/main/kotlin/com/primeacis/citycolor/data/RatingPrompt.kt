package com.primeacis.citycolor.data

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/** Asks for a Play Store rating after every other level (even ids), never on the daily puzzle. */
object RatingPrompt {
    private const val FIRST_LEVEL = 6 // after the player has had some fun, and the first ads
    private const val MAX_ASKS = 3 // Google also limits how often the dialog really shows

    fun due(levelId: Int, asks: Int = HighScoreManager.ratingAsks()): Boolean =
        levelId >= FIRST_LEVEL && levelId % 2 == 0 && asks < MAX_ASKS

    fun ask(activity: Activity) {
        HighScoreManager.countRatingAsk()
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful && !activity.isFinishing) manager.launchReviewFlow(activity, task.result)
        }
    }
}
