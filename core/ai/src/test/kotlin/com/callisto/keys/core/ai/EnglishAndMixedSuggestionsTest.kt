package com.callisto.keys.core.ai

import com.callisto.keys.core.ai.engine.SuggestionEngine
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EnglishAndMixedSuggestionsTest {

    private lateinit var personalDict: InMemoryPersonalDictionaryRepository
    private lateinit var engine: SuggestionEngine
    private val defaultPrefs = KeyboardPreferences(
        autocorrectionLevel = AutocorrectionLevel.CONSERVATIVE,
        suggestionCount = 3,
    )
    private val safePolicy = AIPrivacyPolicy()

    @Before
    fun setup() {
        val sinhalaDict = InMemorySinhalaDictionaryRepository()
        val normalization = SinhalaNormalizationService()
        val translit = RuleBasedSinhalaTransliterationEngine(sinhalaDict, normalization)
        val wordProvider = OfflineWordCandidateProvider(translit, sinhalaDict, normalization)
        personalDict = InMemoryPersonalDictionaryRepository()
        engine = SuggestionEngine.createOfflineDefault(
            sinhalaDictionary = sinhalaDict,
            personalDictionary = personalDict,
            wordCandidateProvider = wordProvider,
            normalizationService = normalization,
        )
    }

    @Test
    fun englishPrefixAndDeduplicationReturnRankedSuggestions() {
        val context = engine.buildContext(
            textBeforeCursor = "mee",
            currentWord = "mee",
            languageMode = LanguageMode.ENGLISH,
        )
        val suggestions = engine.getLocalSuggestions(context, defaultPrefs, safePolicy)

        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.size <= 3)
        assertTrue(suggestions.any { it.text.startsWith("mee") })
        assertEquals(suggestions.size, suggestions.map { it.text.lowercase() }.distinct().size)
    }

    @Test
    fun englishNextWordPredictsHowAreYouWeThey() {
        val context = engine.buildContext(
            textBeforeCursor = "how are ",
            currentWord = "",
            languageMode = LanguageMode.ENGLISH,
        )
        val predictions = engine.getLocalSuggestions(context, defaultPrefs, safePolicy)

        assertEquals(listOf("you", "we", "they"), predictions.map { it.text })
        assertTrue(predictions.all { it.suggestionType == SuggestionType.NEXT_WORD })
    }

    @Test
    fun sinhalaPhoneticSuggestionsPreserveRequiredExamples() {
        val samples = mapOf(
            "mama" to "මම",
            "kohomada" to "කොහොමද",
            "api" to "අපි",
        )
        samples.forEach { (latin, expectedSinhala) ->
            val context = engine.buildContext(
                textBeforeCursor = latin,
                currentWord = latin,
                languageMode = LanguageMode.SINHALA_PHONETIC,
            )
            val candidates = engine.getLocalSuggestions(context, defaultPrefs, safePolicy)
            assertTrue(
                "Expected $expectedSinhala for '$latin', got ${candidates.map { it.text }}",
                candidates.any { it.text == expectedSinhala },
            )
        }
    }

    @Test
    fun mixedSinhalaEnglishPredictsNaturalNextWordsWithoutCorruptingEnglish() {
        val context1 = engine.buildContext(
            textBeforeCursor = "mama office ",
            currentWord = "",
            languageMode = LanguageMode.SINHALA_PHONETIC,
        )
        val next1 = engine.getLocalSuggestions(context1, defaultPrefs, safePolicy)
        assertTrue(context1.isMixedLanguage)
        assertTrue(next1.any { it.text == "yanawa" || it.text == "යනවා" })

        val context2 = engine.buildContext(
            textBeforeCursor = "ada meeting ",
            currentWord = "",
            languageMode = LanguageMode.ENGLISH,
        )
        val next2 = engine.getLocalSuggestions(context2, defaultPrefs, safePolicy)
        assertTrue(next2.any { it.text == "ekak" || it.text == "එකක්" })

        val context3 = engine.buildContext(
            textBeforeCursor = "Ithin api ",
            currentWord = "",
            languageMode = LanguageMode.ENGLISH,
        )
        val next3 = engine.getLocalSuggestions(context3, defaultPrefs, safePolicy)
        assertTrue(next3.any { it.text == "yamu" || it.text == "යමු" })

        // Typing "today" inside mixed English context keeps "today" intact cleanly
        val mixedWordCtx = engine.buildContext(
            textBeforeCursor = "oya today",
            currentWord = "today",
            languageMode = LanguageMode.ENGLISH,
        )
        val wordSuggestions = engine.getLocalSuggestions(mixedWordCtx, defaultPrefs, safePolicy)
        assertEquals("today", wordSuggestions.first().text)
    }

    @Test
    fun personalDictionaryEntriesRankHighAndAvoidDuplicates() = runTest {
        personalDict.addWord("Kehan", "en")
        personalDict.addWord("kehan", "en") // duplicate normalized entry should merge
        assertEquals(1, personalDict.getSnapshot().size)

        val ctx = engine.buildContext(
            textBeforeCursor = "keh",
            currentWord = "keh",
            languageMode = LanguageMode.ENGLISH,
        )
        val suggestions = engine.getLocalSuggestions(ctx, defaultPrefs, safePolicy)
        assertEquals("Kehan", suggestions.first().text)
        assertEquals(SuggestionSource.PERSONAL_DICTIONARY, suggestions.first().source)
        assertFalse(suggestions.first().isAiGenerated)
    }
}
