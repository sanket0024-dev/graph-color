package com.primeacis.citycolor.data

import android.content.Context
import android.content.SharedPreferences

/** Persisted user preferences: theme and sound. Initialize with [init] before use. */
object ThemeManager {
    private const val PREFS_NAME = "citycolor_prefs"
    private const val KEY_THEME = "selected_theme"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_NUMBERS_ENABLED = "numbers_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getThemeName(): String = prefs.getString(KEY_THEME, "Classic") ?: "Classic"

    fun setThemeName(name: String) {
        prefs.edit().putString(KEY_THEME, name).apply()
    }

    fun getSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    /** Whether districts show their touch-order number in-game. On by default. */
    fun getNumbersEnabled(): Boolean = prefs.getBoolean(KEY_NUMBERS_ENABLED, true)

    fun setNumbersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBERS_ENABLED, enabled).apply()
    }

    /** Whether taps/undo/hint/win play a haptic buzz. On by default. */
    fun getHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }
}
