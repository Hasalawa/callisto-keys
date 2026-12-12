package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.ai.model.RewriteStyle
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.common.SystemTimeProvider
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.AndroidInputTypeConstants
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEnginePhase5FlowTest {

    private class InMemoryTextBridge : TextEditingBridge {
        val text = StringBuilder()

        override fun commitText(text: String, newCursorPosition: Int): Boolean {
            this.text.append(text)
            return true
        }

        override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean = true

        override fun finishComposingText(): Boolean = true

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            val del = beforeLength.coerceAtMost(text.length)
            if (del > 0) {
                text.delete(text.length - del, text.length)
            }
            return true
        }

        override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
            deleteSurroundingText(beforeLength, afterLength)

        override fun getTextBeforeCursor(maxChars: Int): CharSequence? = text.takeLast(maxChars)
        override fun getTextAfterCursor(maxChars: Int): CharSequence? = ""
        override fun getSelectedText(): CharSequence? = null
        override fun setSelection(start: Int, end: Int): Boolean = true
        override fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean = true
        override fun performEditorAction(action: com.callisto.keys.keyboard.engine.config.ImeActionType): Boolean = true
    }

    private fun createProcessor(bridge: InMemoryTextBridge): KeyEventProcessor = KeyEventProcessor(
        dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
        timeProvider = SystemTimeProvider(),
    )

    @Test
    fun englishTypingSurfacesSuggestionsNextWordAndReplacement() {
        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)

        "how".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        assertTrue(processor.state.value.composingState.smartSuggestions.isNotEmpty())

        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        "are".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))

        val nextWords = processor.state.value.composingState.smartSuggestions
        assertEquals(listOf("you", "we", "they"), nextWords.map { it.text })
        assertTrue(nextWords.all { it.suggestionType == SuggestionType.NEXT_WORD })

        processor.process(KeyboardEvent.SuggestionSelected(nextWords.first()))
        assertEquals("how are you ", bridge.text.toString())
    }

    @Test
    fun balancedAutocorrectAppliesOnSpaceAndRevertsOnImmediateBackspace() {
        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)
        processor.process(
            KeyboardEvent.ConfigurationUpdated(
                KeyboardConfiguration(autocorrectionLevel = AutocorrectionLevel.BALANCED),
            ),
        )

        "teh".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        assertEquals("the ", bridge.text.toString())

        // Immediate Backspace undoes the automatic correction back to "teh"
        processor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward))
        assertEquals("teh", bridge.text.toString())
    }

    @Test
    fun conservativeAutocorrectSuggestsWithoutForcedRewrite() {
        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)
        processor.process(
            KeyboardEvent.ConfigurationUpdated(
                KeyboardConfiguration(autocorrectionLevel = AutocorrectionLevel.CONSERVATIVE),
            ),
        )

        "hellp".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        assertTrue(processor.state.value.composingState.smartSuggestions.any { it.text == "hello" })

        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        assertEquals("hellp ", bridge.text.toString())
    }

    @Test
    fun sentenceAssistProducesLocalGrammarFixAndAppliesReplacement() {
        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)

        processor.process(
            KeyboardEvent.SelectionChanged(
                selectionStart = 0,
                selectionEnd = 7,
                selectedText = "I am go",
            ),
        )
        processor.process(KeyboardEvent.RequestSentenceAssist(RewriteStyle.GRAMMAR_FIX))
        assertTrue(processor.state.value.composingState.sentenceAssistVisible)
        val firstFix = processor.state.value.composingState.sentenceAssistSuggestions.first()
        assertEquals("I am going", firstFix.text)

        processor.process(KeyboardEvent.ApplySentenceAssist(firstFix))
        assertFalse(processor.state.value.composingState.sentenceAssistVisible)
        assertTrue(bridge.text.toString().contains("I am going"))
    }

    @Test
    fun sensitiveAndNoPersonalizedLearningFlagsEnforced() {
        val noLearnEditor = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT,
            imeOptions = AndroidInputTypeConstants.IME_FLAG_NO_PERSONALIZED_LEARNING,
        )
        assertTrue(noLearnEditor.noPersonalizedLearning)
        assertFalse(noLearnEditor.isSensitive)

        val passwordEditor = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = 0,
        )
        assertTrue(passwordEditor.isSensitive)
        assertTrue(passwordEditor.noSuggestions)

        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(passwordEditor))
        "hello".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        assertTrue(processor.state.value.composingState.smartSuggestions.isEmpty())
    }

    @Test
    fun dismissSuggestionsClearsStripUntilNextWordChar() {
        val bridge = InMemoryTextBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.ENGLISH))
        "me".forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
        assertTrue(processor.state.value.composingState.smartSuggestions.isNotEmpty())

        processor.process(KeyboardEvent.DismissSuggestions)
        assertTrue(processor.state.value.composingState.smartSuggestions.isEmpty())
        assertTrue(processor.state.value.composingState.suggestionsDismissed)

        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText("e")))
        assertFalse(processor.state.value.composingState.suggestionsDismissed)
        assertTrue(processor.state.value.composingState.smartSuggestions.isNotEmpty())
    }
}
