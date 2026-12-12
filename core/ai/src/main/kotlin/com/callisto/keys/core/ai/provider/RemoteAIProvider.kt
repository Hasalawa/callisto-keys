package com.callisto.keys.core.ai.provider

import com.callisto.keys.core.ai.model.AIErrorCode
import com.callisto.keys.core.ai.model.AIProviderConfig
import com.callisto.keys.core.ai.model.AIRequest
import com.callisto.keys.core.ai.model.AIResponse
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.ReplacementRange
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.common.CallistoLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

private const val TAG = "RemoteAIProvider"

/**
 * Transport result returned by an HTTPS backend adapter without embedding secrets in the APK.
 */
data class HttpTransportResponse(
    val statusCode: Int,
    val candidateTexts: List<String> = emptyList(),
    val confidences: List<Float> = emptyList(),
)

/**
 * Replaceable transport abstraction for remote HTTPS AI endpoints.
 */
interface HttpTransport {
    suspend fun post(
        endpointUrl: String,
        operation: String,
        languageTag: String,
        sanitizedContext: String,
        currentWord: String,
        styleTag: String? = null,
        maxSuggestions: Int = 3,
    ): HttpTransportResponse
}

/**
 * Remote AI provider enforcing HTTPS-only endpoints, strict timeouts, rate-limit handling,
 * bounded retries, input sanitization, and zero text logging.
 */
class RemoteAIProvider(
    override val config: AIProviderConfig,
    private val transport: HttpTransport,
    private val privacyManager: AIPrivacyManager,
    private val logger: CallistoLogger,
    private val isOnlineProvider: () -> Boolean = { true },
) : AIProvider {

    override val providerName: String = "remote_https"

    override suspend fun checkAvailability(): Boolean {
        val url = config.endpointUrl?.trim() ?: return false
        return config.isConfigured && url.startsWith("https://", ignoreCase = true) && isOnlineProvider()
    }

    override suspend fun generateSuggestions(request: AIRequest.SuggestionRequest): AIResponse =
        execute(
            operation = "suggestions",
            request = request,
            suggestionType = SuggestionType.WORD_COMPLETION,
            replacesComposing = true,
        )

    override suspend fun predictNextWords(request: AIRequest.NextWordRequest): AIResponse =
        execute(
            operation = "next_word",
            request = request,
            suggestionType = SuggestionType.NEXT_WORD,
            replacesComposing = false,
        )

    override suspend fun correctText(request: AIRequest.CorrectionRequest): AIResponse =
        execute(
            operation = "correct",
            request = request,
            suggestionType = SuggestionType.GRAMMAR_CORRECTION,
            replacesComposing = true,
        )

    override suspend fun improveSentence(request: AIRequest.RewriteRequest): AIResponse =
        execute(
            operation = "rewrite",
            request = request,
            suggestionType = SuggestionType.SENTENCE_REWRITE,
            replacesComposing = true,
            styleTag = request.style.name,
        )

    private suspend fun execute(
        operation: String,
        request: AIRequest,
        suggestionType: SuggestionType,
        replacesComposing: Boolean,
        styleTag: String? = null,
    ): AIResponse {
        val url = config.endpointUrl?.trim().orEmpty()
        if (!config.isConfigured || !url.startsWith("https://", ignoreCase = true)) {
            return AIResponse(providerName = providerName, errorCode = AIErrorCode.UNCONFIGURED)
        }
        if (!isOnlineProvider()) {
            return AIResponse(providerName = providerName, errorCode = AIErrorCode.OFFLINE)
        }

        val sanitizedContext = privacyManager.sanitizeContextForRemote(
            text = request.contextText,
            maxChars = config.maxContextChars,
        )
        val cleanWord = request.currentWord.trim().take(48)

        var attempt = 0
        var lastError: AIErrorCode = AIErrorCode.SERVER_ERROR
        val maxAttempts = (config.maxRetries + 1).coerceIn(1, 3)

        while (attempt < maxAttempts) {
            try {
                val httpResponse = withTimeout(config.timeoutMs.coerceIn(300L, 10_000L)) {
                    transport.post(
                        endpointUrl = url,
                        operation = operation,
                        languageTag = request.languageMode.languageTag,
                        sanitizedContext = sanitizedContext,
                        currentWord = cleanWord,
                        styleTag = styleTag,
                        maxSuggestions = request.maxSuggestions.coerceIn(1, 5),
                    )
                }

                when (httpResponse.statusCode) {
                    in 200..299 -> {
                        val parsed = validateAndMap(
                            response = httpResponse,
                            request = request,
                            suggestionType = suggestionType,
                            replacesComposing = replacesComposing,
                        )
                        return if (parsed.isEmpty()) {
                            AIResponse(providerName = providerName, suggestions = emptyList())
                        } else {
                            AIResponse(providerName = providerName, suggestions = parsed)
                        }
                    }

                    429 -> {
                        logger.warn(TAG, "Remote AI rate limited on $operation")
                        return AIResponse(providerName = providerName, errorCode = AIErrorCode.RATE_LIMITED)
                    }

                    in 500..599 -> {
                        lastError = AIErrorCode.SERVER_ERROR
                    }

                    else -> {
                        return AIResponse(providerName = providerName, errorCode = AIErrorCode.INVALID_RESPONSE)
                    }
                }
            } catch (_: TimeoutCancellationException) {
                lastError = AIErrorCode.TIMEOUT
                logger.warn(TAG, "Remote AI timeout on $operation attempt=${attempt + 1}")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                lastError = AIErrorCode.OFFLINE
                logger.warn(TAG, "Remote AI error on $operation", t)
            }

            attempt++
            if (attempt < maxAttempts) {
                delay(120L * attempt)
            }
        }

        return AIResponse(providerName = providerName, errorCode = lastError)
    }

    private fun validateAndMap(
        response: HttpTransportResponse,
        request: AIRequest,
        suggestionType: SuggestionType,
        replacesComposing: Boolean,
    ): List<AISuggestion> {
        if (response.candidateTexts.isEmpty()) return emptyList()
        return response.candidateTexts
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.length <= 240 }
            .distinct()
            .take(request.maxSuggestions.coerceIn(1, 5))
            .mapIndexed { idx, text ->
                val conf = response.confidences.getOrNull(idx)?.coerceIn(0.1f, 0.99f)
                    ?: (0.76f - idx * 0.06f).coerceAtLeast(0.4f)
                AISuggestion(
                    text = text,
                    originalInput = request.currentWord,
                    language = request.languageMode.languageTag.substringBefore("-"),
                    suggestionType = suggestionType,
                    confidenceScore = conf,
                    source = SuggestionSource.AI_REMOTE,
                    replacementRange = ReplacementRange(
                        beforeCursorChars = if (replacesComposing) request.currentWord.length else 0,
                        replacesComposing = replacesComposing,
                    ),
                )
            }
            .toList()
    }
}
