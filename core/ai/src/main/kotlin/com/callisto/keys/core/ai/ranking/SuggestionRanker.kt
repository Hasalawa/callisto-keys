package com.callisto.keys.core.ai.ranking

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Predictably ranks and deduplicates candidates from local dictionaries, transliteration,
 * personal vocabulary, statistical next-word prediction, and optional AI providers.
 */
@Singleton
class SuggestionRanker @Inject constructor() {

    fun rank(
        candidates: List<AISuggestion>,
        currentInput: String,
        limit: Int = 3,
        languageMode: LanguageMode = LanguageMode.ENGLISH,
    ): List<AISuggestion> {
        if (candidates.isEmpty() || limit <= 0) return emptyList()

        val deduplicated = LinkedHashMap<String, AISuggestion>()
        candidates.forEach { candidate ->
            val trimmed = candidate.text.trim()
            if (trimmed.isEmpty()) return@forEach
            val key = trimmed.lowercase()
            val normalizedCandidate = if (trimmed == candidate.text) {
                candidate
            } else {
                candidate.copy(text = trimmed)
            }
            val existing = deduplicated[key]
            if (
                existing == null ||
                totalPriority(normalizedCandidate, currentInput, languageMode) >
                totalPriority(existing, currentInput, languageMode)
            ) {
                deduplicated[key] = normalizedCandidate
            }
        }

        val sorted = deduplicated.values
            .sortedWith(
                compareByDescending<AISuggestion> { tierWeight(it, currentInput, languageMode) }
                    .thenByDescending { it.confidenceScore }
                    .thenBy { it.text.length }
                    .thenBy { it.text },
            )

        if (sorted.size <= limit) return sorted

        val topLocalAndExact = sorted.take(limit).toMutableList()
        val topAi = sorted.firstOrNull { it.isAiGenerated }
        if (topAi != null && limit >= 3 && topLocalAndExact.none { it.text.equals(topAi.text, ignoreCase = true) }) {
            // Surface top contextual AI candidate in the trailing slot without displacing exact/primary local matches.
            topLocalAndExact[topLocalAndExact.lastIndex] = topAi
        }
        return topLocalAndExact
    }

    private fun totalPriority(
        suggestion: AISuggestion,
        currentInput: String,
        languageMode: LanguageMode,
    ): Float = tierWeight(suggestion, currentInput, languageMode) * 10f + suggestion.confidenceScore

    private fun tierWeight(
        suggestion: AISuggestion,
        currentInput: String,
        languageMode: LanguageMode,
    ): Int {
        if (suggestion.suggestionType == SuggestionType.EXACT_INPUT ||
            (currentInput.isNotEmpty() && suggestion.text == currentInput && !suggestion.isAiGenerated)
        ) {
            return 100
        }
        return when (suggestion.source) {
            SuggestionSource.USER_INPUT -> 98
            SuggestionSource.PERSONAL_DICTIONARY -> 92
            SuggestionSource.SWIPE_DECODER -> 90
            SuggestionSource.LOCAL_ENGLISH_DICTIONARY -> when {
                languageMode != LanguageMode.ENGLISH -> 80
                suggestion.suggestionType == SuggestionType.WORD_COMPLETION -> 86
                else -> 83
            }
            SuggestionSource.LOCAL_SINHALA_DICTIONARY ->
                if (languageMode == LanguageMode.ENGLISH) 82 else 88
            SuggestionSource.SINHALA_TRANSLITERATION ->
                if (languageMode == LanguageMode.ENGLISH) 80 else 86
            SuggestionSource.LOCAL_AUTOCORRECT -> 78
            SuggestionSource.LOCAL_NGRAM_PREDICTOR -> 74
            SuggestionSource.LOCAL_GRAMMAR_ENGINE -> 72
            SuggestionSource.AI_ON_DEVICE -> 68
            SuggestionSource.AI_REMOTE -> 64
        }
    }
}
