package com.callisto.keys.keyboard.engine.state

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
 * Capitalization state for alphabet input.
 */
enum class ShiftState {
    OFF,
    ONESHOT,
    CAPS_LOCK,
}

/**
 * Immutable snapshot of the target editor's selection/cursor indices and Spacebar cursor mode.
 */
data class CursorState(
    val selectionStart: Int = -1,
    val selectionEnd: Int = -1,
    val isCursorControlActive: Boolean = false,
) {
    val hasValidSelection: Boolean
        get() = selectionStart >= 0 && selectionEnd >= 0

    val hasSelection: Boolean
        get() = hasValidSelection && selectionStart != selectionEnd
}
