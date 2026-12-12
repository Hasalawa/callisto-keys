package com.callisto.keys.core.ai.provider

import com.callisto.keys.core.ai.model.AIProviderConfig
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AIResponse

/**
 * Vendor-neutral contract for optional contextual AI suggestion, prediction,
 * grammar correction, and sentence improvement backends.
 */
interface AIProvider {
    val providerName: String
    val config: AIProviderConfig

    suspend fun checkAvailability(): Boolean
    suspend fun generateSuggestions(request: AIRequest.SuggestionRequest): AIResponse
    suspend fun predictNextWords(request: AIRequest.NextWordRequest): AIResponse
    suspend fun correctText(request: AIRequest.CorrectionRequest): AIResponse
    suspend fun improveSentence(request: AIRequest.RewriteRequest): AIResponse
}
