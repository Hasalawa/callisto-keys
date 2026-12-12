package com.callisto.keys.keyboard.engine

import com.callisto.keys.keyboard.engine.config.AndroidInputTypeConstants
import com.callisto.keys.keyboard.engine.config.AutoCapMode
import com.callisto.keys.keyboard.engine.config.EditorFieldType
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputClassificationTest {

    @Test
    fun `classifies plain text with cap sentences and search action`() {
        val inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT or
            AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_SENTENCES
        val imeOptions = AndroidInputTypeConstants.IME_ACTION_SEARCH

        val config = InputTypeClassifier.classify(inputType, imeOptions)

        assertEquals(EditorFieldType.TEXT, config.fieldType)
        assertEquals(ImeActionType.SEARCH, config.imeAction)
        assertEquals(AutoCapMode.SENTENCES, config.autoCapMode)
        assertEquals(ShiftState.ONESHOT, config.initialShiftState)
        assertFalse(config.isSensitive)
        assertFalse(config.isMultiLine)
    }

    @Test
    fun `classifies password variations as sensitive with no auto-cap`() {
        val passwordTypes = listOf(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_PASSWORD,
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            AndroidInputTypeConstants.TYPE_CLASS_NUMBER or AndroidInputTypeConstants.TYPE_NUMBER_VARIATION_PASSWORD,
        )

        passwordTypes.forEach { inputType ->
            val config = InputTypeClassifier.classify(
                inputType = inputType or AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_SENTENCES,
                imeOptions = AndroidInputTypeConstants.IME_ACTION_DONE,
            )
            assertTrue("Expected sensitive for $inputType", config.isSensitive)
            assertEquals(AutoCapMode.NONE, config.autoCapMode)
            assertEquals(ShiftState.OFF, config.initialShiftState)
        }
    }

    @Test
    fun `classifies email uri number phone and cap flags correctly`() {
        val email = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            AndroidInputTypeConstants.IME_ACTION_NEXT,
        )
        assertEquals(EditorFieldType.EMAIL, email.fieldType)
        assertEquals(ImeActionType.NEXT, email.imeAction)
        assertEquals(ShiftState.OFF, email.initialShiftState)

        val uri = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_URI,
            AndroidInputTypeConstants.IME_ACTION_GO,
        )
        assertEquals(EditorFieldType.URI, uri.fieldType)
        assertEquals(ImeActionType.GO, uri.imeAction)

        val capChars = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_CHARACTERS,
            AndroidInputTypeConstants.IME_ACTION_DONE,
        )
        assertEquals(AutoCapMode.CHARACTERS, capChars.autoCapMode)
        assertEquals(ShiftState.CAPS_LOCK, capChars.initialShiftState)

        val number = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_NUMBER,
            AndroidInputTypeConstants.IME_ACTION_DONE,
        )
        assertEquals(EditorFieldType.NUMBER, number.fieldType)

        val phone = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_PHONE,
            AndroidInputTypeConstants.IME_ACTION_SEND,
        )
        assertEquals(EditorFieldType.PHONE, phone.fieldType)
        assertEquals(ImeActionType.SEND, phone.imeAction)
    }

    @Test
    fun `multiline with IME_FLAG_NO_ENTER_ACTION maps to NEWLINE instead of submit`() {
        val inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT or
            AndroidInputTypeConstants.TYPE_TEXT_FLAG_MULTI_LINE
        val imeOptions = AndroidInputTypeConstants.IME_ACTION_SEND or
            AndroidInputTypeConstants.IME_FLAG_NO_ENTER_ACTION

        val config = InputTypeClassifier.classify(inputType, imeOptions)

        assertTrue(config.isMultiLine)
        assertEquals(EditorFieldType.MULTILINE_TEXT, config.fieldType)
        assertEquals(ImeActionType.NEWLINE, config.imeAction)
    }

    @Test
    fun `null input type maps to raw key input`() {
        val config = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_NULL,
            AndroidInputTypeConstants.IME_ACTION_UNSPECIFIED,
        )
        assertEquals(EditorFieldType.RAW_KEY_INPUT, config.fieldType)
        assertEquals(ImeActionType.NEWLINE, config.imeAction)
    }
}
