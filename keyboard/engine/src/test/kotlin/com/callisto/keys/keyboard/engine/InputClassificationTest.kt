package com.callisto.keys.keyboard.engine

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

        val context = InputTypeClassifier.classify(inputType, imeOptions)

        assertEquals(EditorFieldType.TEXT, context.fieldType)
        assertEquals(ImeActionType.SEARCH, context.imeAction)
        assertEquals(ShiftState.SHIFTED, context.initialShiftState)
        assertFalse(context.isSensitive)
        assertFalse(context.isMultiLine)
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
            val context = InputTypeClassifier.classify(
                inputType = inputType or AndroidInputTypeConstants.TYPE_TEXT_FLAG_CAP_SENTENCES,
                imeOptions = AndroidInputTypeConstants.IME_ACTION_DONE,
            )
            assertTrue("Expected sensitive for $inputType", context.isSensitive)
            assertEquals(ShiftState.UNSHIFTED, context.initialShiftState)
        }
    }

    @Test
    fun `classifies email uri number phone and multiline correctly`() {
        val email = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            AndroidInputTypeConstants.IME_ACTION_NEXT,
        )
        assertEquals(EditorFieldType.EMAIL, email.fieldType)
        assertEquals(ImeActionType.NEXT, email.imeAction)
        assertEquals(ShiftState.UNSHIFTED, email.initialShiftState)

        val uri = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_CLASS_TEXT or AndroidInputTypeConstants.TYPE_TEXT_VARIATION_URI,
            AndroidInputTypeConstants.IME_ACTION_GO,
        )
        assertEquals(EditorFieldType.URI, uri.fieldType)
        assertEquals(ImeActionType.GO, uri.imeAction)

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

        val context = InputTypeClassifier.classify(inputType, imeOptions)

        assertTrue(context.isMultiLine)
        assertEquals(EditorFieldType.MULTILINE_TEXT, context.fieldType)
        assertEquals(ImeActionType.NEWLINE, context.imeAction)
    }

    @Test
    fun `null input type maps to raw key input`() {
        val context = InputTypeClassifier.classify(
            AndroidInputTypeConstants.TYPE_NULL,
            AndroidInputTypeConstants.IME_ACTION_UNSPECIFIED,
        )
        assertEquals(EditorFieldType.RAW_KEY_INPUT, context.fieldType)
        assertEquals(ImeActionType.NEWLINE, context.imeAction)
    }
}
