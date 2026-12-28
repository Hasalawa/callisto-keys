package com.callisto.keys.keyboard.swipe

import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.keyboard.swipe.data.dictionary.DictionaryIndexer
import com.callisto.keys.keyboard.swipe.data.dictionary.LocalDictionaryDataSource
import com.callisto.keys.keyboard.swipe.data.dictionary.WordFrequencyStore
import com.callisto.keys.keyboard.swipe.data.repository.SwipeDictionaryRepositoryImpl
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateGenerator
import com.callisto.keys.keyboard.swipe.domain.decoder.CandidateRanker
import com.callisto.keys.keyboard.swipe.domain.decoder.DefaultSwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.model.GestureResult
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureRecognitionResult
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyPathExtractor
import com.callisto.keys.keyboard.swipe.domain.recognizer.SwipeGestureRecognizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishSwipeTypingTest {

    @Test
    fun decodesCommonEnglishWordsAndContractionsWithNoisyPaths() {
        val englishSeed = EnglishSeedDictionary()
        val swipeRepo = SwipeDictionaryRepositoryImpl(
            LocalDictionaryDataSource(englishSeed),
            InMemoryPersonalDictionaryRepository(),
            InMemorySinhalaDictionaryRepository(),
            SinhalaNormalizationService(),
            DictionaryIndexer(),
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
            RuleBasedSinhalaTransliterationEngine(InMemorySinhalaDictionaryRepository(), SinhalaNormalizationService()),
        )

        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val words = listOf(
            "hello" to "hello",
            "world" to "world",
            "android" to "android",
            "keyboard" to "keyboard",
            "thanks" to "thanks",
            "please" to "please",
            "dont" to "don't",
            "cant" to "can't",
            "morning" to "morning",
            "friend" to "friend",
        )

        var top1Hits = 0
        var top3Hits = 0
        for ((gestureKeys, expected) in words) {
            val tokens = gestureKeys.map { it.toString() }
            val pts = SwipeTestGeometries.synthesizeSwipe(
                geometry = geometry,
                tokens = tokens,
                offsetX = { idx -> ((idx % 3) - 1) * 8f },
                offsetY = { idx -> ((idx % 2) * 2 - 1) * 6f },
            )
            val path = (recognizer.recognize(pts, geometry, config) as GestureRecognitionResult.Valid).path
            val result = decoder.decode(path, geometry, config)
            assertTrue("Expected Recognized for $expected, got $result", result is GestureResult.Recognized)
            val ranked = (result as GestureResult.Recognized).candidates.map { it.word.lowercase() }
            if (ranked.firstOrNull() == expected) top1Hits++
            if (expected in ranked) top3Hits++
        }

        assertTrue("Expected >= 7/10 top-1 accuracy on noisy English swipes, got $top1Hits/10", top1Hits >= 7)
        assertTrue("Expected >= 9/10 top-3 accuracy on noisy English swipes, got $top3Hits/10", top3Hits >= 9)
    }
}
