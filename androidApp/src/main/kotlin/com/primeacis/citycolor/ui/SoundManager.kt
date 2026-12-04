package com.primeacis.citycolor.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Game sound effects, synthesized on the device as short soft-bell notes — no bundled audio files,
 * so nothing to license. Same engine as pipe-rush/knight-circuit's SoundManager. Rarity-scaled:
 * tap < undo/hint < conflict-found < win, the rarest event, gets the longest phrase.
 */
object SoundManager {
    var isSoundEnabled = true

    private const val RATE = 22_050

    private val cache = HashMap<String, AudioTrack>()

    /** A district was tapped and cycled to its next color — quiet because it repeats constantly. */
    fun playTap() = play("tap", 0.18, 659.25 to 50)

    /** The most recently colored district was undone. */
    fun playUndo() = play("undo", 0.25, 440.0 to 60, 349.23 to 90)

    /** A hint colored in the next district for the user. */
    fun playHint() = play("hint", 0.30, 880.0 to 70, 1318.51 to 160)

    /** The "find conflicts" button actually found a same-colored clash. */
    fun playConflictFound() = play("conflict", 0.45, 155.56 to 70, 146.83 to 90)

    /** The level's coloring is complete and valid — the rarest event, so it gets the full fanfare. */
    fun playWin() = play("win", 0.50, 523.25 to 110, 659.25 to 110, 783.99 to 110, 1046.5 to 380)

    private fun play(key: String, volume: Double, vararg notes: Pair<Double, Int>) {
        if (!isSoundEnabled) return
        // Audio is decoration: a device that refuses a track must never crash the game.
        runCatching {
            val existing = cache[key]
            val track = existing ?: build(synth(volume, notes)).also { cache[key] = it }
            if (existing != null) {
                track.stop()
                track.reloadStaticData()
            }
            track.play()
        }
    }

    private fun synth(volume: Double, notes: Array<out Pair<Double, Int>>): ShortArray {
        val out = ShortArray(notes.sumOf { RATE * it.second / 1000 })
        var at = 0
        for ((freq, millis) in notes) {
            val length = RATE * millis / 1000
            for (i in 0 until length) {
                val t = i.toDouble() / RATE
                // 5ms attack and release avoid clicks; exponential decay gives the bell shape.
                val edge = min(1.0, min(i, length - i) / (RATE * 0.005))
                val wave = sin(2 * PI * freq * t) + 0.25 * sin(4 * PI * freq * t)
                out[at++] = (wave / 1.25 * edge * exp(-3.0 * i / length) * volume * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun build(samples: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        return track
    }
}
