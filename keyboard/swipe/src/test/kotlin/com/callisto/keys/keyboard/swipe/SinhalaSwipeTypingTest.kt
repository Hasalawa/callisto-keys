package com.callisto.keys.keyboard.swipe

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.swipe.data.dictionary.DictionaryIndexer
import com.callisto.keys.keyboard.swipe.data.dictionary.LocalDictionaryDataSource
import com.callisto.keys.keyboard.swipe.data.dictionary.WordFrequencyStore
import com.callisto.keys.keyboard.swipe.data.repository.SwipeDictionaryRepositoryImpl
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateGenerator
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateRanker
import com.callisto.keys.keyboard.swipe.domain.decoder.DefaultSwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.model.SwipeRejectionReason
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureRecognitionResult
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyPathExtractor
import com.callisto.keys.keyboard.swipe.domain.recognizer.SwipeGestureRecognizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SinhalaSwipeTypingTest {

    private val indexer = DictionaryIndexer()
    private val norm = SinhalaNormalizationService()

    private fun createStack(): Pair<SwipeGestureRecognizer, DefaultSwipeDecoder> {
        val englishSeed = EnglishSeedDictionary()
        val sinhalaRepo = InMemorySinhalaDictionaryRepository()
        val swipeRepo = SwipeDictionaryRepositoryImpl(
            LocalDictionaryDataSource(englishSeed),
            InMemoryPersonalDictionaryRepository(),
            sinhalaRepo,
            norm,
            indexer,
            WordFrequencyStore(),
        )
        runBlocking { swipeRepo.ensureIndexed() }
        val hitTester = KeyHitTester()
        val normalizer = GestureNormalizer()
        val recognizer = SwipeGestureRecognizer(normalizer, KeyPathExtractor(hitTester))
        val decoder = DefaultSwipeDecoder(
            CandidateGenerator(swipeRepo, hitTester),
            CandidateRanker(
                normalizer,
                swipeRepo,
                NextWordPredictor(AIPrivacyManager()),
                ContextBuilder(),
            ),
            RuleBasedSinhalaTransliterationEngine(sinhalaRepo, norm),
        )
        return recognizer to decoder
    }

    @Test
    fun sinhalaSwipeIsRejectedWhenExperimentalFlagIsOff() {
        val (recognizer, decoder) = createStack()
        val geometry = SwipeTestGeometries.qwerty(languageMode = LanguageMode.SINHALA_PHONETIC)
        val config = SwipeTestGeometries.defaultConfig(sinhalaExperimental = false)
        val pts = SwipeTestGeometries.synthesizeSwipe(geometry, listOf("m", "a", "m", "a"))
        val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path

        assertEquals(
            GestureResult.Rejected(SwipeRejectionReason.DISABLED),
            decoder.decode(path, geometry, config),
        )
    }

    @Test
    fun sinhalaPhoneticExperimentalSwipeDecodesCommonWords() {
        val (recognizer, decoder) = createStack()
        val geometry = SwipeTestGeometries.qwerty(languageMode = LanguageMode.SINHALA_PHONETIC)
        val config = SwipeTestGeometries.defaultConfig(sinhalaExperimental = true)
        val cases = listOf(
            "kohomada" to "\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF", // කොහොමද
            "amma" to "\u0D85\u0DB8\u0DCA\u0DB8\u0DCF", // අම්මා
            "gedara" to "\u0D9C\u0DD9\u0DAF\u0DBB", // ගෙදර
        )

        for ((latin, expectedSinhala) in cases) {
            val pts = SwipeTestGeometries.synthesizeSwipe(geometry, latin.map { it.toString() })
            val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path
            val result = decoder.decode(path, geometry, config)
            assertTrue("Expected Recognized for $latin", result is GestureResult.Recognized)
            val candidates = (result as GestureResult.Recognized).candidates
            assertTrue(
                "Expected $expectedSinhala in ${candidates.map { it.word }}",
                candidates.any { it.word == norm.normalize(expectedSinhala) },
            )
            assertTrue(candidates.first { it.word == norm.normalize(expectedSinhala) }.isExperimental)
        }
    }

    @Test
    fun sinhalaDirectDecomposesSplitVowelsAndDecodesWordOnPhysicalLayout() {
        // කොහොමද -> split vowel sign ො (\u0DDC) maps to [\u0DD9, \u0DCF]
        val tokens = indexer.toSinhalaDirectKeyTokens("\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF")
        assertTrue(tokens.contains("\u0DD9"))
        assertTrue(tokens.contains("\u0DCF"))
        assertEquals("\u0D9A", tokens.first())
        assertEquals("\u0DAF", tokens.last())

        val (recognizer, decoder) = createStack()
        val geometry = SwipeTestGeometries.sinhalaDirect()
        val config = SwipeTestGeometries.defaultConfig(sinhalaExperimental = true)
        val pts = SwipeTestGeometries.synthesizeSwipe(geometry, tokens)
        val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path
        val result = decoder.decode(path, geometry, config)
        assertTrue(result is GestureResult.Recognized)
        val words = (result as GestureResult.Recognized).candidates.map { it.word }
        assertTrue("Expected කොහොමද in $words", words.contains(norm.normalize("\u0D9A\u0DDC\u0DC4\u0DDC\u0DB8\u0DAF")))
    }
}
