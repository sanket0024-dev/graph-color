package com.primeacis.citycolor.data

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

enum class Haptic { TICK, UNDO, HINT, CONFLICT, WIN }

/** Silent when the in-app Haptics switch is off. */
fun View.haptic(kind: Haptic) {
    if (!ThemeManager.getHapticsEnabled()) return
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    performHapticFeedback(
        when (kind) {
            Haptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
            Haptic.UNDO -> HapticFeedbackConstants.KEYBOARD_TAP
            Haptic.HINT -> if (modern) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            Haptic.CONFLICT -> if (modern) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            // The rarest event (level solved) gets the strongest pattern in this vocabulary.
            Haptic.WIN -> HapticFeedbackConstants.LONG_PRESS
        }
    )
}
