package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.domain.model.KeyboardHeightPreset
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KeyboardEventProcessorTest {

    private class TestTimeProvider(var now: Long = 1_000L) : TimeProvider {
        override fun elapsedRealtimeMillis(): Long = now
    }

    private lateinit var icHandler: InputConnectionHandler
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var processor: KeyboardEventProcessor

    @Before
    fun setUp() {
        icHandler = mockk(relaxed = true) {
            every { insertText(any()) } returns true
            every { deleteBeforeCursor(any()) } returns true
            every { insertSpace() } returns true
            every { insertNewLine() } returns true
            every { performEditorAction(any()) } returns true
        }
        timeProvider = TestTimeProvider()
        processor = KeyboardEventProcessor(icHandler, timeProvider)
    }

    @Test
    fun `single shift capitalizes next letter then auto-reverts to unshifted`() {
        processor.onKeyPress(KeyAction.Shift)
        assertEquals(ShiftState.SHIFTED, processor.state.value.shiftState)

        processor.onKeyPress(KeyAction.CommitText("a"))
        verify { icHandler.insertText("A") }
        assertEquals(ShiftState.UNSHIFTED, processor.state.value.shiftState)
    }

    @Test
    fun `double tapping shift within window activates caps lock`() {
        processor.onKeyPress(KeyAction.Shift)
        assertEquals(ShiftState.SHIFTED, processor.state.value.shiftState)

        timeProvider.now += 200L
        processor.onKeyPress(KeyAction.Shift)
        assertEquals(ShiftState.CAPS_LOCK, processor.state.value.shiftState)

        processor.onKeyPress(KeyAction.CommitText("k"))
        processor.onKeyPress(KeyAction.CommitText("l"))
        verify { icHandler.insertText("K") }
        verify { icHandler.insertText("L") }
        assertEquals(ShiftState.CAPS_LOCK, processor.state.value.shiftState)

        processor.onKeyPress(KeyAction.Shift)
        assertEquals(ShiftState.UNSHIFTED, processor.state.value.shiftState)
    }

    @Test
    fun `second shift tap outside double-tap window returns to unshifted`() {
        processor.onKeyPress(KeyAction.Shift)
        timeProvider.now += 600L
        processor.onKeyPress(KeyAction.Shift)
        assertEquals(ShiftState.UNSHIFTED, processor.state.value.shiftState)
    }

    @Test
    fun `long pressing shift toggles caps lock`() {
        val shiftKey = processor.state.value.layout.rows[2].keys.first()
        val consumed = processor.onKeyLongPress(shiftKey)

        assertTrue(consumed)
        assertEquals(ShiftState.CAPS_LOCK, processor.state.value.shiftState)

        processor.onKeyLongPress(shiftKey)
        assertEquals(ShiftState.UNSHIFTED, processor.state.value.shiftState)
    }

    @Test
    fun `backspace repeat and space delegate to InputConnectionHandler`() {
        val backspaceKey = processor.state.value.layout.rows[2].keys.last()
        processor.onKeyPress(KeyAction.Backspace)
        assertTrue(processor.onKeyRepeat(backspaceKey))
        processor.onKeyPress(KeyAction.Space)

        verify(exactly = 2) { icHandler.deleteBeforeCursor(1) }
        verify(exactly = 1) { icHandler.insertSpace() }
    }

    @Test
    fun `enter performs editor action or falls back to newline when unhandled`() {
        processor.onStartInput(
            EditorContext(
                fieldType = EditorFieldType.TEXT,
                imeAction = ImeActionType.SEARCH,
            ),
        )
        processor.onKeyPress(KeyAction.Enter)
        verify(exactly = 1) { icHandler.performEditorAction(ImeActionType.SEARCH) }
        verify(exactly = 0) { icHandler.insertNewLine() }

        every { icHandler.performEditorAction(ImeActionType.SEARCH) } returns false
        processor.onKeyPress(KeyAction.Enter)
        verify(exactly = 1) { icHandler.insertNewLine() }
    }

    @Test
    fun `onStartInput selects number pad or phone pad for numeric fields`() {
        processor.onStartInput(EditorContext(fieldType = EditorFieldType.NUMBER))
        assertEquals(KeyboardMode.NUMBER_PAD, processor.state.value.mode)

        processor.onStartInput(EditorContext(fieldType = EditorFieldType.PHONE))
        assertEquals(KeyboardMode.PHONE_PAD, processor.state.value.mode)
    }

    @Test
    fun `switching modes updates layout cleanly`() {
        processor.onKeyPress(KeyAction.SwitchMode(KeyboardMode.NUMBER))
        assertEquals(KeyboardMode.NUMBER, processor.state.value.mode)

        processor.onKeyPress(KeyAction.SwitchMode(KeyboardMode.SYMBOL))
        assertEquals(KeyboardMode.SYMBOL, processor.state.value.mode)

        processor.onKeyPress(KeyAction.SwitchMode(KeyboardMode.ALPHABET))
        assertEquals(KeyboardMode.ALPHABET, processor.state.value.mode)
    }

    @Test
    fun `configuration validation rejects invalid timing bounds`() {
        val valid = KeyboardConfiguration(heightPreset = KeyboardHeightPreset.TALL).validate()
        assertTrue(valid.isSuccess)

        val invalid = KeyboardConfiguration(doubleTapShiftWindowMs = 10L).validate()
        assertFalse(invalid.isSuccess)
    }
}
