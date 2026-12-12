package com.callisto.keys.core.ai

import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.context.ContextBuilder
import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import com.callisto.keys.core.ai.engine.AutocorrectionEngine
import com.callisto.keys.core.ai.engine.GrammarCorrectionEngine
import com.callisto.keys.core.ai.engine.NextWordPredictor
import com.callisto.keys.core.ai.engine.SuggestionEngine
import com.callisto.keys.core.ai.engine.SuggestionTrigger
import com.callisto.keys.core.ai.model.AIErrorCode
import com.callisto.keys.core.ai.model.AIProviderConfig
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.provider.DisabledAIProvider
import com.callisto.keys.core.ai.provider.HttpTransport
import com.callisto.keys.core.ai.provider.HttpTransportResponse
import com.callisto.keys.core.ai.provider.RemoteAIProvider
import com.callisto.keys.core.ai.ranking.SuggestionRanker
import com.callisto.keys.core.ai.repository.DefaultSuggestionRepository
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.InMemorySinhalaDictionaryRepository
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AIProviderAndOrchestrationTest {

    private val privacyManager = AIPrivacyManager()

    @Test
    fun disabledProviderReturnsUnconfiguredSafely() = runTest {
        val provider = DisabledAIProvider()
        assertFalse(provider.checkAvailability())
        val response = provider.generateSuggestions(
            AIRequest.SuggestionRequest("1", LanguageMode.ENGLISH, "hel", "hel"),
        )
        assertEquals(AIErrorCode.UNCONFIGURED, response.errorCode)
        assertTrue(response.suggestions.isEmpty())
    }

    @Test
    fun remoteProviderHandlesSuccessEmptyRateLimitTimeoutAndOffline() = runTest {
        val logger = NoOpCallistoLogger
        val httpsConfig = AIProviderConfig(
            endpointUrl = "https://api.example.com/v1/ai",
            isConfigured = true,
            timeoutMs = 500L,
            maxRetries = 1,
        )

        // 1. Success + empty + 429 + 500
        var mode = "ok"
        val transport = object : HttpTransport {
            override suspend fun post(
                endpointUrl: String,
                operation: String,
                languageTag: String,
                sanitizedContext: String,
                currentWord: String,
                styleTag: String?,
                maxSuggestions: Int,
            ): HttpTransportResponse = when (mode) {
                "ok" -> HttpTransportResponse(200, listOf("hello", "helping"), listOf(0.9f, 0.8f))
                "empty" -> HttpTransportResponse(200, emptyList())
                "429" -> HttpTransportResponse(429)
                "invalid" -> HttpTransportResponse(400)
                "slow" -> {
                    delay(1_200L)
                    HttpTransportResponse(200, listOf("late"))
                }
                else -> throw IllegalStateException("Network down")
            }
        }

        val provider = RemoteAIProvider(httpsConfig, transport, privacyManager, logger)
        assertTrue(provider.checkAvailability())

        val okRes = provider.generateSuggestions(AIRequest.SuggestionRequest("1", LanguageMode.ENGLISH, "he", "he"))
        assertNull(okRes.errorCode)
        assertEquals(listOf("hello", "helping"), okRes.suggestions.map { it.text })
        assertTrue(okRes.suggestions.all { it.source == SuggestionSource.AI_REMOTE })

        mode = "empty"
        val emptyRes = provider.generateSuggestions(AIRequest.SuggestionRequest("2", LanguageMode.ENGLISH, "he", "he"))
        assertNull(emptyRes.errorCode)
        assertTrue(emptyRes.suggestions.isEmpty())

        mode = "429"
        val rateRes = provider.generateSuggestions(AIRequest.SuggestionRequest("3", LanguageMode.ENGLISH, "he", "he"))
        assertEquals(AIErrorCode.RATE_LIMITED, rateRes.errorCode)

        mode = "invalid"
        val invalidRes = provider.generateSuggestions(AIRequest.SuggestionRequest("4", LanguageMode.ENGLISH, "he", "he"))
        assertEquals(AIErrorCode.INVALID_RESPONSE, invalidRes.errorCode)

        mode = "slow"
        val timeoutRes = provider.generateSuggestions(AIRequest.SuggestionRequest("5", LanguageMode.ENGLISH, "he", "he"))
        assertEquals(AIErrorCode.TIMEOUT, timeoutRes.errorCode)

        val offlineProvider = RemoteAIProvider(httpsConfig, transport, privacyManager, logger) { false }
        val offRes = offlineProvider.generateSuggestions(AIRequest.SuggestionRequest("6", LanguageMode.ENGLISH, "he", "he"))
        assertEquals(AIErrorCode.OFFLINE, offRes.errorCode)
    }

    @Test
    fun orchestrationCancelsObsoleteRequestsCachesResultsAndSuppressesDuplicates() = runTest {
        var networkCalls = 0
        val remoteCallsForWord = mutableListOf<String>()
        val transport = object : HttpTransport {
            override suspend fun post(
                endpointUrl: String,
                operation: String,
                languageTag: String,
                sanitizedContext: String,
                currentWord: String,
                styleTag: String?,
                maxSuggestions: Int,
            ): HttpTransportResponse {
                networkCalls++
                remoteCallsForWord.add(currentWord)
                delay(150L)
                return HttpTransportResponse(200, listOf("${currentWord}_ai"))
            }
        }
        val config = AIProviderConfig(endpointUrl = "https://api.example.com/v1", isConfigured = true)
        val remoteProvider = RemoteAIProvider(config, transport, privacyManager, NoOpCallistoLogger)
        val cache = SuggestionCache()
        val repository = DefaultSuggestionRepository(remoteProvider, cache, privacyManager)

        val sinhalaDict = InMemorySinhalaDictionaryRepository()
        val normalization = SinhalaNormalizationService()
        val engDict = EnglishSeedDictionary()
        val personalDict = InMemoryPersonalDictionaryRepository()
        val ctxBuilder = ContextBuilder()
        val engine = SuggestionEngine(
            englishDictionary = engDict,
            sinhalaDictionary = sinhalaDict,
            personalDictionary = personalDict,
            wordCandidateProvider = OfflineWordCandidateProvider(
                RuleBasedSinhalaTransliterationEngine(sinhalaDict, normalization),
                sinhalaDict,
                normalization,
            ),
            normalizationService = normalization,
            autocorrectionEngine = AutocorrectionEngine(
                engDict, sinhalaDict, personalDict, normalization, ctxBuilder, privacyManager,
            ),
            nextWordPredictor = NextWordPredictor(privacyManager),
            grammarCorrectionEngine = GrammarCorrectionEngine(privacyManager),
            suggestionRanker = SuggestionRanker(),
            contextBuilder = ctxBuilder,
            privacyManager = privacyManager,
            suggestionRepository = repository,
        )

        val prefs = KeyboardPreferences(allowRemoteAiProcessing = true, suggestionCount = 3)
        val policy = AIPrivacyPolicy.from(prefs, isSensitiveField = false)
        val triggers = MutableSharedFlow<SuggestionTrigger>()
        val emissions = mutableListOf<String>()

        val job = launch {
            engine.observeEnhancedSuggestions(triggers, debounceMs = 180L).take(3).toList().forEach {
                emissions.add("${it.requestId}:loading=${it.isAiLoading}:${it.suggestions.map(AISuggestion::text)}")
            }
        }
        advanceUntilIdle()

        // Emit rapid triggers "ca" -> "car": "ca" must be cancelled before remote fetch executes.
        triggers.emit(
            SuggestionTrigger(
                requestId = "1",
                context = engine.buildContext("ca", "ca"),
                preferences = prefs,
                policy = policy,
            ),
        )
        advanceTimeBy(80L)
        triggers.emit(
            SuggestionTrigger(
                requestId = "2",
                context = engine.buildContext("car", "car"),
                preferences = prefs,
                policy = policy,
            ),
        )
        advanceTimeBy(400L)
        advanceUntilIdle()
        job.cancel()

        assertEquals(listOf("car"), remoteCallsForWord)
        assertEquals(1, networkCalls)
        assertTrue(emissions.any { it.contains("car_ai") })

        // Cache hit avoids redundant remote calls
        val cached = repository.fetchSuggestions(
            AIRequest.SuggestionRequest("3", LanguageMode.ENGLISH, "car", "car"),
            policy,
        )
        assertTrue(cached.fromCache)
        assertEquals(1, networkCalls)
    }
}
