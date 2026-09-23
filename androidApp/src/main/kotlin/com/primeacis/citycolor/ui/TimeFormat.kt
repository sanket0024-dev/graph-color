package com.primeacis.citycolor.ui

/** Formats elapsed/best time as `m:ss` for HUD, win-overlay, and level-select display. */
fun formatElapsedTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
