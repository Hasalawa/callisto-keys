package com.callisto.keys.core.language

import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.model.CandidateSource
import com.callisto.keys.core.language.model.TransliterationContext
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SinhalaTransliterationEngineTest {

    private lateinit var dictionary: InMemorySinhalaDictionaryRepository
    private lateinit var normalizationService: SinhalaNormalizationService
    private lateinit var engine: RuleBasedSinhalaTransliterationEngine

    @Before
    fun setUp() {
        dictionary = InMemorySinhalaDictionaryRepository()
        normalizationService = SinhalaNormalizationService()
        engine = RuleBasedSinhalaTransliterationEngine(dictionary, normalizationService)
    }

    @Test
    fun `required Phase 3 Sinhala phonetic acceptance examples resolve accurately`() {
        val expectedMappings = mapOf(
            "amma" to "අම්මා",
            "api" to "අපි",
            "mama" to "මම",
            "oyata" to "ඔයාට",
            "kohomada" to "කොහොමද",
            "sinhala" to "සිංහල",
            "gedara" to "ගෙදර",
            "hari" to "හරි",
            "yanawa" to "යනවා",
        )

        expectedMappings.forEach { (latin, expectedSinhala) ->
            val result = engine.transliterate(latin)
            assertEquals("Mismatch for '$latin'", expectedSinhala, result.primaryOutput)
        }
    }

    @Test
    fun `progressive typing updates composing output smoothly without premature breaks`() {
        val steps = listOf(
            "k" to "ක්",
            "ko" to "කො",
            "koh" to "කොහ්",
            "koho" to "කොහො",
            "kohom" to "කොහොම්",
            "kohoma" to "කොහොම",
            "kohomad" to "කොහොමද්",
            "kohomada" to "කොහොමද",
        )

        steps.forEach { (prefix, expected) ->
            val result = engine.transliterate(prefix)
            assertEquals("Prefix '$prefix'", expected, result.primaryOutput)
        }
    }

    @Test
    fun `consonant combinations rakaransaya and vowel signs compose valid Unicode`() {
        assertEquals("ක්‍රම", engine.transliterate("krama").primaryOutput)
        assertEquals("ප්‍රශ්න", engine.transliterate("prashna").primaryOutput)
        assertEquals("ශ්‍රී", engine.transliterate("shrii").primaryOutput)
        assertEquals("නංගි", engine.transliterate("nangi").primaryOutput)
        assertEquals("මල්ලි", engine.transliterate("malli").primaryOutput)
        assertEquals("කැමති", engine.transliterate("kaemathi").primaryOutput)
    }

    @Test
    fun `rule output remains available as candidate alongside dictionary variant`() {
        val result = engine.transliterate("amma")
        val candidateTexts = result.candidates.map { it.text }
        assertEquals("අම්මා", result.primaryOutput)
        assertTrue(candidateTexts.contains("අම්මා"))
        assertTrue(candidateTexts.contains("අම්ම"))
        assertTrue(
            result.candidates.any { it.source == CandidateSource.DICTIONARY_EXACT },
        )
    }

    @Test
    fun `disabling dictionary preference returns pure deterministic rule output`() {
        val result = engine.transliterate(
            latinInput = "amma",
            context = TransliterationContext(
                suggestionsEnabled = false,
                preferDictionaryMatch = false,
            ),
        )
        assertEquals("අම්ම", result.primaryOutput)
        assertEquals("අම්ම", result.ruleOutput)
    }

    @Test
    fun `normalization service detects Sinhala code points and strips trailing joiners`() {
        assertTrue(normalizationService.containsSinhala("මම today"))
        val clean = normalizationService.sanitizeTrailingJoiners("ශ්‍රී\u200D\u200C")
        assertEquals("ශ්‍රී", clean)
    }
}
