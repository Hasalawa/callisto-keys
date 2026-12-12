package com.callisto.keys.core.ai.repository

import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.model.AIErrorCode
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AIResponse
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.privacy.AIPrivacyPolicy
import com.callisto.keys.core.ai.provider.AIProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Orchestrates optional [AIProvider] calls with cache deduplication, in-flight duplicate suppression,
 * strict privacy checks, and silent graceful fallback on errors.
 */
interface SuggestionRepository {
    suspend fun fetchSuggestions(request: AIRequest.SuggestionRequest, policy: AIPrivacyPolicy): AIResponse
    suspend fun fetchNextWords(request: AIRequest.NextWordRequest, policy: AIPrivacyPolicy): AIResponse
    suspend fun fetchCorrections(request: AIRequest.CorrectionRequest, policy: AIPrivacyPolicy): AIResponse
    suspend fun fetchRewrite(request: AIRequest.RewriteRequest, policy: AIPrivacyPolicy): AIResponse
    fun clearCache()
}

@Singleton
class DefaultSuggestionRepository @Inject constructor(
    private val aiProvider: AIProvider,
    private val cache: SuggestionCache,
    private val privacyManager: AIPrivacyManager,
) : SuggestionRepository {

    private val activeMutex = Mutex()
    private var lastCompletedKey: String? = null

    override suspend fun fetchSuggestions(
        request: AIRequest.SuggestionRequest,
        policy: AIPrivacyPolicy,
    ): AIResponse = executeGuarded(
        cacheKey = "sug:${request.languageMode.name}:${request.contextText}|${request.currentWord}",
        policy = policy,
        isExplicitUserAction = false,
    ) { aiProvider.generateSuggestions(request) }

    override suspend fun fetchNextWords(
        request: AIRequest.NextWordRequest,
        policy: AIPrivacyPolicy,
    ): AIResponse = executeGuarded(
        cacheKey = "next:${request.languageMode.name}:${request.contextText}",
        policy = policy,
        isExplicitUserAction = false,
    ) { aiProvider.predictNextWords(request) }

    override suspend fun fetchCorrections(
        request: AIRequest.CorrectionRequest,
        policy: AIPrivacyPolicy,
    ): AIResponse = executeGuarded(
        cacheKey = "corr:${request.languageMode.name}:${request.currentWord}",
        policy = policy,
        isExplicitUserAction = false,
    ) { aiProvider.correctText(request) }

    override suspend fun fetchRewrite(
        request: AIRequest.RewriteRequest,
        policy: AIPrivacyPolicy,
    ): AIResponse = executeGuarded(
        cacheKey = "rew:${request.style.name}:${request.languageMode.name}:${request.contextText}",
        policy = policy,
        isExplicitUserAction = true,
    ) { aiProvider.improveSentence(request) }

    override fun clearCache() {
        cache.clear()
        lastCompletedKey = null
    }

    private suspend fun executeGuarded(
        cacheKey: String,
        policy: AIPrivacyPolicy,
        isExplicitUserAction: Boolean,
        block: suspend () -> AIResponse,
    ): AIResponse {
        if (!privacyManager.canSendToRemote(policy, isExplicitUserAction = isExplicitUserAction)) {
            return AIResponse(providerName = aiProvider.providerName, errorCode = AIErrorCode.PRIVACY_BLOCKED)
        }
        cache.get(cacheKey)?.let { cached -> return cached }
        if (!aiProvider.checkAvailability()) {
            return AIResponse(providerName = aiProvider.providerName, errorCode = AIErrorCode.UNCONFIGURED)
        }

        return activeMutex.withLock {
            cache.get(cacheKey)?.let { return@withLock it }
            try {
                val result = block()
                if (result.errorCode == null && result.suggestions.isNotEmpty()) {
                    cache.put(cacheKey, result)
                    lastCompletedKey = cacheKey
                }
                result
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                AIResponse(providerName = aiProvider.providerName, errorCode = AIErrorCode.SERVER_ERROR)
            }
        }
    }
}
