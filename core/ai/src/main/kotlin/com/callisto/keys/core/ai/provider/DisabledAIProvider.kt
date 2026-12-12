package com.callisto.keys.core.ai.provider

import com.callisto.keys.core.ai.model.AIErrorCode
import com.callisto.keys.core.ai.model.AIProviderConfig
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AIResponse
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Default zero-network [AIProvider] active whenever no authenticated backend endpoint
 * is configured or the user keeps remote AI processing disabled.
 */
@Singleton
class DisabledAIProvider @Inject constructor() : AIProvider {

    override val providerName: String = "disabled"
    override val config: AIProviderConfig = AIProviderConfig(isConfigured = false)

    override suspend fun checkAvailability(): Boolean = false

    override suspend fun generateSuggestions(request: AIRequest.SuggestionRequest): AIResponse =
        AIResponse(providerName = providerName, errorCode = AIErrorCode.UNCONFIGURED)

    override suspend fun predictNextWords(request: AIRequest.NextWordRequest): AIResponse =
        AIResponse(providerName = providerName, errorCode = AIErrorCode.UNCONFIGURED)

    override suspend fun correctText(request: AIRequest.CorrectionRequest): AIResponse =
        AIResponse(providerName = providerName, errorCode = AIErrorCode.UNCONFIGURED)

    override suspend fun improveSentence(request: AIRequest.RewriteRequest): AIResponse =
        AIResponse(providerName = providerName, errorCode = AIErrorCode.UNCONFIGURED)
}
