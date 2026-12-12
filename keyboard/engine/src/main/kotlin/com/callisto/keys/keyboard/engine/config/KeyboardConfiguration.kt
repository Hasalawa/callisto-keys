package com.callisto.keys.keyboard.engine.config

import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset

/**
 * Engine configuration derived from user preferences and validated explicitly before use.
 */
data class KeyboardConfiguration(
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val defaultLayout: DefaultKeyboardLayout = DefaultKeyboardLayout.QWERTY_US,
    val soundEnabled: Boolean = false,
    val hapticEnabled: Boolean = true,
    val doubleTapShiftWindowMs: Long = 350L,
    val longPressDelayMs: Long = 400L,
    val repeatInitialDelayMs: Long = 400L,
    val repeatIntervalMs: Long = 55L,
    val cursorSwipeStepDp: Float = 16f,
) {
    /**
     * Validates configuration bounds to protect rendering and touch timing invariants.
     */
    fun validate(): Result<KeyboardConfiguration> = runCatching {
        require(heightPreset.keyboardBodyHeightDp in 160..360) {
            "Keyboard height must be between 160dp and 360dp"
        }
        require(doubleTapShiftWindowMs in 100L..1000L) {
            "Double-tap shift window must be within 100..1000ms"
        }
        require(longPressDelayMs in 150L..1500L) {
            "Long-press delay must be within 150..1500ms"
        }
        require(repeatInitialDelayMs >= 150L && repeatIntervalMs in 20L..250L) {
            "Invalid key repeat timing configuration"
        }
        require(cursorSwipeStepDp in 6f..48f) {
            "Cursor swipe step must be within 6dp..48dp"
        }
        this
    }
}
