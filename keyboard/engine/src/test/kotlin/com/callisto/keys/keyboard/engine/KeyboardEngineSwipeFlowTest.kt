package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardState
import com.callisto.keys.keyboard.engine.state.KeyboardStateReducer
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineSwipeFlowTest {

    private fun swipeSuggestion(word: String, conf: Float = 0.85f) = AISuggestion(
        text = word,
        originalInput = word,
        language = "en",
        suggestionType = SuggestionType.SWIPE_CANDIDATE,
        confidenceScore = conf,
        source = SuggestionSource.SWIPE_DECODER,
    )

    @Test
    fun swipeCommitInsertsWordResetsOneShotShiftAndAlternativeReplacesInPlace() {
        val initial = KeyboardState(
            languageMode = LanguageMode.ENGLISH,
            shiftState = ShiftState.ONESHOT,
        )
        val suggestions = listOf(swipeSuggestion("Hello", 0.9f), swipeSuggestion("Help", 0.72f))

        val committed = KeyboardStateReducer.reduce(
            state = initial,
            event = KeyboardEvent.SwipeWordCommitted(
                word = "Hello",
                leadingSpace = false,
                suggestions = suggestions,
                languageMode = LanguageMode.ENGLISH,
            ),
            nowMillis = 100L,
        )
        assertEquals(ShiftState.OFF, committed.state.shiftState)
        assertEquals(listOf(KeyAction.CommitText("Hello")), committed.actions)
        assertEquals("Hello", committed.state.composingState.lastSwipeCommit?.insertedWord)

        val replaced = KeyboardStateReducer.reduce(
            state = committed.state,
            event = KeyboardEvent.SuggestionSelected(suggestions[1]),
            nowMillis = 200L,
        )
        assertEquals(listOf(KeyAction.ReplaceBeforeCursor(5, "Help")), replaced.actions)
        assertNull(replaced.state.composingState.lastSwipeCommit)
    }

    @Test
    fun swipeCandidatesReadyShowsOptionsWithoutInsertingAndSensitiveFieldBlocksSwipe() {
        val base = KeyboardState(languageMode = LanguageMode.ENGLISH)
        val suggestions = listOf(swipeSuggestion("world", 0.35f), swipeSuggestion("word", 0.33f))

        val pending = KeyboardStateReducer.reduce(
            state = base,
            event = KeyboardEvent.SwipeCandidatesReady(
                suggestions = suggestions,
                leadingSpace = true,
                languageMode = LanguageMode.ENGLISH,
            ),
            nowMillis = 100L,
        )
        assertTrue(pending.actions.isEmpty())
        assertTrue(pending.state.composingState.pendingSwipeLeadingSpace)

        val chosen = KeyboardStateReducer.reduce(
            state = pending.state,
            event = KeyboardEvent.SuggestionSelected(suggestions[0]),
            nowMillis = 150L,
        )
        assertEquals(listOf(KeyAction.CommitText(" world")), chosen.actions)

        val sensitive = base.copy(
            editorConfiguration = EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
        )
        val blocked = KeyboardStateReducer.reduce(
            state = sensitive,
            event = KeyboardEvent.SwipeWordCommitted("secret", false, suggestions, LanguageMode.ENGLISH),
            nowMillis = 200L,
        )
        assertTrue(blocked.actions.isEmpty())
    }
}
