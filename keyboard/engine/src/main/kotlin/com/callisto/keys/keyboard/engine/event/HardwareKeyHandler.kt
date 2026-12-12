package com.callisto.keys.keyboard.engine.event

/**
 * Normalized representation of a physical/hardware keyboard event.
 */
data class HardwareKeyInput(
    val keyCode: Int,
    val isDown: Boolean,
    val unicodeChar: Int = 0,
    val isShiftPressed: Boolean = false,
    val isCapsLockOn: Boolean = false,
    val isCtrlOrMetaPressed: Boolean = false,
    val isSoftKeyboardFlag: Boolean = false,
    val interceptPrintableKeys: Boolean = false,
)

/**
 * Result of hardware key evaluation. [PassThrough] lets Android's default input pipeline
 * commit the physical character cleanly without double insertion.
 */
sealed interface HardwareKeyResult {
    data object PassThrough : HardwareKeyResult
    data class Consumed(val events: List<KeyboardEvent>) : HardwareKeyResult
}

/**
 * Handles physical keyboard events without duplicating text already handled by the platform.
 * Syncs Shift/Caps Lock indicators and provides an interception hook for Phase 3 transliteration.
 */
class HardwareKeyHandler {

    companion object {
        const val KEYCODE_DEL = 67
        const val KEYCODE_ENTER = 66
        const val KEYCODE_SPACE = 62
        const val KEYCODE_SHIFT_LEFT = 59
        const val KEYCODE_SHIFT_RIGHT = 60
        const val KEYCODE_CAPS_LOCK = 115
        const val KEYCODE_DPAD_LEFT = 21
        const val KEYCODE_DPAD_RIGHT = 22
    }

    fun handle(input: HardwareKeyInput): HardwareKeyResult {
        if (input.isSoftKeyboardFlag) {
            return HardwareKeyResult.PassThrough
        }

        if (!input.isDown) {
            return HardwareKeyResult.PassThrough
        }

        if (input.keyCode == KEYCODE_CAPS_LOCK) {
            return HardwareKeyResult.Consumed(
                listOf(KeyboardEvent.KeyPress(KeyAction.CapsLockToggle)),
            )
        }

        if (input.keyCode == KEYCODE_SHIFT_LEFT || input.keyCode == KEYCODE_SHIFT_RIGHT) {
            return HardwareKeyResult.PassThrough
        }

        if (input.isCtrlOrMetaPressed || !input.interceptPrintableKeys) {
            // Let Android handle standard physical keystrokes natively so characters are never duplicated.
            return HardwareKeyResult.PassThrough
        }

        return when (input.keyCode) {
            KEYCODE_DEL -> HardwareKeyResult.Consumed(
                listOf(KeyboardEvent.KeyPress(KeyAction.DeleteBackward)),
            )
            KEYCODE_ENTER -> HardwareKeyResult.Consumed(
                listOf(KeyboardEvent.KeyPress(KeyAction.PerformEditorAction)),
            )
            KEYCODE_SPACE -> HardwareKeyResult.Consumed(
                listOf(KeyboardEvent.KeyPress(KeyAction.InsertSpace)),
            )
            KEYCODE_DPAD_LEFT,
            KEYCODE_DPAD_RIGHT,
            -> HardwareKeyResult.PassThrough
            else -> {
                val ch = input.unicodeChar
                if (ch > 0 && !Character.isISOControl(ch)) {
                    val str = String(Character.toChars(ch))
                    HardwareKeyResult.Consumed(
                        listOf(KeyboardEvent.KeyPress(KeyAction.CommitText(str))),
                    )
                } else {
                    HardwareKeyResult.PassThrough
                }
            }
        }
    }
}
