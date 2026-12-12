package com.touchbubble.fx

import android.content.Context
import android.content.SharedPreferences

/**
 * Gerencia as preferências em tempo real do TouchBubble FX via SharedPreferences.
 */
object PrefsManager {

    private const val PREFS_NAME = "touchbubble_fx_prefs"
    private const val KEY_ENABLED = "effect_enabled"
    private const val KEY_SIZE_DP = "bubble_size_dp"
    private const val KEY_DURATION_MS = "animation_duration_ms"
    private const val KEY_OPACITY_PERCENT = "initial_opacity_percent"

    const val MIN_SIZE_DP = 40
    const val MAX_SIZE_DP = 180
    const val DEFAULT_SIZE_DP = 96

    const val MIN_DURATION_MS = 150
    const val MAX_DURATION_MS = 700
    const val DEFAULT_DURATION_MS = 320

    const val MIN_OPACITY_PERCENT = 20
    const val MAX_OPACITY_PERCENT = 90
    const val DEFAULT_OPACITY_PERCENT = 65

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getBubbleSizeDp(context: Context): Int {
        return prefs(context).getInt(KEY_SIZE_DP, DEFAULT_SIZE_DP)
            .coerceIn(MIN_SIZE_DP, MAX_SIZE_DP)
    }

    fun setBubbleSizeDp(context: Context, sizeDp: Int) {
        prefs(context).edit()
            .putInt(KEY_SIZE_DP, sizeDp.coerceIn(MIN_SIZE_DP, MAX_SIZE_DP))
            .apply()
    }

    fun getDurationMs(context: Context): Int {
        return prefs(context).getInt(KEY_DURATION_MS, DEFAULT_DURATION_MS)
            .coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
    }

    fun setDurationMs(context: Context, durationMs: Int) {
        prefs(context).edit()
            .putInt(KEY_DURATION_MS, durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS))
            .apply()
    }

    fun getInitialOpacityPercent(context: Context): Int {
        return prefs(context).getInt(KEY_OPACITY_PERCENT, DEFAULT_OPACITY_PERCENT)
            .coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT)
    }

    fun setInitialOpacityPercent(context: Context, opacityPercent: Int) {
        prefs(context).edit()
            .putInt(KEY_OPACITY_PERCENT, opacityPercent.coerceIn(MIN_OPACITY_PERCENT, MAX_OPACITY_PERCENT))
            .apply()
    }
}
