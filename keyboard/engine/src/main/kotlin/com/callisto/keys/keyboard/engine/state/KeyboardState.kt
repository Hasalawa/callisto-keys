package com.callisto.keys.keyboard.engine.state

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.UndoAutocorrectState
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.layout.KeyboardLayout
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.layout.PopupOption

/**
 * Records the most recently auto-inserted swipe word so tapping an alternative
 * suggestion chip replaces it cleanly without duplicating text.
 */
data class SwipeCommitState(
    val insertedWord: String,
    val leadingSpace: Boolean,
    val languageMode: LanguageMode,
)

/**
 * Active phonetic or direct Sinhala composition state paired with offline suggestions.
 */
data class ComposingState(
    val latinBuffer: String = "",
    val directBuffer: String = "",
    val activeComposingText: String = "",
    val candidates: List<WordCandidate> = emptyList(),
    val englishBuffer: String = "",
    val textBeforeCursorWindow: String = "",
    val smartSuggestions: List<AISuggestion> = emptyList(),
    val isAiLoading: Boolean = false,
    val suggestionsDismissed: Boolean = false,
    val lastAutocorrectUndo: UndoAutocorrectState? = null,
    val selectedTextPreview: String = "",
    val sentenceAssistVisible: Boolean = false,
    val sentenceAssistStyle: RewriteStyle = RewriteStyle.GRAMMAR_FIX,
    val sentenceAssistSuggestions: List<AISuggestion> = emptyList(),
    val lastSwipeCommit: SwipeCommitState? = null,
    val pendingSwipeLeadingSpace: Boolean = false,
) {
    val isComposing: Boolean
        get() = latinBuffer.isNotEmpty() || directBuffer.isNotEmpty() || activeComposingText.isNotEmpty()
}

/**
 * Transient interaction state separated from layout identity so popup/visibility updates
 * do not trigger full keyboard layout rebuilds.
 */
data class KeyboardInteractionState(
    val activePopupKeyId: String? = null,
    val popupAnchorCenterXNorm: Float = 0.5f,
    val popupAnchorTopNorm: Float = 0.5f,
    val popupOptions: List<PopupOption> = emptyList(),
    val highlightedPopupIndex: Int = 0,
    val isRepeatingDelete: Boolean = false,
    val isVisible: Boolean = false,
    val lastShiftTapMillis: Long = Long.MIN_VALUE,
) {
    val hasActivePopup: Boolean
        get() = activePopupKeyId != null && popupOptions.isNotEmpty()
}

/**
 * Complete immutable keyboard state observed by `:keyboard:presentation` and `:keyboard:service`.
 */
data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.ALPHABET,
    val shiftState: ShiftState = ShiftState.OFF,
    val languageMode: LanguageMode = LanguageMode.ENGLISH,
    val languageTag: String = languageMode.languageTag,
    val editorConfiguration: EditorConfiguration = EditorConfiguration.Default,
    val cursorState: CursorState = CursorState(),
    val composingState: ComposingState = ComposingState(),
    val interactionState: KeyboardInteractionState = KeyboardInteractionState(),
    val layout: KeyboardLayout = KeyboardLayoutEngine.buildLayout(
        mode = KeyboardMode.ALPHABET,
        shiftState = ShiftState.OFF,
        languageTag = LanguageMode.ENGLISH.languageTag,
        editorConfiguration = EditorConfiguration.Default,
        languageMode = LanguageMode.ENGLISH,
    ),
    val configuration: KeyboardConfiguration = KeyboardConfiguration(),
) {
    val isCapsLock: Boolean
        get() = shiftState == ShiftState.CAPS_LOCK

    val isNumericMode: Boolean
        get() = mode == KeyboardMode.NUMBER || mode == KeyboardMode.NUMBER_PAD || mode == KeyboardMode.PHONE_PAD

    val isSymbolMode: Boolean
        get() = mode == KeyboardMode.SYMBOL
}
