package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState

/**
 * Generates the English QWERTY alphabet layout with long-press digits on the top row
 * and dynamic Shift/Caps Lock styling.
 */
object AlphabetLayout {

    private val row1 = listOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0",
    )
    private val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val row3 = listOf("z", "x", "c", "v", "b", "n", "m")

    fun build(
        shiftState: ShiftState,
        editor: EditorConfiguration,
        languageTag: String = "en-US",
    ): KeyboardLayout {
        val isUpper = shiftState != ShiftState.OFF

        val topRow = KeyboardRow(
            keys = row1.map { (letter, digit) ->
                val display = if (isUpper) letter.uppercase() else letter
                KeyDefinition(
                    id = "key_$letter",
                    primaryLabel = display,
                    secondaryLabel = digit,
                    primaryAction = KeyAction.CommitText(display),
                    longPressAction = KeyAction.CommitText(digit),
                    longPressOptions = listOf(
                        PopupOption(digit, digit, digit),
                        PopupOption(display, display, display),
                    ),
                    accessibilityLabel = display,
                )
            },
        )

        val middleRow = KeyboardRow(
            keys = row2.map { letter ->
                val display = if (isUpper) letter.uppercase() else letter
                KeyDefinition(
                    id = "key_$letter",
                    primaryLabel = display,
                    primaryAction = KeyAction.CommitText(display),
                    accessibilityLabel = display,
                )
            },
            horizontalInsetRatio = 0.05f,
        )

        val (shiftIcon, shiftAccessibility, shiftStateDesc) = when (shiftState) {
            ShiftState.OFF -> Triple(KeyIcon.SHIFT_OFF, "Shift", "Off")
            ShiftState.ONESHOT -> Triple(KeyIcon.SHIFT_ON, "Shift", "One-shot uppercase")
            ShiftState.CAPS_LOCK -> Triple(KeyIcon.CAPS_LOCK, "Caps Lock", "Locked uppercase")
        }

        val thirdRowKeys = buildList {
            add(
                KeyDefinition(
                    id = "key_shift",
                    primaryLabel = "",
                    primaryAction = KeyAction.Shift,
                    longPressAction = KeyAction.CapsLockToggle,
                    size = KeySize.Wide,
                    visualStyle = if (shiftState == ShiftState.OFF) {
                        KeyVisualStyle.FUNCTIONAL
                    } else {
                        KeyVisualStyle.ACCENT_ACTION
                    },
                    icon = shiftIcon,
                    accessibilityLabel = shiftAccessibility,
                    accessibilityStateDescription = shiftStateDesc,
                ),
            )
            row3.forEach { letter ->
                val display = if (isUpper) letter.uppercase() else letter
                add(
                    KeyDefinition(
                        id = "key_$letter",
                        primaryLabel = display,
                        primaryAction = KeyAction.CommitText(display),
                        accessibilityLabel = display,
                    ),
                )
            }
            add(CommonLayoutKeys.backspaceKey())
        }

        val inferredLanguageMode = if (languageTag.startsWith("si-LK-phonetic")) {
            LanguageMode.SINHALA_PHONETIC
        } else {
            LanguageMode.ENGLISH
        }

        val bottomRow = CommonLayoutKeys.buildBottomRow(
            modeSwitchLabel = "?123",
            targetMode = KeyboardMode.NUMBER,
            editor = editor,
            languageMode = inferredLanguageMode,
        )

        return KeyboardLayout(
            mode = KeyboardMode.ALPHABET,
            languageTag = languageTag,
            rows = listOf(topRow, middleRow, KeyboardRow(thirdRowKeys), bottomRow),
        )
    }
}
