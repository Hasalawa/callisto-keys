package com.callisto.keys.core.ai.model

import com.callisto.keys.domain.model.LanguageMode

/**
 * Semantic category of a suggested candidate shown or applied by the keyboard.
 */
enum class SuggestionType {
    EXACT_INPUT,
    WORD_COMPLETION,
    TRANSLITERATION,
    AUTOCORRECTION,
    NEXT_WORD,
    GRAMMAR_CORRECTION,
    SENTENCE_REWRITE,
    PERSONAL_DICTIONARY,
    SWIPE_CANDIDATE,
}

/**
 * Subsystem or provider that produced a candidate suggestion.
 */
enum class SuggestionSource {
    USER_INPUT,
    LOCAL_ENGLISH_DICTIONARY,
    LOCAL_SINHALA_DICTIONARY,
    SINHALA_TRANSLITERATION,
    PERSONAL_DICTIONARY,
    LOCAL_NGRAM_PREDICTOR,
    LOCAL_AUTOCORRECT,
    LOCAL_GRAMMAR_ENGINE,
    SWIPE_DECODER,
    AI_REMOTE,
    AI_ON_DEVICE,
}

/**
 * Supported sentence transformation and correction modes.
 */
enum class RewriteStyle(val displayName: String) {
    GRAMMAR_FIX("Fix Grammar"),
    SPELLING_FIX("Fix Spelling"),
    IMPROVE("Improve"),
    SHORTER("Shorter"),
    PROFESSIONAL("Professional"),
    FRIENDLY("Friendly"),
}

/**
 * Describes how a selected suggestion modifies text around the cursor.
 */
data class ReplacementRange(
    val beforeCursorChars: Int = 0,
    val afterCursorChars: Int = 0,
    val replacesComposing: Boolean = true,
)

/**
 * Unified suggestion model consumed across `:core:ai`, `:keyboard:engine`, and `:keyboard:presentation`.
 */
data class AISuggestion(
    val text: String,
    val originalInput: String = "",
    val language: String = "en",
    val suggestionType: SuggestionType = SuggestionType.WORD_COMPLETION,
    val confidenceScore: Float = 0.5f,
    val source: SuggestionSource = SuggestionSource.LOCAL_ENGLISH_DICTIONARY,
    val replacementRange: ReplacementRange = ReplacementRange(),
    val explanation: String? = null,
) {
    val isAiGenerated: Boolean
        get() = source == SuggestionSource.AI_REMOTE || source == SuggestionSource.AI_ON_DEVICE
}

/**
 * Runtime configuration governing optional remote AI requests.
 * Remote AI remains disabled unless [endpointUrl] is configured and [isConfigured] is true.
 */
data class AIProviderConfig(
    val endpointUrl: String? = null,
    val isConfigured: Boolean = false,
    val timeoutMs: Long = 1_500L,
    val maxRetries: Int = 1,
    val debounceMs: Long = 180L,
    val maxContextChars: Int = 96,
    val maxSuggestions: Int = 3,
)

/**
 * Explicit error categories emitted when an AI provider cannot fulfill a request.
 */
enum class AIErrorCode {
    OFFLINE,
    UNCONFIGURED,
    TIMEOUT,
    RATE_LIMITED,
    INVALID_RESPONSE,
    SERVER_ERROR,
    PRIVACY_BLOCKED,
    CANCELLED,
}

/**
 * Structured request types sent through [com.callisto.keys.core.ai.provider.AIProvider].
 */
sealed interface AIRequest {
    val requestId: String
    val attempt: Int
    val languageMode: LanguageMode
    val contextText: String
    val currentWord: String
    val maxSuggestions: Int

    data class SuggestionRequest(
        override val requestId: String,
        override val languageMode: LanguageMode,
        override val contextText: String,
        override val currentWord: String,
        override val maxSuggestions: Int = 3,
        override val attempt: Int = 0,
    ) : AIRequest

    data class NextWordRequest(
        override val requestId: String,
        override val languageMode: LanguageMode,
        override val contextText: String,
        override val currentWord: String = "",
        override val maxSuggestions: Int = 3,
        override val attempt: Int = 0,
    ) : AIRequest

    data class CorrectionRequest(
        override val requestId: String,
        override val languageMode: LanguageMode,
        override val contextText: String,
        override val currentWord: String,
        override val maxSuggestions: Int = 3,
        override val attempt: Int = 0,
    ) : AIRequest

    data class RewriteRequest(
        override val requestId: String,
        override val languageMode: LanguageMode,
        override val contextText: String,
        val style: RewriteStyle,
        override val currentWord: String = "",
        override val maxSuggestions: Int = 3,
        override val attempt: Int = 0,
    ) : AIRequest
}

/**
 * Unified response from an [com.callisto.keys.core.ai.provider.AIProvider] or cache lookup.
 */
data class AIResponse(
    val suggestions: List<AISuggestion> = emptyList(),
    val providerName: String = "local",
    val fromCache: Boolean = false,
    val errorCode: AIErrorCode? = null,
)

/**
 * Local user-approved vocabulary entry stored privately on device.
 */
data class PersonalDictionaryEntry(
    val id: Long = 0L,
    val word: String,
    val language: String = "en",
    val normalizedWord: String = word.trim().lowercase(),
    val createdAt: Long = 0L,
    val usageCount: Int = 1,
    val isUserApproved: Boolean = true,
)

/**
 * Outcome of evaluating whether an automatic boundary correction should apply.
 */
data class AutocorrectDecision(
    val shouldAutoApply: Boolean,
    val replacement: AISuggestion? = null,
    val originalWord: String = "",
)

/**
 * Tracks a boundary auto-correction so an immediate Backspace can revert it cleanly.
 */
data class UndoAutocorrectState(
    val originalWord: String,
    val correctedWord: String,
    val trailingText: String = " ",
)
