package com.gamebooster.app

import kotlin.math.roundToInt
import android.content.Context

/**
 * Free Fire sensitivity suggestion.
 * Field order is fixed: general, redDot, scope2x, scope4x, sniper, freeLook, gyro.
 * ProfileStore must use the same order when reading/writing JSON.
 */
data class SensitivityProfile(
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniper: Int,
    val freeLook: Int,
    val gyro: Int
) {
    /**
     * Scale all values by [factor] and clamp each to its own range.
     * Invalid factor (NaN, <= 0) returns this profile unchanged.
     */
    fun scaledBy(factor: Float): SensitivityProfile {
        if (!factor.isFinite() || factor <= 0f) return this
        return SensitivityProfile(
            general = (general * factor).roundToInt().coerceIn(60, 140),
            redDot = (redDot * factor).roundToInt().coerceIn(60, 140),
            scope2x = (scope2x * factor).roundToInt().coerceIn(40, 100),
            scope4x = (scope4x * factor).roundToInt().coerceIn(30, 90),
            sniper = (sniper * factor).roundToInt().coerceIn(0, 60),
            freeLook = (freeLook * factor).roundToInt().coerceIn(60, 140),
            gyro = (gyro * factor).roundToInt().coerceIn(40, 100)
        )
    }

    fun toDisplayText(context: Context): String = context.getString(
        R.string.sensitivity_values, general, redDot, scope2x, scope4x, sniper, freeLook, gyro
    )
}
