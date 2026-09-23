package com.primeacis.citycolor.ui

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Game sound effects, generated live via Android's built-in [ToneGenerator]
 * rather than bundled audio files — same approach as pipe-rush/knight-circuit.
 * Avoids needing licensed/attributed audio assets entirely, since
 * ToneGenerator is a stock Android system API, not a third-party asset.
 */
object SoundManager {
    var isSoundEnabled = true

    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** A district was tapped and cycled to its next color. */
    fun playTap() {
        if (isSoundEnabled) toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 50)
    }

    /** The level's coloring is complete and valid. */
    fun playWin() {
        if (isSoundEnabled) toneGenerator?.startTone(ToneGenerator.TONE_CDMA_PIP, 200)
    }
}
