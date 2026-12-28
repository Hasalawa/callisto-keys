package com.callisto.keys.keyboard.service

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.AutoCapMode
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardState
import com.callisto.keys.keyboard.engine.state.ShiftState
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.usecase.DecodeSwipeGestureUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Orchestrates off-main-thread swipe decoding, stale-job cancellation, session-token checks,
 * boundary spacing, capitalization, and mapping into [KeyboardEvent]s.
 */
class SwipeCandidateController(
    private val scope: CoroutineScope,
    private val dispatcherProvider: DispatcherProvider,
    private val decodeSwipeGestureUseCase: DecodeSwipeGestureUseCase,
) {
    private var activeDecodeJob: Job? = null

    fun onSwipeCompleted(
        path: GesturePath,
        geometry: KeyboardGeometry,
        state: KeyboardState,
        preferences: KeyboardPreferences,
        inputSessionToken: Long,
        currentSessionTokenProvider: () -> Long,
        textBeforeCursorProvider: () -> String,
        onResultEvent: (KeyboardEvent) -> Unit,
    ) {
        cancelPending()
        if (state.editorConfiguration.isSensitive || !preferences.swipeTypingEnabled) {
            return
        }

        val swipeConfig = SwipeConfiguration.fromPreferences(preferences)
        val textBeforeCursor = textBeforeCursorProvider()
        val shiftStateAtSwipe = state.shiftState
        val autoCapMode = state.editorConfiguration.autoCapMode
        val maxCandidates = preferences.swipeCandidateCount.coerceIn(1, 5)
        val autoInsert = preferences.swipeAutoInsertEnabled

        activeDecodeJob = scope.launch(dispatcherProvider.default) {
            val result = decodeSwipeGestureUseCase(
                path = path,
                geometry = geometry,
                config = swipeConfig,
                textBeforeCursor = textBeforeCursor,
                isSensitiveField = state.editorConfiguration.isSensitive,
            )
            if (result !is GestureResult.Recognized || result.candidates.isEmpty()) {
                return@launch
            }
            if (inputSessionToken != currentSessionTokenProvider()) {
                return@launch
            }

            val leadingSpace = shouldInsertLeadingSpace(textBeforeCursor)
            val aiSuggestions = result.candidates
                .take(maxCandidates)
                .map { candidate ->
                    val cased = applyCapitalization(
                        word = candidate.word,
                        languageMode = candidate.languageMode,
                        shiftState = shiftStateAtSwipe,
                        autoCapMode = autoCapMode,
                        textBeforeCursor = textBeforeCursor,
                    )
                    AISuggestion(
                        text = cased,
                        originalInput = candidate.rawKeySequence,
                        language = candidate.languageTag,
                        suggestionType = SuggestionType.SWIPE_CANDIDATE,
                        confidenceScore = candidate.confidence,
                        source = SuggestionSource.SWIPE_DECODER,
                        replacementRange = ReplacementRange(
                            beforeCursorChars = if (autoInsert && !result.isLowConfidence) cased.length else 0,
                            replacesComposing = false,
                        ),
                        explanation = if (candidate.isExperimental) "Experimental Sinhala swipe" else null,
                    )
                }
                .distinctBy { if (it.language == "en") it.text.lowercase() else it.text }

            if (aiSuggestions.isEmpty()) return@launch

            val event = if (autoInsert && !result.isLowConfidence) {
                KeyboardEvent.SwipeWordCommitted(
                    word = aiSuggestions.first().text,
                    leadingSpace = leadingSpace,
                    suggestions = aiSuggestions,
                    languageMode = geometry.languageMode,
                )
            } else {
                KeyboardEvent.SwipeCandidatesReady(
                    suggestions = aiSuggestions,
                    leadingSpace = leadingSpace,
                    languageMode = geometry.languageMode,
                )
            }

            withContext(dispatcherProvider.main) {
                if (inputSessionToken == currentSessionTokenProvider()) {
                    onResultEvent(event)
                }
            }
        }
    }

    fun cancelPending() {
        activeDecodeJob?.cancel()
        activeDecodeJob = null
    }

    companion object {
        internal fun shouldInsertLeadingSpace(textBeforeCursor: String): Boolean {
            if (textBeforeCursor.isEmpty()) return false
            val last = textBeforeCursor.last()
            if (last.isWhitespace()) return false
            return last !in NO_SPACE_AFTER_CHARS
        }

        internal fun applyCapitalization(
            word: String,
            languageMode: LanguageMode,
            shiftState: ShiftState,
            autoCapMode: AutoCapMode,
            textBeforeCursor: String,
        ): String {
            if (word.isEmpty() || languageMode != LanguageMode.ENGLISH) return word
            return when {
                shiftState == ShiftState.CAPS_LOCK -> word.uppercase()
                shiftState == ShiftState.ONESHOT -> word.replaceFirstChar { it.uppercaseChar() }
                autoCapMode == AutoCapMode.CHARACTERS -> word.uppercase()
                autoCapMode == AutoCapMode.WORDS &&
                    (textBeforeCursor.isEmpty() || textBeforeCursor.last().isWhitespace()) ->
                    word.replaceFirstChar { it.uppercaseChar() }
                autoCapMode == AutoCapMode.SENTENCES && isSentenceStart(textBeforeCursor) ->
                    word.replaceFirstChar { it.uppercaseChar() }
                else -> word
            }
        }

        private fun isSentenceStart(textBeforeCursor: String): Boolean {
            if (textBeforeCursor.isEmpty()) return true
            val trimmed = textBeforeCursor.trimEnd { it == ' ' || it == '\t' }
            if (trimmed.isEmpty()) return true
            val last = trimmed.last()
            return last == '.' || last == '!' || last == '?' || last == '\n'
        }

        private val NO_SPACE_AFTER_CHARS = setOf('(', '[', '{', '"', '\'', '/', '-', '\n', '\r', '\t')
    }
}
