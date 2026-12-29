package com.callisto.keys.core.personalization.domain.engine

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.personalization.domain.model.PersonalizationEvent
import com.callisto.keys.core.personalization.domain.model.PersonalizationSettings
import com.callisto.keys.core.personalization.domain.model.TypingBehaviorStats
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Validates, deduplicates, and records privacy-safe aggregate personalization events.
 */
@Singleton
class PersonalizationEventProcessor @Inject constructor(
    private val behaviorRepository: TypingBehaviorRepository,
    private val policy: PersonalizationPolicy,
    private val timeProvider: TimeProvider,
) {
    @Volatile
    private var lastEventKey: String = ""

    @Volatile
    private var lastEventTimeMs: Long = 0L

    suspend fun process(
        event: PersonalizationEvent,
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean = false,
    ): Boolean {
        val now = timeProvider.currentTimeMillis()
        val dedupeKey = event.toString()
        if (dedupeKey == lastEventKey && (now - lastEventTimeMs) in 0L..DEDUPE_WINDOW_MS) {
            return false
        }

        val recorded = when (event) {
            is PersonalizationEvent.SuggestionAccepted -> {
                if (!policy.canRecordAcceptedSuggestion(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    val token = policy.sanitizeCandidateToken(event.candidateText, event.languageTag) ?: return false
                    val lang = if (event.languageTag.lowercase().startsWith("si")) "si" else "en"
                    behaviorRepository.recordFeedbackIncrement(
                        normalizedCandidate = token,
                        languageTag = lang,
                        acceptedDelta = 1,
                        swipeAcceptedDelta = if (event.isSwipe) 1 else 0,
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.SuggestionRejected -> {
                if (!policy.canRecordCorrectionOrRejection(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    val token = policy.sanitizeCandidateToken(event.candidateText, event.languageTag) ?: return false
                    val lang = if (event.languageTag.lowercase().startsWith("si")) "si" else "en"
                    behaviorRepository.recordFeedbackIncrement(
                        normalizedCandidate = token,
                        languageTag = lang,
                        rejectedDelta = 1,
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.AutocorrectReverted -> {
                if (!policy.canRecordCorrectionOrRejection(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    val token = policy.sanitizeCandidateToken(event.rejectedCorrection, event.languageTag) ?: return false
                    val lang = if (event.languageTag.lowercase().startsWith("si")) "si" else "en"
                    behaviorRepository.recordFeedbackIncrement(
                        normalizedCandidate = token,
                        languageTag = lang,
                        correctionDelta = 1,
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.LanguageModeUsed -> {
                if (!policy.canRecordLanguagePreference(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    behaviorRepository.incrementCounter(
                        bucket = TypingBehaviorStats.BUCKET_LANGUAGE,
                        metricKey = event.languageMode.name,
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.LayoutModeUsed -> {
                if (!policy.canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    behaviorRepository.incrementCounter(
                        bucket = TypingBehaviorStats.BUCKET_LAYOUT,
                        metricKey = event.layoutName.trim().uppercase(),
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.SymbolUsed -> {
                if (!policy.canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    val clean = policy.sanitizeSymbol(event.symbol) ?: return false
                    behaviorRepository.incrementCounter(
                        bucket = TypingBehaviorStats.BUCKET_SYMBOL,
                        metricKey = clean,
                        timestampMs = now,
                    )
                    true
                }
            }

            is PersonalizationEvent.EmojiCategoryUsed -> {
                if (!policy.canRecordEmojiCategory(settings, isSensitiveField, noPersonalizedLearning)) {
                    false
                } else {
                    behaviorRepository.incrementCounter(
                        bucket = TypingBehaviorStats.BUCKET_EMOJI_CATEGORY,
                        metricKey = event.categoryName.trim().uppercase(),
                        timestampMs = now,
                    )
                    true
                }
            }
        }

        if (recorded) {
            lastEventKey = dedupeKey
            lastEventTimeMs = now
        }
        return recorded
    }

    companion object {
        private const val DEDUPE_WINDOW_MS = 250L
    }
}
