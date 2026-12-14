package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.AndroidInputTypeConstants
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.editing.UnicodeGraphemeAnalyzer
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilingualTypingFlowTest {

    /**
     * Stateful in-memory [TextEditingBridge] simulating real Android InputConnection
     * composing spans, commits, grapheme deletion, and cursor movement.
     */
    private class FakeEditorBridge : TextEditingBridge {
        val text = StringBuilder()
        var cursor: Int = 0
        var composingStart: Int = -1
        var composingEnd: Int = -1
        val performedActions = mutableListOf<ImeActionType>()

        override fun commitText(text: String, newCursorPosition: Int): Boolean {
            if (composingStart >= 0 && composingEnd >= composingStart) {
                this.text.replace(composingStart, composingEnd, text)
                cursor = composingStart + text.length
                composingStart = -1
                composingEnd = -1
            } else {
                this.text.insert(cursor, text)
                cursor += text.length
            }
            return true
        }

        override fun setComposingText(text: CharSequence, newCursorPosition: Int): Boolean {
            if (composingStart >= 0 && composingEnd >= composingStart) {
                this.text.replace(composingStart, composingEnd, text.toString())
                composingEnd = composingStart + text.length
            } else {
                composingStart = cursor
                this.text.insert(cursor, text)
                composingEnd = composingStart + text.length
            }
            cursor = composingEnd
            return true
        }

        override fun finishComposingText(): Boolean {
            composingStart = -1
            composingEnd = -1
            return true
        }

        override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
            val start = (cursor - beforeLength).coerceAtLeast(0)
            val end = (cursor + afterLength).coerceAtMost(text.length)
            text.delete(start, end)
            cursor = start
            composingStart = -1
            composingEnd = -1
            return true
        }

        override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
            deleteSurroundingText(beforeLength, afterLength)

        override fun getTextBeforeCursor(maxChars: Int): CharSequence =
            text.substring((cursor - maxChars).coerceAtLeast(0), cursor)

        override fun getTextAfterCursor(maxChars: Int): CharSequence =
            text.substring(cursor, (cursor + maxChars).coerceAtMost(text.length))

        override fun getSelectedText(): CharSequence? = null

        override fun setSelection(start: Int, end: Int): Boolean {
            cursor = end.coerceIn(0, text.length)
            return true
        }

        override fun sendKeyEvent(keyCode: BridgeKeyCode): Boolean = true

        override fun performEditorAction(action: ImeActionType): Boolean {
            performedActions.add(action)
            return true
        }
    }

    private class FakeClock : TimeProvider {
        var now = 1_000L
        override fun elapsedRealtimeMillis(): Long = now
    }

    private fun createProcessor(bridge: FakeEditorBridge): KeyEventProcessor {
        return KeyEventProcessor(
            dispatcher = KeyActionDispatcher(TextEditingController(bridge)),
            timeProvider = FakeClock(),
        )
    }

    private fun typeLetters(processor: KeyEventProcessor, word: String) {
        word.forEach { ch ->
            processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText(ch.toString())))
        }
    }

    @Test
    fun `sinhala phonetic typing produces all required Phase 3 words via composing and space commit`() {
        val requiredCases = listOf(
            "amma" to "අම්මා",
            "api" to "අපි",
            "mama" to "මම",
            "oyata" to "ඔයාට",
            "kohomada" to "කොහොමද",
            "sinhala" to "සිංහල",
            "gedara" to "ගෙදර",
            "hari" to "හරි",
            "yanawa" to "යනවා",
        )

        requiredCases.forEach { (latin, expectedSinhala) ->
            val bridge = FakeEditorBridge()
            val processor = createProcessor(bridge)
            processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))
            processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))

            typeLetters(processor, latin)
            assertEquals("Composing preview mismatch for $latin", expectedSinhala, bridge.text.toString())
            assertTrue("Expected active composing span for $latin", bridge.composingStart >= 0)

            processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
            assertEquals("$expectedSinhala ", bridge.text.toString())
            assertEquals(-1, bridge.composingStart)
        }
    }

    @Test
    fun `mixed Sinhala and English sentence works seamlessly without erasing existing text`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))

        // 1. Phonetic Sinhala: "mama" -> "මම"
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))
        typeLetters(processor, "mama")
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        assertEquals("මම ", bridge.text.toString())

        // 2. Switch to English without losing "මම "
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.ENGLISH))
        typeLetters(processor, "today")
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        typeLetters(processor, "office")
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        assertEquals("මම today office ", bridge.text.toString())

        // 3. Switch back to Sinhala Phonetic: "yanawa" -> "යනවා"
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))
        typeLetters(processor, "yanawa")
        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitPunctuation(".")))
        assertEquals("මම today office යනවා.", bridge.text.toString())
    }

    @Test
    fun `backspace recalculates during phonetic composition and deletes Sinhala clusters safely after commit`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))

        // Type "mama" -> "මම", backspace -> "mam" ("මම්"), type "i" -> "mami" ("මමි")
        typeLetters(processor, "mama")
        assertEquals("මම", bridge.text.toString())

        processor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward))
        assertEquals("mam", processor.state.value.composingState.latinBuffer)
        assertEquals("මම්", bridge.text.toString())

        typeLetters(processor, "i")
        assertEquals("මමි", bridge.text.toString())

        // Commit via Space, then delete space + entire "මි" cluster atomically
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        assertEquals("මමි ", bridge.text.toString())
        assertEquals(0, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(""))

        processor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward)) // removes ' '
        processor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward)) // removes "මි"
        assertEquals("ම", bridge.text.toString())
    }

    @Test
    fun `sinhala direct layout commits Unicode directly, uses Page 2 shift, and supplies prefix candidates`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_DIRECT))

        assertTrue(
            processor.state.value.layout.rows[0].keys.any { it.primaryLabel == "ක" },
        )

        // Tap ක + ො ("කො") -> verify composing buffer & direct dictionary candidates ("කොහොමද")
        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText("ක")))
        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText("ො")))
        assertEquals("කො", bridge.text.toString())
        assertTrue(processor.state.value.composingState.candidates.any { it.text == "කොහොමද" })

        // Select candidate chip
        val candidate = WordCandidate(text = "කොහොමද")
        processor.process(KeyboardEvent.CandidateSelected(candidate))
        assertEquals("කොහොමද", bridge.text.toString())
        assertFalse(processor.state.value.composingState.isComposing)

        // Shift switches Sinhala Direct to Page 2 (e.g. ශ, ඇ) and resets cleanly after one tap
        processor.process(KeyboardEvent.KeyPress(KeyAction.Shift))
        assertEquals(ShiftState.ONESHOT, processor.state.value.shiftState)
        assertTrue(processor.state.value.layout.rows[2].keys.any { it.primaryLabel == "ශ" })
        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText("ශ")))
        assertEquals(ShiftState.OFF, processor.state.value.shiftState)
        assertEquals("කොහොමදශ", bridge.text.toString())
    }

    @Test
    fun `sensitive password fields force English disable transliteration and emit zero suggestions`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(
            KeyboardEvent.ConfigurationUpdated(
                KeyboardConfiguration(
                    defaultLanguageMode = LanguageMode.SINHALA_PHONETIC,
                    rememberLastLanguage = false,
                ),
            ),
        )
        processor.process(
            KeyboardEvent.SessionStarted(
                EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
            ),
        )

        assertEquals(LanguageMode.ENGLISH, processor.state.value.languageMode)
        processor.process(KeyboardEvent.CycleLanguageMode)
        assertEquals(LanguageMode.ENGLISH, processor.state.value.languageMode)

        typeLetters(processor, "amma")
        assertEquals("amma", bridge.text.toString())
        assertTrue(processor.state.value.composingState.candidates.isEmpty())
    }

    @Test
    fun `switching fields clears stale composing state and multiline enter commits before newline`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(
            KeyboardEvent.SessionStarted(
                EditorConfiguration(
                    fieldType = EditorFieldType.MULTILINE_TEXT,
                    imeAction = ImeActionType.NEWLINE,
                ),
            ),
        )
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))

        typeLetters(processor, "gedara")
        assertEquals("ගෙදර", bridge.text.toString())

        processor.process(KeyboardEvent.KeyPress(KeyAction.PerformEditorAction))
        assertEquals("ගෙදර\n", bridge.text.toString())
        assertFalse(processor.state.value.composingState.isComposing)

        typeLetters(processor, "api")
        assertEquals("api", processor.state.value.composingState.latinBuffer)

        // Moving to another input field resets composing buffer cleanly
        processor.process(KeyboardEvent.SessionFinished)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default, restarting = false))
        assertFalse(processor.state.value.composingState.isComposing)
        assertEquals("", processor.state.value.composingState.latinBuffer)
    }

    @Test
    fun `cursor move finishes composing cleanly while preserving committed Sinhala text`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.SINHALA_PHONETIC))

        typeLetters(processor, "hari")
        assertEquals("හරි", bridge.text.toString())
        processor.process(KeyboardEvent.SelectionChanged(3, 3))

        processor.process(KeyboardEvent.CursorMove(CursorDirection.LEFT))
        assertEquals(-1, bridge.composingStart)
        assertEquals("හරි", bridge.text.toString())
        assertEquals(1, bridge.cursor) // Moved before "රි" (3 - 2 = 1)
    }

    @Test
    fun `capSentences editor keeps sinhala phonetic unshifted and surfaces suggestions cleanly`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(
            KeyboardEvent.ConfigurationUpdated(
                KeyboardConfiguration(
                    defaultLanguageMode = LanguageMode.SINHALA_PHONETIC,
                    rememberLastLanguage = false,
                ),
            ),
        )
        val capSentencesEditor = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT or
                AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_SENTENCES,
            imeOptions = 0,
        )
        processor.process(KeyboardEvent.SessionStarted(capSentencesEditor))

        assertEquals(LanguageMode.SINHALA_PHONETIC, processor.state.value.languageMode)
        assertEquals(ShiftState.OFF, processor.state.value.shiftState)

        typeLetters(processor, "hari")
        assertEquals("හරි", bridge.text.toString())
        assertTrue(processor.state.value.composingState.smartSuggestions.any { it.text == "හරි" })

        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        typeLetters(processor, "kohomada")
        assertEquals("හරි කොහොමද", bridge.text.toString())
        assertTrue(processor.state.value.composingState.smartSuggestions.any { it.text == "කොහොමද" })
    }

    @Test
    fun `singlish typing in english mode suggests and replaces with selected Singlish word`() {
        val bridge = FakeEditorBridge()
        val processor = createProcessor(bridge)
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration.Default))
        processor.process(KeyboardEvent.SetLanguageMode(LanguageMode.ENGLISH))

        typeLetters(processor, "kohom")
        assertEquals("kohom", bridge.text.toString())
        val suggestions = processor.state.value.composingState.smartSuggestions
        val singlishMatch = suggestions.firstOrNull { it.text == "kohomada" }
        assertTrue("Expected kohomada in English-mode Singlish suggestions, got ${suggestions.map { it.text }}", singlishMatch != null)

        processor.process(KeyboardEvent.SuggestionSelected(singlishMatch!!))
        assertEquals("kohomada", bridge.text.toString())
    }
}
