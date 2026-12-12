package com.callisto.keys.core.ai

import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AIPrivacyManagerTest {

    private val privacy = AIPrivacyManager()

    @Test
    fun sensitiveFieldsAlwaysBlockLocalSuggestionsAndRemoteProcessing() {
        val passwordPolicy = AIPrivacyPolicy(
            isSensitiveField = true,
            isPasswordOrPin = true,
            aiSuggestionsEnabled = true,
            allowRemoteAiProcessing = true,
            disableRemoteForSensitiveContexts = false,
        )
        assertFalse(privacy.canGenerateLocalSuggestions(passwordPolicy))
        assertFalse(privacy.canAutoCorrect(passwordPolicy))
        assertFalse(privacy.canSendToRemote(passwordPolicy, isExplicitUserAction = true))
    }

    @Test
    fun noPersonalizedLearningBlocksRemoteEvenWhenOptedIn() {
        val noLearn = AIPrivacyPolicy(
            noPersonalizedLearning = true,
            aiSuggestionsEnabled = true,
            allowRemoteAiProcessing = true,
        )
        assertTrue(privacy.canGenerateLocalSuggestions(noLearn))
        assertFalse(privacy.canSendToRemote(noLearn, isExplicitUserAction = true))
    }

    @Test
    fun remoteDisabledMeansNoRemoteRequestsAndSanitizesSecrets() {
        val optOut = AIPrivacyPolicy(allowRemoteAiProcessing = false)
        assertFalse(privacy.canSendToRemote(optOut))

        val optedIn = AIPrivacyPolicy(allowRemoteAiProcessing = true)
        assertTrue(privacy.canSendToRemote(optedIn))

        val sanitized = privacy.sanitizeContextForRemote(
            "Call me at 0771234567 or mail user@example.com for card 4111222233334444",
            maxChars = 96,
        )
        assertFalse(sanitized.contains("0771234567"))
        assertFalse(sanitized.contains("user@example.com"))
        assertFalse(sanitized.contains("4111222233334444"))
        assertEquals(15, privacy.sanitizeContextForRemote("abcdefghijklmnopqrstuvwxyz", maxChars = 15).length)
    }
}
