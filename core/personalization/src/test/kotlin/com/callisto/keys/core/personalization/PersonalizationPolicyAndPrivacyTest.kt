package com.callisto.keys.core.personalization

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEventProcessor
import com.callisto.keys.core.personalization.domain.engine.PersonalizationPolicy
import com.callisto.keys.core.personalization.domain.model.PersonalizationEvent
import com.callisto.keys.core.personalization.domain.model.PersonalizationSettings
import com.callisto.keys.core.personalization.domain.repository.InMemoryTypingBehaviorRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FakeTimeProvider(var now: Long = 1_700_000_000_000L) : TimeProvider {
    override fun currentTimeMillis(): Long = now
    override fun elapsedRealtimeMillis(): Long = now
}

class PersonalizationPolicyAndPrivacyTest {

    private val policy = PersonalizationPolicy(SinhalaNormalizationService())

    @Test
    fun blocksSensitivePasswordsOtpsUrlsAndMultiWordMessages() {
        assertNull(policy.sanitizeCandidateToken("hello world", "en"))
        assertNull(policy.sanitizeCandidateToken("948201", "en"))
        assertNull(policy.sanitizeCandidateToken("411111111111", "en"))
        assertNull(policy.sanitizeCandidateToken("user@example.com", "en"))
        assertNull(policy.sanitizeCandidateToken("https://example.com", "en"))
        assertNull(policy.sanitizeCandidateToken("BearerToken1234", "en"))
        assertNull(policy.sanitizeCandidateToken("   ", "en"))
        assertEquals("hello", policy.sanitizeCandidateToken("Hello", "en"))
        assertEquals("\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF", policy.sanitizeCandidateToken("\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF", "si"))
    }

    @Test
    fun skipsRecordingWhenDisabledSensitiveOrNoPersonalizedLearningAndDeduplicates() = runBlocking {
        val repo = InMemoryTypingBehaviorRepository()
        val time = FakeTimeProvider()
        val processor = PersonalizationEventProcessor(repo, policy, time)

        // Disabled personalization stops collection
        assertFalse(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("hello", "en"),
                PersonalizationSettings(enabled = false),
                isSensitiveField = false,
            ),
        )
        // Sensitive / password field excluded
        assertFalse(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("secret", "en"),
                PersonalizationSettings(enabled = true),
                isSensitiveField = true,
            ),
        )
        // IME noPersonalizedLearning excluded
        assertFalse(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("private", "en"),
                PersonalizationSettings(enabled = true),
                isSensitiveField = false,
                noPersonalizedLearning = true,
            ),
        )
        assertTrue(repo.getFeedbackSnapshot().isEmpty())

        // Duplicate within 250 ms is deduplicated
        assertTrue(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("hello", "en"),
                PersonalizationSettings(enabled = true),
                isSensitiveField = false,
            ),
        )
        time.now += 100L
        assertFalse(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("hello", "en"),
                PersonalizationSettings(enabled = true),
                isSensitiveField = false,
            ),
        )
        time.now += 400L
        assertTrue(
            processor.process(
                PersonalizationEvent.SuggestionAccepted("hello", "en"),
                PersonalizationSettings(enabled = true),
                isSensitiveField = false,
            ),
        )
        assertEquals(2, repo.getFeedbackSnapshot()["en:hello"]?.acceptedCount)
    }
}
