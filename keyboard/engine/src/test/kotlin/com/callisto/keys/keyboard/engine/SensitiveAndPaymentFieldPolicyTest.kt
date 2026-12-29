package com.callisto.keys.keyboard.engine

import com.callisto.keys.keyboard.engine.config.AndroidInputTypeConstants
import com.callisto.keys.keyboard.engine.config.AutoCapMode
import com.callisto.keys.keyboard.engine.config.InputTypeClassifier
import com.callisto.keys.keyboard.engine.state.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveAndPaymentFieldPolicyTest {

    @Test
    fun payment_hint_locks_down_suggestions_learning_autocap_and_mic() {
        val config = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_NUMBER,
            imeOptions = AndroidInputTypeConstants.IME_ACTION_NEXT,
            hintText = "Card Number",
        )
        assertTrue(config.isPaymentField)
        assertTrue(config.isSensitive)
        assertTrue(config.noSuggestions)
        assertTrue(config.noPersonalizedLearning)
        assertTrue(config.noMicrophone)
        assertEquals(AutoCapMode.NONE, config.autoCapMode)
        assertEquals(ShiftState.OFF, config.initialShiftState)
    }

    @Test
    fun otp_hint_treated_as_sensitive_password_field() {
        val config = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT,
            imeOptions = AndroidInputTypeConstants.IME_ACTION_DONE,
            labelText = "Verification code",
        )
        assertTrue(config.isSensitive)
        assertTrue(config.noSuggestions)
        assertTrue(config.noPersonalizedLearning)
        assertTrue(config.noMicrophone)
    }

    @Test
    fun private_ime_options_nm_blocks_microphone_without_marking_sensitive() {
        val config = InputTypeClassifier.classify(
            inputType = AndroidInputTypeConstants.TYPE_CLASS_TEXT,
            imeOptions = AndroidInputTypeConstants.IME_ACTION_SEARCH,
            privateImeOptions = "nm",
        )
        assertTrue(config.noMicrophone)
        assertFalse(config.isSensitive)
    }
}
