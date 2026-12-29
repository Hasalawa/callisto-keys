package com.callisto.keys.core.personalization

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.personalization.domain.engine.SuggestionRankingPersonalizer
import com.callisto.keys.core.personalization.domain.repository.InMemoryTypingBehaviorRepository
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestionRankingPersonalizerTest {

    @Test
    fun boostsAcceptedCandidatesPenalizesRejectedAndAnchorsExactInput() = runBlocking {
        val now = 1_700_000_000_000L
        val time = object : TimeProvider {
            override fun currentTimeMillis(): Long = now
            override fun elapsedRealtimeMillis(): Long = now
        }
        val repo = InMemoryTypingBehaviorRepository()
        val personalizer = SuggestionRankingPersonalizer(repo, SinhalaNormalizationService(), time)

        // Frequently accepted "thanks" and repeatedly rejected "thank"
        repo.recordFeedbackIncrement("thanks", "en", acceptedDelta = 6, timestampMs = now)
        repo.recordFeedbackIncrement("thank", "en", rejectedDelta = 5, correctionDelta = 3, timestampMs = now)

        val candidates = listOf(
            AISuggestion("thnk", "thnk", "en", SuggestionType.EXACT_INPUT, 0.99f, SuggestionSource.USER_INPUT),
            AISuggestion("thank", "thnk", "en", SuggestionType.WORD_COMPLETION, 0.80f, SuggestionSource.LOCAL_ENGLISH_DICTIONARY),
            AISuggestion("thanks", "thnk", "en", SuggestionType.WORD_COMPLETION, 0.78f, SuggestionSource.LOCAL_ENGLISH_DICTIONARY),
        )

        val personalized = personalizer.personalize(candidates, KeyboardPreferences(), LanguageMode.ENGLISH, false)
        assertEquals("thnk", personalized[0].text) // Exact input stays anchored!
        assertEquals("thanks", personalized[1].text)
        assertEquals("thank", personalized[2].text)

        // Disabling personalized suggestions restores original dictionary order immediately
        val unpersonalized = personalizer.personalize(
            candidates,
            KeyboardPreferences(personalizedSuggestionsEnabled = false),
            LanguageMode.ENGLISH,
            false,
        )
        assertEquals(candidates.map { it.text }, unpersonalized.map { it.text })

        // Sensitive fields bypass personalization
        val sensitive = personalizer.personalize(candidates, KeyboardPreferences(), LanguageMode.ENGLISH, true)
        assertEquals(candidates.map { it.text }, sensitive.map { it.text })
    }

    @Test
    fun handlesSinhalaUnicodeNormalizationInRanking() = runBlocking {
        val now = 1_700_000_000_000L
        val time = object : TimeProvider {
            override fun currentTimeMillis(): Long = now
            override fun elapsedRealtimeMillis(): Long = now
        }
        val norm = SinhalaNormalizationService()
        val repo = InMemoryTypingBehaviorRepository()
        val personalizer = SuggestionRankingPersonalizer(repo, norm, time)

        val preferred = norm.normalize("\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF") // කොහොමද
        val other = norm.normalize("\u0D9A\u0DDC\u0DC4\u0DD9\u0DAF") // කොහෙද
        repo.recordFeedbackIncrement(preferred, "si", acceptedDelta = 8, timestampMs = now)

        val candidates = listOf(
            AISuggestion(other, "koho", "si", SuggestionType.TRANSLITERATION, 0.82f, SuggestionSource.LOCAL_SINHALA_DICTIONARY),
            AISuggestion(preferred, "koho", "si", SuggestionType.TRANSLITERATION, 0.79f, SuggestionSource.LOCAL_SINHALA_DICTIONARY),
        )

        val ranked = personalizer.personalize(candidates, KeyboardPreferences(), LanguageMode.SINHALA_PHONETIC, false)
        assertEquals(preferred, ranked.first().text)
    }
}
