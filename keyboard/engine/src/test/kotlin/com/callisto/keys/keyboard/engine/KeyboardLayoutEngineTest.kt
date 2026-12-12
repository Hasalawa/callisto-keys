package com.callisto.keys.keyboard.engine

import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.layout.KeySize
import com.callisto.keys.keyboard.engine.layout.KeyboardLayout
import com.callisto.keys.keyboard.engine.layout.KeyboardLayoutEngine
import com.callisto.keys.keyboard.engine.layout.KeyboardRow
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutEngineTest {

    @Test
    fun `alphabet layout provides QWERTY rows, shift, backspace, spacebar drag, and period popups`() {
        val layout = KeyboardLayoutEngine.buildLayout(
            mode = KeyboardMode.ALPHABET,
            shiftState = ShiftState.OFF,
            editorConfiguration = EditorConfiguration.Default,
        )

        assertTrue(layout.validate().isSuccess)
        assertEquals(4, layout.rows.size)
        assertEquals(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"), layout.rows[0].keys.map { it.primaryLabel })
        assertEquals("1", layout.rows[0].keys[0].secondaryLabel)
        assertEquals(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"), layout.rows[1].keys.map { it.primaryLabel })
        assertTrue(layout.rows[1].horizontalInsetRatio > 0f)

        val spaceKey = layout.rows[3].keys[2]
        assertTrue(spaceKey.supportsCursorDrag)
        val periodKey = layout.rows[3].keys[3]
        assertTrue(periodKey.longPressOptions.map { it.text }.containsAll(listOf(".", "?", "!")))
    }

    @Test
    fun `number and symbol layouts switch cleanly and include arithmetic and currency keys`() {
        val numberLayout = KeyboardLayoutEngine.buildLayout(
            mode = KeyboardMode.NUMBER,
            shiftState = ShiftState.OFF,
        )
        assertTrue(numberLayout.validate().isSuccess)
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), numberLayout.rows[0].keys.map { it.primaryLabel })
        assertEquals(KeyAction.SwitchMode(KeyboardMode.SYMBOL), numberLayout.rows[2].keys.first().primaryAction)

        val symbolLayout = KeyboardLayoutEngine.buildLayout(
            mode = KeyboardMode.SYMBOL,
            shiftState = ShiftState.OFF,
        )
        assertTrue(symbolLayout.validate().isSuccess)
        assertTrue(symbolLayout.rows[0].keys.map { it.primaryLabel }.containsAll(listOf("{", "}", "[", "]")))
        assertTrue(symbolLayout.rows[1].keys.map { it.primaryLabel }.containsAll(listOf("€", "£", "¥")))
        assertEquals(KeyAction.SwitchMode(KeyboardMode.NUMBER), symbolLayout.rows[2].keys.first().primaryAction)
    }

    @Test
    fun `numeric and phone pads build 4x4 grids without inappropriate punctuation`() {
        val numPad = KeyboardLayoutEngine.buildLayout(
            mode = KeyboardMode.NUMBER_PAD,
            shiftState = ShiftState.OFF,
            editorConfiguration = EditorConfiguration(fieldType = EditorFieldType.NUMBER),
        )
        assertTrue(numPad.validate().isSuccess)
        assertEquals(4, numPad.rows.size)
        numPad.rows.forEach { assertEquals(4, it.keys.size) }

        val phonePad = KeyboardLayoutEngine.buildLayout(
            mode = KeyboardMode.PHONE_PAD,
            shiftState = ShiftState.OFF,
            editorConfiguration = EditorConfiguration(fieldType = EditorFieldType.PHONE),
        )
        assertTrue(phonePad.validate().isSuccess)
        val zeroKey = phonePad.rows[3].keys[1]
        assertEquals("0", zeroKey.primaryLabel)
        assertEquals(KeyAction.CommitText("+"), zeroKey.longPressAction)
    }

    @Test
    fun `computeKeyWidthsPx distributes proportional widths without exceeding container bounds`() {
        val layout = KeyboardLayoutEngine.buildLayout(KeyboardMode.ALPHABET, ShiftState.OFF)
        val phoneWidth = 1080
        val tabletWidth = 2200

        layout.rows.forEach { row ->
            val phoneWidths = row.computeKeyWidthsPx(phoneWidth, sidePaddingPx = 16, horizontalGapPx = 12)
            assertEquals(row.keys.size, phoneWidths.size)
            assertTrue(phoneWidths.all { it > 0 })
            assertTrue(phoneWidths.sum() < phoneWidth)

            val tabletWidths = row.computeKeyWidthsPx(tabletWidth, sidePaddingPx = 16, horizontalGapPx = 12)
            assertTrue(tabletWidths.first() > phoneWidths.first())
        }

        // Bottom row spacebar must be significantly wider than period key
        val bottomWidths = layout.rows[3].computeKeyWidthsPx(phoneWidth, sidePaddingPx = 16, horizontalGapPx = 12)
        assertTrue(bottomWidths[2] > bottomWidths[3] * 3)
    }

    @Test
    fun `validation rejects invalid key sizes, empty layouts, and bad configuration timings`() {
        val invalidWeightResult = runCatching { KeySize.Custom(0f) }
        assertTrue(invalidWeightResult.isFailure)

        val emptyLayout = KeyboardLayout(mode = KeyboardMode.ALPHABET, rows = emptyList())
        assertFalse(emptyLayout.validate().isSuccess)

        val badInsetLayout = KeyboardLayout(
            mode = KeyboardMode.ALPHABET,
            rows = listOf(KeyboardRow(keys = emptyList(), horizontalInsetRatio = 0.8f)),
        )
        assertFalse(badInsetLayout.validate().isSuccess)

        assertTrue(KeyboardConfiguration(heightPreset = KeyboardHeightPreset.TALL).validate().isSuccess)
        assertTrue(KeyboardConfiguration(customHeightDp = 260, keyboardWidthPercent = 90).validate().isSuccess)
        assertFalse(KeyboardConfiguration(customHeightDp = 120).validate().isSuccess)
        assertFalse(KeyboardConfiguration(keyboardWidthPercent = 70).validate().isSuccess)
        assertFalse(KeyboardConfiguration(doubleTapShiftWindowMs = 10L).validate().isSuccess)
        assertFalse(KeyboardConfiguration(cursorSwipeStepDp = 2f).validate().isSuccess)
    }
}
