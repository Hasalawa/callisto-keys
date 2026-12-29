package com.callisto.keys.core.personalization.domain.engine

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.ranking.SuggestionPersonalizationHook
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.ln

/**
 * Deterministic, pure-Kotlin suggestion ranker adding bounded, recency-decayed
 * personalization signals strictly from volatile in-memory snapshots.
 */
@Singleton
class SuggestionRankingPersonalizer @Inject constructor(
    private val behaviorRepository: TypingBehaviorRepository,
    private val normalizationService: SinhalaNormalizationService,
    private val timeProvider: TimeProvider,
) : SuggestionPersonalizationHook {

    override fun personalize(
        candidates: List<AISuggestion>,
        preferences: KeyboardPreferences,
        languageMode: LanguageMode,
        isSensitiveField: Boolean,
    ): List<AISuggestion> {
        if (
            !preferences.personalizationEnabled ||
            !preferences.personalizedSuggestionsEnabled ||
            isSensitiveField ||
            candidates.size <= 1
        ) {
            return candidates
        }

        val snapshot = behaviorRepository.getFeedbackSnapshot()
        if (snapshot.isEmpty()) return candidates

        val nowMs = timeProvider.currentTimeMillis()
        // Anchor EXACT_INPUT items so personalization never suppresses what the user explicitly typed.
        val exactAnchored = candidates.filter { it.suggestionType == SuggestionType.EXACT_INPUT }
        val rankable = candidates.filter { it.suggestionType != SuggestionType.EXACT_INPUT }
        if (rankable.size <= 1) return candidates

        val scored = rankable.mapIndexed { originalIndex, suggestion ->
            val langTag = normalizeLangTag(suggestion.language)
            val normalizedText = if (langTag == "si") {
                normalizationService.normalize(suggestion.text.trim())
            } else {
                suggestion.text.trim().lowercase()
            }
            val record = snapshot[TypingBehaviorRepository.feedbackKey(normalizedText, langTag)]
            val delta = if (record != null) {
                computeBoundedDelta(record.acceptedCount, record.swipeAcceptedCount, record.rejectedCount, record.correctionCount, record.lastUpdatedAt, nowMs)
            } else {
                0f
            }
            val adjustedConfidence = (suggestion.confidenceScore + delta).coerceIn(0.05f, 0.99f)
            Triple(originalIndex, suggestion.copy(confidenceScore = adjustedConfidence), adjustedConfidence)
        }

        val reordered = scored.sortedWith(
            compareByDescending<Triple<Int, AISuggestion, Float>> { it.third }
                .thenBy { it.first },
        ).map { it.second }

        return exactAnchored + reordered
    }

    internal fun computeBoundedDelta(
        accepted: Int,
        swipeAccepted: Int,
        rejected: Int,
        corrected: Int,
        lastUpdatedAtMs: Long,
        nowMs: Long,
    ): Float {
        val positiveSignal = ln(1.0 + accepted + swipeAccepted * 1.2) * POSITIVE_SCALE
        val negativeSignal = ln(1.0 + rejected + corrected * 1.1) * NEGATIVE_SCALE
        val ageDays = ((nowMs - lastUpdatedAtMs).coerceAtLeast(0L) / MILLIS_PER_DAY)
        val decay = exp(-ageDays / HALF_LIFE_DAYS)
        return ((positiveSignal - negativeSignal) * decay).toFloat().coerceIn(MIN_DELTA, MAX_DELTA)
    }

    private fun normalizeLangTag(tag: String): String =
        if (tag.lowercase().startsWith("si")) "si" else "en"

    companion object {
        private const val POSITIVE_SCALE = 0.085
        private const val NEGATIVE_SCALE = 0.065
        private const val MIN_DELTA = -0.12f
        private const val MAX_DELTA = 0.18f
        private const val HALF_LIFE_DAYS = 14.0
        private const val MILLIS_PER_DAY = 86_400_000.0
    }
}
