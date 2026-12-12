package com.callisto.keys.core.language.model

import com.callisto.keys.domain.model.LanguageMode

/**
 * Metadata describing a typing language/strategy supported by Callisto Keys.
 */
data class LanguageDefinition(
    val mode: LanguageMode,
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val isRightToLeft: Boolean = false,
)

/**
 * Deterministic rule mapping a Latin phonetic token to Sinhala Unicode output.
 */
data class TransliterationRule(
    val latinPattern: String,
    val baseOutput: String,
    val alternativeOutputs: List<String> = emptyList(),
    val requiresWordInternalPosition: Boolean = false,
)

/**
 * Context supplied to [com.callisto.keys.core.language.engine.TransliterationEngine].
 */
data class TransliterationContext(
    val languageMode: LanguageMode = LanguageMode.SINHALA_PHONETIC,
    val suggestionsEnabled: Boolean = true,
    val preferDictionaryMatch: Boolean = true,
)

/**
 * Output produced by transliterating a Latin composing token buffer.
 */
data class TransliterationResult(
    val latinInput: String,
    val ruleOutput: String,
    val primaryOutput: String,
    val candidates: List<WordCandidate>,
)

/**
 * Persisted or seeded Sinhala dictionary entry linking phonetic Latin input to a Sinhala word.
 */
data class SinhalaDictionaryEntry(
    val id: Long = 0L,
    val latinInput: String,
    val sinhalaWord: String,
    val frequency: Int,
    val language: String = "si",
    val isVerified: Boolean = true,
)

/**
 * Origin of a suggested word candidate for ranking and UI presentation.
 */
enum class CandidateSource {
    TRANSLITERATION_RULE,
    TRANSLITERATION_VARIANT,
    DICTIONARY_EXACT,
    DICTIONARY_PREFIX,
    SINHALA_PREFIX,
}

/**
 * A selectable candidate word shown in the keyboard suggestion strip.
 */
data class WordCandidate(
    val text: String,
    val latinMatch: String = "",
    val score: Int = 0,
    val source: CandidateSource = CandidateSource.TRANSLITERATION_RULE,
)
