package com.callisto.keys.keyboard.engine

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.PopupOption
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.KeyboardState
import com.callisto.keys.keyboard.engine.state.KeyboardStateReducer
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardStateReducerTest {

    @Test
    fun `single shift press sets oneshot and auto-resets after normal character`() {
        val initial = KeyboardState()
        val shifted = KeyboardStateReducer.reduce(initial, KeyboardEvent.KeyPress(KeyAction.Shift), 1_000L).state
        assertEquals(ShiftState.ONESHOT, shifted.shiftState)

        val committed = KeyboardStateReducer.reduce(shifted, KeyboardEvent.KeyPress(KeyAction.CommitText("k")), 1_050L)
        assertEquals(listOf(KeyAction.CommitText("K")), committed.actions)
        assertEquals(ShiftState.OFF, committed.state.shiftState)
    }

    @Test
    fun `double tap shift within window activates caps lock and keeps uppercase across letters`() {
        val s1 = KeyboardStateReducer.reduce(KeyboardState(), KeyboardEvent.KeyPress(KeyAction.Shift), 1_000L).state
        val s2 = KeyboardStateReducer.reduce(s1, KeyboardEvent.KeyPress(KeyAction.Shift), 1_200L).state

        assertEquals(ShiftState.CAPS_LOCK, s2.shiftState)
        assertTrue(s2.isCapsLock)

        val c1 = KeyboardStateReducer.reduce(s2, KeyboardEvent.KeyPress(KeyAction.CommitText("a")), 1_250L)
        assertEquals(listOf(KeyAction.CommitText("A")), c1.actions)
        assertEquals(ShiftState.CAPS_LOCK, c1.state.shiftState)

        val c2 = KeyboardStateReducer.reduce(c1.state, KeyboardEvent.KeyPress(KeyAction.CommitText("b")), 1_300L)
        assertEquals(listOf(KeyAction.CommitText("B")), c2.actions)
        assertEquals(ShiftState.CAPS_LOCK, c2.state.shiftState)

        val disabled = KeyboardStateReducer.reduce(c2.state, KeyboardEvent.KeyPress(KeyAction.Shift), 1_500L).state
        assertEquals(ShiftState.OFF, disabled.shiftState)
    }

    @Test
    fun `second shift tap outside double-tap window turns shift off`() {
        val s1 = KeyboardStateReducer.reduce(KeyboardState(), KeyboardEvent.KeyPress(KeyAction.Shift), 1_000L).state
        val s2 = KeyboardStateReducer.reduce(s1, KeyboardEvent.KeyPress(KeyAction.Shift), 1_600L).state
        assertEquals(ShiftState.OFF, s2.shiftState)
    }

    @Test
    fun `shift and caps lock survive layout switches and punctuation leaves caps lock active`() {
        val caps = KeyboardStateReducer.reduce(KeyboardState(), KeyboardEvent.KeyPress(KeyAction.CapsLockToggle), 1_000L).state
        assertEquals(ShiftState.CAPS_LOCK, caps.shiftState)

        val numberMode = KeyboardStateReducer.reduce(caps, KeyboardEvent.KeyPress(KeyAction.SwitchMode(KeyboardMode.NUMBER)), 1_050L).state
        assertEquals(KeyboardMode.NUMBER, numberMode.mode)
        assertTrue(numberMode.isNumericMode)
        assertEquals(ShiftState.CAPS_LOCK, numberMode.shiftState)

        val punct = KeyboardStateReducer.reduce(numberMode, KeyboardEvent.KeyPress(KeyAction.CommitPunctuation("!")), 1_100L)
        assertEquals(listOf(KeyAction.CommitPunctuation("!")), punct.actions)
        assertEquals(ShiftState.CAPS_LOCK, punct.state.shiftState)

        val backToAlpha = KeyboardStateReducer.reduce(punct.state, KeyboardEvent.KeyPress(KeyAction.SwitchMode(KeyboardMode.ALPHABET)), 1_150L).state
        assertEquals(KeyboardMode.ALPHABET, backToAlpha.mode)
        assertEquals(ShiftState.CAPS_LOCK, backToAlpha.shiftState)
    }

    @Test
    fun `session start resets unrelated input session and respects restarting flag`() {
        val numberState = KeyboardStateReducer.reduce(
            KeyboardState(),
            KeyboardEvent.KeyPress(KeyAction.SwitchMode(KeyboardMode.NUMBER)),
            1_000L,
        ).state
        val popupState = numberState.copy(
            interactionState = numberState.interactionState.copy(
                activePopupKeyId = "key_period",
                popupOptions = listOf(PopupOption(".")),
            ),
        )

        val newSession = KeyboardStateReducer.reduce(
            popupState,
            KeyboardEvent.SessionStarted(
                EditorConfiguration(fieldType = EditorFieldType.TEXT, imeAction = ImeActionType.SEARCH),
                restarting = false,
            ),
            2_000L,
        ).state

        assertEquals(KeyboardMode.ALPHABET, newSession.mode)
        assertFalse(newSession.interactionState.hasActivePopup)
        assertEquals(ImeActionType.SEARCH, newSession.editorConfiguration.imeAction)

        val restarted = KeyboardStateReducer.reduce(
            numberState,
            KeyboardEvent.SessionStarted(
                EditorConfiguration(fieldType = EditorFieldType.TEXT),
                restarting = true,
            ),
            2_100L,
        ).state
        assertEquals(KeyboardMode.NUMBER, restarted.mode)
    }

    @Test
    fun `transient popup and visibility events reuse layout instance without rebuilding`() {
        val base = KeyboardState()
        val periodKey = base.layout.rows[3].keys[3]

        val popupOpen = KeyboardStateReducer.reduce(
            base,
            KeyboardEvent.KeyLongPress(periodKey, anchorCenterXNorm = 0.8f, anchorTopNorm = 0.75f),
            1_000L,
        ).state

        assertTrue(popupOpen.interactionState.hasActivePopup)
        assertSame(base.layout, popupOpen.layout)

        val hovered = KeyboardStateReducer.reduce(popupOpen, KeyboardEvent.PopupOptionHover(1), 1_010L).state
        assertEquals(1, hovered.interactionState.highlightedPopupIndex)
        assertSame(base.layout, hovered.layout)

        val committed = KeyboardStateReducer.reduce(hovered, KeyboardEvent.PopupOptionCommit(1), 1_020L)
        assertFalse(committed.state.interactionState.hasActivePopup)
        assertEquals(listOf(KeyAction.CommitText("?")), committed.actions)
    }

    @Test
    fun `spacebar cursor events toggle cursor control and emit move actions`() {
        val started = KeyboardStateReducer.reduce(KeyboardState(), KeyboardEvent.SpacebarCursorStart, 1_000L).state
        assertTrue(started.cursorState.isCursorControlActive)

        val moved = KeyboardStateReducer.reduce(
            started,
            KeyboardEvent.SpacebarCursorMove(CursorDirection.LEFT, steps = 3),
            1_020L,
        )
        assertEquals(List(3) { KeyAction.MoveCursor(CursorDirection.LEFT) }, moved.actions)

        val ended = KeyboardStateReducer.reduce(moved.state, KeyboardEvent.SpacebarCursorEnd, 1_050L).state
        assertFalse(ended.cursorState.isCursorControlActive)
    }
}
