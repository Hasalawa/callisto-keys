package com.callisto.keys.keyboard.engine

import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.CursorController
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.editing.DeleteController
import com.callisto.keys.keyboard.engine.editing.SelectionController
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.state.CursorState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TextEditingControllersTest {

    private lateinit var bridge: TextEditingBridge

    @Before
    fun setUp() {
        bridge = mockk(relaxed = true) {
            every { commitText(any(), any()) } returns true
            every { deleteSurroundingText(any(), any()) } returns true
            every { deleteSurroundingTextInCodePoints(any(), any()) } returns true
            every { setSelection(any(), any()) } returns true
            every { sendKeyEvent(any()) } returns true
            every { performEditorAction(any()) } returns true
        }
    }

    @Test
    fun `delete controller removes active selection before deleting surrounding text`() {
        every { bridge.getSelectedText() } returns "selected"
        val controller = DeleteController(bridge)

        assertTrue(controller.deleteBackward(EditorConfiguration.Default))
        verify(exactly = 1) { bridge.commitText("", 1) }
        verify(exactly = 0) { bridge.deleteSurroundingText(any(), any()) }
    }

    @Test
    fun `delete controller removes full ZWJ emoji cluster and limits sensitive field reads`() {
        every { bridge.getSelectedText() } returns null
        every { bridge.getTextBeforeCursor(32) } returns "hi 👩‍💻"
        val controller = DeleteController(bridge)

        assertTrue(controller.deleteBackward(EditorConfiguration.Default))
        verify { bridge.deleteSurroundingText(5, 0) }

        every { bridge.getTextBeforeCursor(2) } returns "ab"
        val passwordEditor = EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true)
        assertTrue(controller.deleteBackward(passwordEditor))
        verify { bridge.getTextBeforeCursor(2) }
    }

    @Test
    fun `delete controller falls back gracefully when surrounding text APIs fail`() {
        every { bridge.getSelectedText() } returns null
        every { bridge.getTextBeforeCursor(any()) } returns null
        every { bridge.deleteSurroundingTextInCodePoints(1, 0) } returns false
        every { bridge.deleteSurroundingText(1, 0) } returns false

        val controller = DeleteController(bridge)
        assertTrue(controller.deleteBackward(EditorConfiguration.Default))

        verify { bridge.deleteSurroundingTextInCodePoints(1, 0) }
        verify { bridge.deleteSurroundingText(1, 0) }
        verify { bridge.sendKeyEvent(BridgeKeyCode.DEL) }
    }

    @Test
    fun `cursor controller moves across grapheme clusters and falls back to DPAD when unsupported`() {
        every { bridge.getTextBeforeCursor(32) } returns "hi 😀"
        every { bridge.getTextAfterCursor(32) } returns "😀ok"
        val cursorController = CursorController(bridge)

        assertTrue(
            cursorController.moveCursor(
                direction = CursorDirection.LEFT,
                cursorState = CursorState(selectionStart = 5, selectionEnd = 5),
                editor = EditorConfiguration.Default,
            ),
        )
        verify { bridge.setSelection(3, 3) }

        every { bridge.setSelection(any(), any()) } returns false
        assertTrue(
            cursorController.moveCursor(
                direction = CursorDirection.RIGHT,
                cursorState = CursorState(selectionStart = 3, selectionEnd = 3),
                editor = EditorConfiguration.Default,
            ),
        )
        verify { bridge.sendKeyEvent(BridgeKeyCode.DPAD_RIGHT) }
    }

    @Test
    fun `selection controller extends selection safely and rejects sensitive fields`() {
        every { bridge.getTextAfterCursor(32) } returns "abc"
        val selectionController = SelectionController(bridge)

        assertTrue(
            selectionController.extendSelection(
                direction = CursorDirection.RIGHT,
                cursorState = CursorState(selectionStart = 1, selectionEnd = 1),
                editor = EditorConfiguration.Default,
            ),
        )
        verify { bridge.setSelection(1, 2) }

        assertFalse(
            selectionController.extendSelection(
                direction = CursorDirection.RIGHT,
                cursorState = CursorState(selectionStart = 1, selectionEnd = 1),
                editor = EditorConfiguration(fieldType = EditorFieldType.PASSWORD, isSensitive = true),
            ),
        )
    }

    @Test
    fun `text editing controller falls back to newline when editor action returns false`() {
        val editing = TextEditingController(bridge)
        every { bridge.performEditorAction(ImeActionType.SEARCH) } returns false

        editing.performEditorAction(EditorConfiguration(imeAction = ImeActionType.SEARCH))
        verify { bridge.commitText("\n", 1) }

        editing.performEditorAction(EditorConfiguration(imeAction = ImeActionType.NEWLINE))
        verify(exactly = 2) { bridge.commitText("\n", 1) }
    }
}
