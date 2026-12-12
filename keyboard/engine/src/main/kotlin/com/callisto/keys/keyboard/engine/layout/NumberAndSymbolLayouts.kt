package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.state.KeyboardMode

/**
 * Generates the standard Number + Arithmetic + Punctuation layout.
 */
object NumberLayout {

    private val digitsRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val row2Symbols = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    private val row3Symbols = listOf("*", "\"", "'", ":", ";", "!", "?")

    fun build(editor: EditorConfiguration, languageTag: String = "en-US"): KeyboardLayout {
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
            keys = row2Symbols.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_n2_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitPunctuation(sym),
                    longPressOptions = when (sym) {
                        "-" -> listOf(PopupOption("-"), PopupOption("–"), PopupOption("—"), PopupOption("_"))
                        "+" -> listOf(PopupOption("+"), PopupOption("±"), PopupOption("="))
                        "$" -> listOf(PopupOption("$"), PopupOption("€"), PopupOption("£"), PopupOption("¥"), PopupOption("₹"))
                        else -> emptyList()
                    },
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
                    size = KeySize.Wide,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "More symbols",
                ),
            )
            row3Symbols.forEachIndexed { idx, sym ->
                add(
                    KeyDefinition(
                        id = "sym_n3_$idx",
                        primaryLabel = sym,
                        primaryAction = KeyAction.CommitPunctuation(sym),
                        accessibilityLabel = sym,
                    ),
                )
            }
            add(CommonLayoutKeys.backspaceKey())
        }
        val row4 = CommonLayoutKeys.buildBottomRow(
            modeSwitchLabel = "ABC",
            targetMode = KeyboardMode.ALPHABET,
            editor = editor,
        )
        return KeyboardLayout(
            mode = KeyboardMode.NUMBER,
            languageTag = languageTag,
            rows = listOf(row1, row2, KeyboardRow(row3Keys), row4),
        )
    }
}

/**
 * Generates the extended Symbol layout (brackets, currency, math operators, special symbols).
 */
object SymbolLayout {

    private val row1Symbols = listOf("~", "`", "|", "\\", "^", "=", "{", "}", "[", "]")
    private val row2Symbols = listOf("%", "€", "£", "¥", "₹", "<", ">", "±", "×", "÷")
    private val row3Symbols = listOf("©", "®", "™", "°", "•", "√", "π")

    fun build(editor: EditorConfiguration, languageTag: String = "en-US"): KeyboardLayout {
        val row1 = KeyboardRow(
            keys = row1Symbols.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_s1_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitPunctuation(sym),
                    accessibilityLabel = sym,
                )
            },
        )
        val row2 = KeyboardRow(
            keys = row2Symbols.mapIndexed { idx, sym ->
                KeyDefinition(
                    id = "sym_s2_$idx",
                    primaryLabel = sym,
                    primaryAction = KeyAction.CommitPunctuation(sym),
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
                    size = KeySize.Wide,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Numbers and basic symbols",
                ),
            )
            row3Symbols.forEachIndexed { idx, sym ->
                add(
                    KeyDefinition(
                        id = "sym_s3_$idx",
                        primaryLabel = sym,
                        primaryAction = KeyAction.CommitPunctuation(sym),
                        accessibilityLabel = sym,
                    ),
                )
            }
            add(CommonLayoutKeys.backspaceKey())
        }
        val row4 = CommonLayoutKeys.buildBottomRow(
            modeSwitchLabel = "ABC",
            targetMode = KeyboardMode.ALPHABET,
            editor = editor,
        )
        return KeyboardLayout(
            mode = KeyboardMode.SYMBOL,
            languageTag = languageTag,
            rows = listOf(row1, row2, KeyboardRow(row3Keys), row4),
        )
    }
}
