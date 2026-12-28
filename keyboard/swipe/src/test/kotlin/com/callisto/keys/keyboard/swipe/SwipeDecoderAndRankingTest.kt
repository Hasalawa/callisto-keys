package com.callisto.keys.keyboard.swipe

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.keyboard.engine.state.KeyboardMode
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeDecoderAndRankingTest {

    private fun createStack(): Pair<SwipeGestureRecognizer, Triple<DefaultSwipeDecoder, SwipeDictionaryRepositoryImpl, WordFrequencyStore>> {
        val englishSeed = EnglishSeedDictionary()
        val localData = LocalDictionaryDataSource(englishSeed)
        val personal = InMemoryPersonalDictionaryRepository()
        val sinhalaRepo = InMemorySinhalaDictionaryRepository()
        val norm = SinhalaNormalizationService()
        val indexer = DictionaryIndexer()
        val freqStore = WordFrequencyStore()
        val swipeRepo = SwipeDictionaryRepositoryImpl(localData, personal, sinhalaRepo, norm, indexer, freqStore)
        runBlocking { swipeRepo.ensureIndexed() }

        val hitTester = KeyHitTester()
        val normalizer = GestureNormalizer()
        val recognizer = SwipeGestureRecognizer(normalizer, KeyPathExtractor(hitTester))
        val generator = CandidateGenerator(swipeRepo, hitTester)
        val contextBuilder = ContextBuilder()
        val nextWordPredictor = NextWordPredictor(AIPrivacyManager())
        val ranker = CandidateRanker(normalizer, swipeRepo, nextWordPredictor, contextBuilder)
        val translit = RuleBasedSinhalaTransliterationEngine(sinhalaRepo, norm)
        val decoder = DefaultSwipeDecoder(generator, ranker, translit)
        return recognizer to Triple(decoder, swipeRepo, freqStore)
    }

    @Test
    fun exactAndApproximateSwipeDecodeReturnsMultipleRankedCandidatesAndCaches() {
        val (recognizer, stack) = createStack()
        val (decoder, swipeRepo, _) = stack
        assertTrue("Expected rich offline English lexicon", swipeRepo.englishWordCount() >= 800)

        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val pts = SwipeTestGeometries.synthesizeSwipe(geometry, listOf("h", "e", "l", "l", "o"))
        val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path

        val first = decoder.decode(path, geometry, config)
        assertTrue(first is GestureResult.Recognized)
        first as GestureResult.Recognized
        assertFalse(first.fromCache)
        assertEquals("hello", first.candidates.first().word.lowercase())
        assertTrue(first.candidates.size in 1..config.candidateCount)

        val second = decoder.decode(path, geometry, config) as GestureResult.Recognized
        assertTrue(second.fromCache)
        assertEquals(first.candidates.first().word, second.candidates.first().word)
    }

    @Test
    fun sensitiveFieldDisabledAndNonAlphabetModesAreRejected() {
        val (recognizer, stack) = createStack()
        val (decoder, _, _) = stack
        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val pts = SwipeTestGeometries.synthesizeSwipe(geometry, listOf("h", "e", "l", "o"))
        val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path

        assertEquals(
            GestureResult.Rejected(SwipeRejectionReason.SENSITIVE_FIELD),
            decoder.decode(path, geometry, config, isSensitiveField = true),
        )
        assertEquals(
            GestureResult.Rejected(SwipeRejectionReason.DISABLED),
            decoder.decode(path, geometry, config.copy(enabled = false)),
        )
        assertEquals(
            GestureResult.Rejected(SwipeRejectionReason.UNSUPPORTED_MODE),
            decoder.decode(path, geometry.copy(mode = KeyboardMode.NUMBER), config),
        )
    }

    @Test
    fun acceptanceBoostImprovesWordScore() {
        val (_, stack) = createStack()
        val (_, swipeRepo, _) = stack
        val before = swipeRepo.getAcceptanceBoost("hello", "en")
        swipeRepo.recordAcceptedWord("hello", "en")
        swipeRepo.recordAcceptedWord("hello", "en")
        val after = swipeRepo.getAcceptanceBoost("hello", "en")
        assertTrue(after > before)
        assertEquals(0.08f, after, 0.001f)
    }
}
