package com.callisto.keys.core.language

import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.model.SinhalaDictionaryEntry
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.LanguageMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SinhalaDictionaryAndSuggestionsTest {

    @Test
    fun `prefix trie lookup returns verified words ranked by frequency`() {
        val repo = InMemorySinhalaDictionaryRepository()
        val matches = repo.lookupPhoneticPrefix("koh", limit = 5)
        assertTrue(matches.any { it.sinhalaWord == "කොහොමද" })
        assertTrue(matches.any { it.sinhalaWord == "කොහෙද" })
        assertEquals("කොහොමද", matches.first().sinhalaWord)
    }

    @Test
    fun `direct Sinhala prefix lookup suggests matching Sinhala dictionary words`() {
        val repo = InMemorySinhalaDictionaryRepository()
        val normalization = SinhalaNormalizationService()
        val engine = RuleBasedSinhalaTransliterationEngine(repo, normalization)
        val provider = OfflineWordCandidateProvider(engine, repo, normalization)

        val candidates = provider.getCandidates(
            composingText = "කොහො",
            languageMode = LanguageMode.SINHALA_DIRECT,
            suggestionsEnabled = true,
            limit = 5,
        )
        assertTrue(candidates.any { it.text == "කොහොමද" })
    }

    @Test
    fun `suggestions disabled suppresses extra candidate generation cleanly`() {
        val repo = InMemorySinhalaDictionaryRepository()
        val normalization = SinhalaNormalizationService()
        val engine = RuleBasedSinhalaTransliterationEngine(repo, normalization)
        val provider = OfflineWordCandidateProvider(engine, repo, normalization)

        assertTrue(
            provider.getCandidates(
                composingText = "කොහො",
                languageMode = LanguageMode.SINHALA_DIRECT,
                suggestionsEnabled = false,
            ).isEmpty(),
        )
        assertTrue(
            provider.getCandidates(
                composingText = "hello",
                languageMode = LanguageMode.ENGLISH,
                suggestionsEnabled = true,
            ).isEmpty(),
        )
    }

    @Test
    fun `custom inserted dictionary entry becomes immediately searchable`() = runTest {
        val repo = InMemorySinhalaDictionaryRepository()
        repo.insertOrUpdateEntries(
            listOf(
                SinhalaDictionaryEntry(
                    latinInput = "kalisto",
                    sinhalaWord = "කැලිස්ටෝ",
                    frequency = 999,
                ),
            ),
        )

        val exact = repo.lookupExactPhonetic("kalisto")
        assertEquals(1, exact.size)
        assertEquals("කැලිස්ටෝ", exact.first().sinhalaWord)
    }
}
