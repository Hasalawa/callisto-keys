package com.callisto.keys.keyboard.engine

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.HardwareKeyHandler
import com.callisto.keys.keyboard.engine.event.HardwareKeyInput
import com.callisto.keys.keyboard.engine.event.HardwareKeyResult
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.gesture.KeyGestureHandler
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KeyEventProcessorAndGestureTest {

    private class FakeTimeProvider(var now: Long = 1_000L) : TimeProvider {
        override fun elapsedRealtimeMillis(): Long = now
    }

    private lateinit var bridge: TextEditingBridge
    private lateinit var timeProvider: FakeTimeProvider
    private lateinit var processor: KeyEventProcessor

    @Before
    fun setUp() {
        bridge = mockk(relaxed = true) {
            every { commitText(any(), any()) } returns true
            every { deleteSurroundingText(any(), any()) } returns true
            every { deleteSurroundingTextInCodePoints(any(), any()) } returns true
            every { getTextBeforeCursor(any()) } returns "a"
            every { getSelectedText() } returns null
            every { setSelection(any(), any()) } returns true
            every { sendKeyEvent(any()) } returns true
            every { performEditorAction(any()) } returns true
        }
        timeProvider = FakeTimeProvider()
        val dispatcher = KeyActionDispatcher(TextEditingController(bridge))
        processor = KeyEventProcessor(dispatcher, timeProvider)
    }

    @Test
    fun `processor dispatches text, backspace, space, mode switch, and editor action`() {
        processor.process(KeyboardEvent.SessionStarted(EditorConfiguration(imeAction = ImeActionType.SEND)))
        processor.process(KeyboardEvent.KeyPress(KeyAction.CommitText("h")))
        processor.process(KeyboardEvent.KeyPress(KeyAction.InsertSpace))
        processor.process(KeyboardEvent.KeyPress(KeyAction.DeleteBackward))
        processor.process(KeyboardEvent.KeyPress(KeyAction.SwitchMode(KeyboardMode.SYMBOL)))
        assertEquals(KeyboardMode.SYMBOL, processor.state.value.mode)

        processor.process(KeyboardEvent.KeyPress(KeyAction.PerformEditorAction))

        verify { bridge.commitText("h", 1) }
        verify { bridge.commitText(" ", 1) }
        verify { bridge.deleteSurroundingText(1, 0) }
        verify { bridge.performEditorAction(ImeActionType.SEND) }
    }

    @Test
    fun `coroutine repeat handler fires continuously after initial delay and stops on cancel`() = runTest {
        val gestureHandler = KeyGestureHandler(backgroundScope)
        val backspaceKey = processor.state.value.layout.rows[2].keys.last()

        var repeatCount = 0
        gestureHandler.startRepeat(initialDelayMs = 400L, repeatIntervalMs = 55L) {
            repeatCount++
            processor.process(KeyboardEvent.KeyRepeat(backspaceKey))
            true
        }

        advanceTimeBy(399L)
        runCurrent()
        assertEquals(0, repeatCount)

        advanceTimeBy(1L)
        runCurrent()
        assertEquals(1, repeatCount)

        advanceTimeBy(110L)
        runCurrent()
        assertEquals(3, repeatCount)

        gestureHandler.cancelRepeat()
        assertFalse(gestureHandler.isRepeating)

        advanceTimeBy(500L)
        runCurrent()
        assertEquals(3, repeatCount)
    }

    @Test
    fun `coroutine long press handler triggers after delay and cancels cleanly on release`() = runTest {
        val gestureHandler = KeyGestureHandler(backgroundScope)
        var triggered = false

        gestureHandler.startLongPress(delayMs = 400L) {
            triggered = true
        }
        advanceTimeBy(200L)
        gestureHandler.cancelLongPress()
        advanceTimeBy(500L)
        runCurrent()

        assertFalse(triggered)

        gestureHandler.startLongPress(delayMs = 400L) {
            triggered = true
        }
        advanceTimeBy(400L)
        runCurrent()
        assertTrue(triggered)
    }

    @Test
    fun `cursor drag accumulator converts horizontal drag into discrete steps`() = runTest {
        val gestureHandler = KeyGestureHandler(backgroundScope)
        assertEquals(0, gestureHandler.accumulateCursorDrag(10f, stepPx = 24f))
        assertEquals(1, gestureHandler.accumulateCursorDrag(16f, stepPx = 24f))
        assertEquals(-1, gestureHandler.accumulateCursorDrag(-30f, stepPx = 24f))

        processor.process(KeyboardEvent.SelectionChanged(selectionStart = 5, selectionEnd = 5))
        processor.process(KeyboardEvent.SpacebarCursorMove(CursorDirection.LEFT, steps = 1))
        verify { bridge.setSelection(4, 4) }
    }

    @Test
    fun `hardware key handler avoids duplicate text in passthrough and syncs caps lock`() {
        val handler = HardwareKeyHandler()

        val letterPassthrough = handler.handle(
            HardwareKeyInput(
                keyCode = 29,
                isDown = true,
                unicodeChar = 'a'.code,
                interceptPrintableKeys = false,
            ),
        )
        assertEquals(HardwareKeyResult.PassThrough, letterPassthrough)

        val capsLock = handler.handle(
            HardwareKeyInput(
                keyCode = HardwareKeyHandler.KEYCODE_CAPS_LOCK,
                isDown = true,
            ),
        )
        assertTrue(capsLock is HardwareKeyResult.Consumed)
        val events = (capsLock as HardwareKeyResult.Consumed).events
        events.forEach { processor.process(it) }
        assertEquals(ShiftState.CAPS_LOCK, processor.state.value.shiftState)

        val intercepted = handler.handle(
            HardwareKeyInput(
                keyCode = 29,
                isDown = true,
                unicodeChar = 'a'.code,
                interceptPrintableKeys = true,
            ),
        )
        assertTrue(intercepted is HardwareKeyResult.Consumed)
    }
}
