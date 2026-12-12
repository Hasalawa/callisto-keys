package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState

internal object CommonLayoutKeys {

    fun backspaceKey(size: KeySize = KeySize.Wide): KeyDefinition = KeyDefinition(
        id = "key_backspace",
        primaryLabel = "",
        primaryAction = KeyAction.DeleteBackward,
        size = size,
        visualStyle = KeyVisualStyle.FUNCTIONAL,
        icon = KeyIcon.BACKSPACE,
        isRepeatable = true,
        accessibilityLabel = "Backspace",
    )

    fun enterKey(editor: EditorConfiguration, size: KeySize = KeySize.Wide): KeyDefinition {
        val (icon, label, accessibility) = when (editor.imeAction) {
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
            primaryAction = KeyAction.PerformEditorAction,
            size = size,
            visualStyle = KeyVisualStyle.ACCENT_ACTION,
            icon = icon,
            accessibilityLabel = accessibility,
        )
    }

    fun buildBottomRow(
        modeSwitchLabel: String,
        targetMode: KeyboardMode,
        editor: EditorConfiguration,
        languageMode: LanguageMode = LanguageMode.ENGLISH,
    ): KeyboardRow {
        val (leftChar, leftLabel, leftOptions) = when (editor.fieldType) {
            EditorFieldType.EMAIL -> Triple(
                "@",
                "At sign, hold for email punctuation",
                listOf(PopupOption("@"), PopupOption(".com"), PopupOption("_"), PopupOption("-"), PopupOption("+")),
            )
            EditorFieldType.URI -> Triple(
                "/",
                "Slash, hold for URL tokens",
                listOf(PopupOption("/"), PopupOption("https://"), PopupOption("www."), PopupOption(".com"), PopupOption(":")),
            )
            else -> Triple(
                ",",
                "Comma, hold for punctuation",
                listOf(PopupOption(","), PopupOption(";"), PopupOption(":"), PopupOption("-"), PopupOption("_")),
            )
        }

        val spaceLabel = when {
            editor.isSensitive -> "Callisto · Secure"
            languageMode == LanguageMode.SINHALA_DIRECT -> "සිංහල Direct"
            languageMode == LanguageMode.SINHALA_PHONETIC -> "සිංහල Phonetic"
            else -> "Callisto Keys"
        }

        val periodOptions = listOf(
            PopupOption(".", ".", "Period"),
            PopupOption("?", "?", "Question mark"),
            PopupOption("!", "!", "Exclamation mark"),
            PopupOption(",", ",", "Comma"),
            PopupOption(":", ":", "Colon"),
            PopupOption(";", ";", "Semicolon"),
            PopupOption("-", "-", "Hyphen"),
            PopupOption("'", "'", "Apostrophe"),
            PopupOption("\"", "\"", "Quotation mark"),
        )

        return KeyboardRow(
            keys = listOf(
                KeyDefinition(
                    id = "key_mode_switch",
                    primaryLabel = modeSwitchLabel,
                    primaryAction = KeyAction.SwitchMode(targetMode),
                    size = KeySize.Wide,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Switch keyboard mode to $modeSwitchLabel",
                ),
                KeyDefinition(
                    id = "key_context_left",
                    primaryLabel = leftChar,
                    primaryAction = KeyAction.CommitPunctuation(leftChar),
                    longPressOptions = leftOptions,
                    size = KeySize.Standard,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = leftLabel,
                ),
                KeyDefinition(
                    id = "key_space",
                    primaryLabel = spaceLabel,
                    primaryAction = KeyAction.InsertSpace,
                    size = KeySize.Spacebar,
                    visualStyle = KeyVisualStyle.SPACEBAR,
                    supportsCursorDrag = true,
                    accessibilityLabel = "Space, slide left or right to move cursor",
                ),
                KeyDefinition(
                    id = "key_period",
                    primaryLabel = ".",
                    secondaryLabel = "?",
                    primaryAction = KeyAction.CommitPunctuation("."),
                    longPressAction = KeyAction.CommitPunctuation("?"),
                    longPressOptions = periodOptions,
                    size = KeySize.Standard,
                    visualStyle = KeyVisualStyle.FUNCTIONAL,
                    accessibilityLabel = "Period, hold for punctuation options",
                ),
                enterKey(editor, size = KeySize.Wide),
            ),
        )
    }
}
