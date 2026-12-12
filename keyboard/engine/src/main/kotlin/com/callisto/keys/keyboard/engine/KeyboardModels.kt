package com.callisto.keys.keyboard.engine

import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset

/**
 * Active logical keyboard mode.
 */
enum class KeyboardMode {
    ALPHABET,
    NUMBER,
    SYMBOL,
    NUMBER_PAD,
    PHONE_PAD,
}

/**
 * Capitalization state for alphabet mode.
 */
enum class ShiftState {
    UNSHIFTED,
    SHIFTED,
    CAPS_LOCK,
}

/**
 * Normalized editor action extracted from Android EditorInfo.imeOptions.
 */
enum class ImeActionType {
    NONE,
    GO,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    PREVIOUS,
    NEWLINE,
}

/**
 * Normalized target field classification extracted from Android EditorInfo.inputType.
 */
enum class EditorFieldType {
    TEXT,
    EMAIL,
    URI,
    NUMBER,
    PHONE,
    PASSWORD,
    VISIBLE_PASSWORD,
    MULTILINE_TEXT,
    RAW_KEY_INPUT,
}

/**
 * Immutable context describing the currently focused editor field.
 */
data class EditorContext(
    val fieldType: EditorFieldType = EditorFieldType.TEXT,
    val imeAction: ImeActionType = ImeActionType.NEWLINE,
    val isSensitive: Boolean = false,
    val isMultiLine: Boolean = false,
    val initialShiftState: ShiftState = ShiftState.UNSHIFTED,
) {
    companion object {
        val Default = EditorContext()
    }
}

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
        this
    }
}
