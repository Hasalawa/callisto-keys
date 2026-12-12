package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState

/**
 * Dedicated 4x4 numeric and phone dialpad layouts free of inappropriate text punctuation.
 */
object NumericPadLayout {

    fun buildNumberPad(editor: EditorConfiguration, languageTag: String = "en-US"): KeyboardLayout {
        val rows = listOf(
            KeyboardRow(
                listOf(
                    padDigit("1"),
                    padDigit("2"),
                    padDigit("3"),
                    padFunc("pad_dash", "-", KeyAction.CommitPunctuation("-"), "Minus"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("4"),
                    padDigit("5"),
                    padDigit("6"),
                    padFunc("pad_space", "␣", KeyAction.InsertSpace, "Space"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("7"),
                    padDigit("8"),
                    padDigit("9"),
                    CommonLayoutKeys.backspaceKey(size = KeySize.Standard),
                ),
            ),
            KeyboardRow(
                listOf(
                    padFunc("pad_comma", ",", KeyAction.CommitPunctuation(","), "Comma"),
                    padDigit("0"),
                    padFunc("pad_dot", ".", KeyAction.CommitPunctuation("."), "Decimal point"),
                    CommonLayoutKeys.enterKey(editor, size = KeySize.Standard),
                ),
            ),
        )
        return KeyboardLayout(mode = KeyboardMode.NUMBER_PAD, languageTag = languageTag, rows = rows)
    }

    fun buildPhonePad(editor: EditorConfiguration, languageTag: String = "en-US"): KeyboardLayout {
        val rows = listOf(
            KeyboardRow(
                listOf(
                    padDigit("1"),
                    padDigit("2", "ABC"),
                    padDigit("3", "DEF"),
                    padFunc("phone_dash", "-", KeyAction.CommitPunctuation("-"), "Hyphen"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("4", "GHI"),
                    padDigit("5", "JKL"),
                    padDigit("6", "MNO"),
                    padFunc("phone_space", "␣", KeyAction.InsertSpace, "Space"),
                ),
            ),
            KeyboardRow(
                listOf(
                    padDigit("7", "PQRS"),
                    padDigit("8", "TUV"),
                    padDigit("9", "WXYZ"),
                    CommonLayoutKeys.backspaceKey(size = KeySize.Standard),
                ),
            ),
            KeyboardRow(
                listOf(
                    padFunc("phone_star", "*", KeyAction.CommitPunctuation("*"), "Star"),
                    KeyDefinition(
                        id = "pad_0",
                        primaryLabel = "0",
                        secondaryLabel = "+",
                        primaryAction = KeyAction.CommitText("0"),
                        longPressAction = KeyAction.CommitText("+"),
                        longPressOptions = listOf(PopupOption("+"), PopupOption("0")),
                        accessibilityLabel = "0, hold for plus",
                    ),
                    padFunc("phone_hash", "#", KeyAction.CommitPunctuation("#"), "Pound"),
                    CommonLayoutKeys.enterKey(editor, size = KeySize.Standard),
                ),
            ),
        )
        return KeyboardLayout(mode = KeyboardMode.PHONE_PAD, languageTag = languageTag, rows = rows)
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
}

/**
 * Central layout resolver. Supports pluggable layout expansion in Phase 3 (e.g. Sinhala layouts)
 * via [languageTag] while guaranteeing validated [KeyboardLayout] outputs.
 */
object KeyboardLayoutEngine {

    fun buildLayout(
        mode: KeyboardMode,
        shiftState: ShiftState,
        languageTag: String = "en-US",
        editorConfiguration: EditorConfiguration = EditorConfiguration.Default,
        languageMode: LanguageMode = inferLanguageMode(languageTag),
    ): KeyboardLayout {
        return when (mode) {
            KeyboardMode.ALPHABET -> {
                if (languageMode == LanguageMode.SINHALA_DIRECT) {
                    SinhalaDirectLayout.build(shiftState, editorConfiguration, languageTag)
                } else {
                    AlphabetLayout.build(shiftState, editorConfiguration, languageTag)
                }
            }
            KeyboardMode.NUMBER -> NumberLayout.build(editorConfiguration, languageTag)
            KeyboardMode.SYMBOL -> SymbolLayout.build(editorConfiguration, languageTag)
            KeyboardMode.NUMBER_PAD -> NumericPadLayout.buildNumberPad(editorConfiguration, languageTag)
            KeyboardMode.PHONE_PAD -> NumericPadLayout.buildPhonePad(editorConfiguration, languageTag)
        }
    }

    private fun inferLanguageMode(languageTag: String): LanguageMode = when {
        languageTag.startsWith("si-LK-direct") -> LanguageMode.SINHALA_DIRECT
        languageTag.startsWith("si") -> LanguageMode.SINHALA_PHONETIC
        else -> LanguageMode.ENGLISH
    }
}
