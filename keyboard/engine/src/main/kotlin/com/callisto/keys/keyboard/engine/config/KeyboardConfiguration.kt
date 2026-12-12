package com.callisto.keys.keyboard.engine.config

import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod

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
    val defaultLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val defaultSinhalaInputMethod: SinhalaInputMethod = SinhalaInputMethod.PHONETIC,
    val sinhalaPhoneticEnabled: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val rememberLastLanguage: Boolean = true,
    val lastUsedLanguageMode: LanguageMode = LanguageMode.ENGLISH,
    val phoneticCommitTopSuggestionOnSpace: Boolean = false,
) {
    fun resolveInitialLanguageMode(): LanguageMode {
        val candidate = if (rememberLastLanguage) lastUsedLanguageMode else defaultLanguageMode
        return if (!sinhalaPhoneticEnabled && candidate == LanguageMode.SINHALA_PHONETIC) {
            LanguageMode.SINHALA_DIRECT
        } else {
            candidate
        }
    }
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
