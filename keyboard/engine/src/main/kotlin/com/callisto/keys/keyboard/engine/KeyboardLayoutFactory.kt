package com.callisto.keys.keyboard.engine

/**
 * Generates deterministic [KeyboardLayout] grids for all Phase 1 modes and editor field types.
 */
object KeyboardLayoutFactory {

    private val qwertyRow1 = listOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0",
    )
    private val qwertyRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val qwertyRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    private val digitsRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val numberSymbolsRow2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    private val numberSymbolsRow3 = listOf("*", "\"", "'", ":", ";", "!", "?")

    private val extraSymbolsRow1 = listOf("~", "`", "|", "\\", "^", "=", "{", "}", "[", "]")
    private val extraSymbolsRow2 = listOf("%", "©", "®", "™", "✓", "<", ">", "€", "£", "¥")
    private val extraSymbolsRow3 = listOf("+", "-", "*", "/", "_", "&", "#")

    fun buildLayout(
        mode: KeyboardMode,
        shiftState: ShiftState,
        editorContext: EditorContext,
    ): KeyboardLayout {
        val rows = when (mode) {
            KeyboardMode.ALPHABET -> buildAlphabetRows(shiftState, editorContext)
            KeyboardMode.NUMBER -> buildNumberRows(editorContext)
            KeyboardMode.SYMBOL -> buildSymbolRows(editorContext)
            KeyboardMode.NUMBER_PAD -> buildNumberPadRows(editorContext)
            KeyboardMode.PHONE_PAD -> buildPhonePadRows(editorContext)
        }
        return KeyboardLayout(mode = mode, rows = rows)
    }

    private fun buildAlphabetRows(
        shiftState: ShiftState,
        editorContext: EditorContext,
    ): List<KeyboardRow> {
        val isUpper = shiftState != ShiftState.UNSHIFTED

        val row1 = KeyboardRow(
            keys = qwertyRow1.map { (letter, digit) ->
                val display = if (isUpper) letter.uppercase() else letter
                KeyDefinition(
                    id = "key_$letter",
                    primaryLabel = display,
                    secondaryLabel = digit,
                    primaryAction = KeyAction.CommitText(display),
                    longPressAction = KeyAction.CommitText(digit),
                    accessibilityLabel = display,
                )
            },
        )

        val row2 = KeyboardRow(
            keys = qwertyRow2.map { letter ->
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

        val shiftIcon = when (shiftState) {
            ShiftState.UNSHIFTED -> KeyIcon.SHIFT_OFF
            ShiftState.SHIFTED -> KeyIcon.SHIFT_ON
            ShiftState.CAPS_LOCK -> KeyIcon.CAPS_LOCK
        }
        val shiftAccessibility = when (shiftState) {
            ShiftState.UNSHIFTED -> "Shift off"
            ShiftState.SHIFTED -> "Shift active"
            ShiftState.CAPS_LOCK -> "Caps lock active"
        }

        val row3Keys = buildList {
            add(
                KeyDefinition(
                    id = "key_shift",
                    primaryLabel = "",
                    primaryAction = KeyAction.Shift,
                    longPressAction = KeyAction.CapsLockToggle,
                    weight = 1.5f,
                    visualStyle = if (shiftState == ShiftState.UNSHIFTED) {
                        KeyVisualStyle.FUNCTIONAL
                    } else {
                        KeyVisualStyle.ACCENT_ACTION
                    },
                    icon = shiftIcon,
                    accessibilityLabel = shiftAccessibility,
                ),
            )
            qwertyRow3.forEach { letter ->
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
            add(backspaceKey(weight = 1.5f))
        }

        val row4 = buildBottomRow(
            modeSwitchLabel = "?123",
            targetMode = KeyboardMode.NUMBER,
            editorContext = editorContext,
        )

        return listOf(row1, row2, KeyboardRow(row3Keys), row4)
    }

    private fun buildNumberRows(editorContext: EditorContext): List<KeyboardRow> {
        val row1 = KeyboardRow(
            keys = digitsRow.map { digit ->
                KeyDefinition(
                    id = "num_$digit",
                    primaryLabel = digit,
                    primaryAction = KeyAction.CommitText(digit),
                    accessibilityLabel = digit,
                )
            },
        )
        val row2 = KeyboardRow(
            keys = numberSymbolsRow2.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_n2_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitText(sym),
                    accessibilityLabel = sym,
                )
            },
        )
        val row3Keys = buildList {
            add(
                KeyDefinition(
                    id = "key_to_symbol",
                    primaryLabel = "=\\<",
                    primaryAction = KeyAction.SwitchMode(KeyboardMode.SYMBOL),
                    weight = 1.5f,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "More symbols",
                ),
            )
            numberSymbolsRow3.forEachIndexed { idx, sym ->
                add(
                    KeyDefinition(
                        id = "sym_n3_$idx",
                        primaryLabel = sym,
                        primaryAction = KeyAction.CommitText(sym),
                        accessibilityLabel = sym,
                    ),
                )
            }
            add(backspaceKey(weight = 1.5f))
        }
        val row4 = buildBottomRow(
            modeSwitchLabel = "ABC",
            targetMode = KeyboardMode.ALPHABET,
            editorContext = editorContext,
        )
        return listOf(row1, row2, KeyboardRow(row3Keys), row4)
    }

    private fun buildSymbolRows(editorContext: EditorContext): List<KeyboardRow> {
        val row1 = KeyboardRow(
            keys = extraSymbolsRow1.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_s1_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitText(sym),
                    accessibilityLabel = sym,
                )
            },
        )
        val row2 = KeyboardRow(
            keys = extraSymbolsRow2.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_s2_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitText(sym),
                    accessibilityLabel = sym,
                )
            },
        )
        val row3Keys = buildList {
            add(
                KeyDefinition(
                    id = "key_to_number",
                    primaryLabel = "123",
                    primaryAction = KeyAction.SwitchMode(KeyboardMode.NUMBER),
                    weight = 1.5f,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Numbers and basic symbols",
                ),
            )
            extraSymbolsRow3.forEachIndexed { idx, sym ->
                add(
                    KeyDefinition(
                        id = "sym_s3_$idx",
                        primaryLabel = sym,
                        primaryAction = KeyAction.CommitText(sym),
                        accessibilityLabel = sym,
                    ),
                )
            }
            add(backspaceKey(weight = 1.5f))
        }
        val row4 = buildBottomRow(
            modeSwitchLabel = "ABC",
            targetMode = KeyboardMode.ALPHABET,
            editorContext = editorContext,
        )
        return listOf(row1, row2, KeyboardRow(row3Keys), row4)
    }

    private fun buildNumberPadRows(editorContext: EditorContext): List<KeyboardRow> {
        return listOf(
            KeyboardRow(
                listOf(
                    padDigit("1"),
                    padDigit("2"),
                    padDigit("3"),
                    padFunc("pad_dash", "-", KeyAction.CommitText("-"), "Minus"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("4"),
                    padDigit("5"),
                    padDigit("6"),
                    padFunc("pad_space", "␣", KeyAction.Space, "Space"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("7"),
                    padDigit("8"),
                    padDigit("9"),
                    backspaceKey(weight = 1f),
                ),
            ),
            KeyboardRow(
                listOf(
                    padFunc("pad_comma", ",", KeyAction.CommitText(","), "Comma"),
                    padDigit("0"),
                    padFunc("pad_dot", ".", KeyAction.CommitText("."), "Period"),
                    enterKey(editorContext, weight = 1f),
                ),
            ),
        )
    }

    private fun buildPhonePadRows(editorContext: EditorContext): List<KeyboardRow> {
        return listOf(
            KeyboardRow(
                listOf(
                    padDigit("1"),
                    padDigit("2", "ABC"),
                    padDigit("3", "DEF"),
                    padFunc("phone_dash", "-", KeyAction.CommitText("-"), "Hyphen"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("4", "GHI"),
                    padDigit("5", "JKL"),
                    padDigit("6", "MNO"),
                    padFunc("phone_space", "␣", KeyAction.Space, "Space"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("7", "PQRS"),
                    padDigit("8", "TUV"),
                    padDigit("9", "WXYZ"),
                    backspaceKey(weight = 1f),
                ),
            ),
            KeyboardRow(
                listOf(
                    padFunc("phone_star", "*", KeyAction.CommitText("*"), "Star"),
                    KeyDefinition(
                        id = "pad_0",
                        primaryLabel = "0",
                        secondaryLabel = "+",
                        primaryAction = KeyAction.CommitText("0"),
                        longPressAction = KeyAction.CommitText("+"),
                        accessibilityLabel = "0, hold for plus",
                    ),
                    padFunc("phone_hash", "#", KeyAction.CommitText("#"), "Pound"),
                    enterKey(editorContext, weight = 1f),
                ),
            ),
        )
    }

    private fun padDigit(digit: String, hint: String? = null): KeyDefinition = KeyDefinition(
        id = "pad_$digit",
        primaryLabel = digit,
        secondaryLabel = hint,
        primaryAction = KeyAction.CommitText(digit),
        accessibilityLabel = digit,
    )

    private fun padFunc(
        id: String,
        label: String,
        action: KeyAction,
        accessibility: String,
    ): KeyDefinition = KeyDefinition(
        id = id,
        primaryLabel = label,
        primaryAction = action,
        visualStyle = KeyVisualStyle.FUNCTIONAL,
        accessibilityLabel = accessibility,
    )

    private fun buildBottomRow(
        modeSwitchLabel: String,
        targetMode: KeyboardMode,
        editorContext: EditorContext,
    ): KeyboardRow {
        val leftContextChar = when (editorContext.fieldType) {
            EditorFieldType.EMAIL -> "@"
            EditorFieldType.URI -> "/"
            else -> ","
        }
        val leftContextName = when (leftContextChar) {
            "@" -> "At sign"
            "/" -> "Slash"
            else -> "Comma"
        }

        val spaceLabel = if (editorContext.isSensitive) "Callisto · Secure" else "Callisto Keys"

        return KeyboardRow(
            keys = listOf(
                KeyDefinition(
                    id = "key_mode_switch",
                    primaryLabel = modeSwitchLabel,
                    primaryAction = KeyAction.SwitchMode(targetMode),
                    weight = 1.5f,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Switch keyboard mode to $modeSwitchLabel",
                ),
                KeyDefinition(
                    id = "key_context_left",
                    primaryLabel = leftContextChar,
                    primaryAction = KeyAction.CommitText(leftContextChar),
                    weight = 1.0f,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = leftContextName,
                ),
                KeyDefinition(
                    id = "key_space",
                    primaryLabel = spaceLabel,
                    primaryAction = KeyAction.Space,
                    weight = 4.0f,
                    visualStyle = KeyVisualStyle.SPACEBAR,
                    accessibilityLabel = "Space",
                ),
                KeyDefinition(
                    id = "key_period",
                    primaryLabel = ".",
                    secondaryLabel = "?",
                    primaryAction = KeyAction.CommitText("."),
                    longPressAction = KeyAction.CommitText("?"),
                    weight = 1.0f,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Period, hold for question mark",
                ),
                enterKey(editorContext, weight = 1.5f),
            ),
        )
    }

    private fun backspaceKey(weight: Float): KeyDefinition = KeyDefinition(
        id = "key_backspace",
        primaryLabel = "",
        primaryAction = KeyAction.Backspace,
        weight = weight,
        visualStyle = KeyVisualStyle.FUNCTIONAL,
        icon = KeyIcon.BACKSPACE,
        isRepeatable = true,
        accessibilityLabel = "Backspace",
    )

    private fun enterKey(editorContext: EditorContext, weight: Float): KeyDefinition {
        val (icon, label, accessibility) = when (editorContext.imeAction) {
            ImeActionType.SEARCH -> Triple(KeyIcon.ENTER_SEARCH, "", "Search")
            ImeActionType.SEND -> Triple(KeyIcon.ENTER_SEND, "", "Send")
            ImeActionType.GO -> Triple(KeyIcon.ENTER_GO, "Go", "Go")
            ImeActionType.NEXT -> Triple(KeyIcon.ENTER_NEXT, "Next", "Next")
            ImeActionType.DONE -> Triple(KeyIcon.ENTER_DONE, "", "Done")
            ImeActionType.PREVIOUS -> Triple(KeyIcon.ENTER_NEXT, "Prev", "Previous")
            ImeActionType.NONE,
            ImeActionType.NEWLINE,
            -> Triple(KeyIcon.ENTER_NEWLINE, "", "Enter")
        }
        return KeyDefinition(
            id = "key_enter",
            primaryLabel = label,
            primaryAction = KeyAction.Enter,
            weight = weight,
            visualStyle = KeyVisualStyle.ACCENT_ACTION,
            icon = icon,
            accessibilityLabel = accessibility,
        )
    }
}
