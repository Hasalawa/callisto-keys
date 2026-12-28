package com.callisto.keys.keyboard.engine.event

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.layout.KeyDefinition

/**
 * Input events consumed by [com.callisto.keys.keyboard.engine.state.KeyboardStateReducer]
 * and [KeyEventProcessor].
 */
sealed interface KeyboardEvent {
    data class KeyPress(val action: KeyAction) : KeyboardEvent
    data class KeyLongPress(
        val key: KeyDefinition,
        val anchorCenterXNorm: Float = 0.5f,
        val anchorTopNorm: Float = 0.5f,
    ) : KeyboardEvent
    data class KeyRepeat(val key: KeyDefinition) : KeyboardEvent
    data class PopupOptionHover(val index: Int) : KeyboardEvent
    data class PopupOptionCommit(val index: Int) : KeyboardEvent
    data object PopupDismiss : KeyboardEvent

    data object SpacebarCursorStart : KeyboardEvent
    data class SpacebarCursorMove(val direction: CursorDirection, val steps: Int = 1) : KeyboardEvent
    data object SpacebarCursorEnd : KeyboardEvent

    data class CursorMove(val direction: CursorDirection) : KeyboardEvent
    data class SelectText(val direction: CursorDirection) : KeyboardEvent

    data object CycleLanguageMode : KeyboardEvent
    data class SetLanguageMode(val languageMode: LanguageMode) : KeyboardEvent
    data class CandidateSelected(val candidate: WordCandidate) : KeyboardEvent
    data class SuggestionSelected(val suggestion: AISuggestion) : KeyboardEvent
    data class SmartSuggestionsUpdated(
        val suggestions: List<AISuggestion>,
        val isAiLoading: Boolean = false,
        val currentWordSnapshot: String = "",
    ) : KeyboardEvent
    data object DismissSuggestions : KeyboardEvent
    data class RequestSentenceAssist(val style: RewriteStyle = RewriteStyle.GRAMMAR_FIX) : KeyboardEvent
    data class SentenceAssistUpdated(
        val originalText: String,
        val style: RewriteStyle,
        val suggestions: List<AISuggestion>,
    ) : KeyboardEvent
    data class ApplySentenceAssist(val suggestion: AISuggestion) : KeyboardEvent
    data object DismissSentenceAssist : KeyboardEvent

    data class SwipeWordCommitted(
        val word: String,
        val leadingSpace: Boolean,
        val suggestions: List<AISuggestion>,
        val languageMode: LanguageMode,
    ) : KeyboardEvent

    data class SwipeCandidatesReady(
        val suggestions: List<AISuggestion>,
        val leadingSpace: Boolean,
        val languageMode: LanguageMode,
    ) : KeyboardEvent

    data class SessionStarted(
        val editorConfiguration: EditorConfiguration,
        val restarting: Boolean = false,
    ) : KeyboardEvent
    data object SessionVisible : KeyboardEvent
    data object SessionFinished : KeyboardEvent
    data class SelectionChanged(
        val selectionStart: Int,
        val selectionEnd: Int,
        val selectedText: String = "",
        val textBeforeCursor: String = "",
    ) : KeyboardEvent
    data class ConfigurationUpdated(val configuration: KeyboardConfiguration) : KeyboardEvent
    data object CancelInteractions : KeyboardEvent
}
