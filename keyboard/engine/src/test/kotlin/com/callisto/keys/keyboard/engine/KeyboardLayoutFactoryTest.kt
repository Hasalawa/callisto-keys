package com.callisto.keys.keyboard.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutFactoryTest {

    @Test
    fun `alphabet layout has 4 rows with QWERTY letters and controls`() {
        val layout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.ALPHABET,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext.Default,
        )

        assertEquals(4, layout.rows.size)
        val row1Labels = layout.rows[0].keys.map { it.primaryLabel }
        assertEquals(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), row1Labels)
        assertEquals("1", layout.rows[0].keys[0].secondaryLabel)
        assertEquals(KeyAction.CommitText("1"), layout.rows[0].keys[0].longPressAction)

        val row2Labels = layout.rows[1].keys.map { it.primaryLabel }
        assertEquals(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"), row2Labels)
        assertTrue(layout.rows[1].horizontalInsetRatio > 0f)

        assertEquals(KeyAction.Shift, layout.rows[2].keys.first().primaryAction)
        assertEquals(KeyAction.Backspace, layout.rows[2].keys.last().primaryAction)
        assertTrue(layout.rows[2].keys.last().isRepeatable)

        assertEquals(KeyAction.SwitchMode(KeyboardMode.NUMBER), layout.rows[3].keys[0].primaryAction)
        assertEquals(KeyAction.Space, layout.rows[3].keys[2].primaryAction)
        assertEquals(KeyAction.Enter, layout.rows[3].keys[4].primaryAction)
    }

    @Test
    fun `shifted alphabet uppercases all 26 letters`() {
        val layout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.ALPHABET,
            shiftState = ShiftState.SHIFTED,
            editorContext = EditorContext.Default,
        )
        val row1Labels = layout.rows[0].keys.map { it.primaryLabel }
        assertEquals(listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"), row1Labels)
    }

    @Test
    fun `email and uri contexts customize bottom row helper key`() {
        val emailLayout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.ALPHABET,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext(fieldType = EditorFieldType.EMAIL),
        )
        assertEquals("@", emailLayout.rows[3].keys[1].primaryLabel)

        val uriLayout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.ALPHABET,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext(fieldType = EditorFieldType.URI),
        )
        assertEquals("/", uriLayout.rows[3].keys[1].primaryLabel)
    }

    @Test
    fun `number and symbol layouts switch cleanly and include expected keys`() {
        val numberLayout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.NUMBER,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext.Default,
        )
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), numberLayout.rows[0].keys.map { it.primaryLabel })
        assertEquals(KeyAction.SwitchMode(KeyboardMode.SYMBOL), numberLayout.rows[2].keys.first().primaryAction)
        assertEquals(KeyAction.SwitchMode(KeyboardMode.ALPHABET), numberLayout.rows[3].keys.first().primaryAction)

        val symbolLayout = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.SYMBOL,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext.Default,
        )
        assertEquals(4, symbolLayout.rows.size)
        assertEquals(KeyAction.SwitchMode(KeyboardMode.NUMBER), symbolLayout.rows[2].keys.first().primaryAction)
        assertEquals(KeyAction.SwitchMode(KeyboardMode.ALPHABET), symbolLayout.rows[3].keys.first().primaryAction)
    }

    @Test
    fun `number pad and phone pad generate 4x4 numeric grids`() {
        val numPad = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.NUMBER_PAD,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext(fieldType = EditorFieldType.NUMBER),
        )
        assertEquals(4, numPad.rows.size)
        numPad.rows.forEach { assertEquals(4, it.keys.size) }

        val phonePad = KeyboardLayoutFactory.buildLayout(
            mode = KeyboardMode.PHONE_PAD,
            shiftState = ShiftState.UNSHIFTED,
            editorContext = EditorContext(fieldType = EditorFieldType.PHONE),
        )
        assertEquals(4, phonePad.rows.size)
        val zeroKey = phonePad.rows[3].keys[1]
        assertEquals("0", zeroKey.primaryLabel)
        assertNotNull(zeroKey.longPressAction)
        assertEquals(KeyAction.CommitText("+"), zeroKey.longPressAction)
    }
}
