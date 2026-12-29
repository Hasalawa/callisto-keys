package com.callisto.keys.core.personalization.domain.engine

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.RecommendationRecord
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus
import com.callisto.keys.core.personalization.domain.model.RecommendationType
import com.callisto.keys.core.personalization.domain.model.TypingBehaviorStats
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates explainable, reversible adaptive recommendations strictly under a
 * recommendation-first model. Never silently mutates user keyboard settings.
 */
@Singleton
class AdaptiveSettingsManager @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    fun evaluateRecommendations(
        preferences: KeyboardPreferences,
        stats: TypingBehaviorStats,
        storedRecords: List<RecommendationRecord>,
    ): List<AdaptiveRecommendation> {
        if (!preferences.personalizationEnabled || !preferences.adaptiveRecommendationsEnabled) {
            return emptyList()
        }

        val recordById = storedRecords.associateBy { it.id }
        val result = mutableListOf<AdaptiveRecommendation>()
        val now = timeProvider.currentTimeMillis()

        // 1. Default language recommendation when one language dominates usage.
        val totalLang = stats.languageUsageCounts.values.sum()
        val topLangEntry = stats.languageUsageCounts.maxByOrNull { it.value }
        if (totalLang >= MIN_LANGUAGE_SAMPLES && topLangEntry != null) {
            val topLang = LanguageMode.fromName(topLangEntry.key)
            val ratio = topLangEntry.value.toFloat() / totalLang.toFloat()
            val id = "rec_default_lang_${topLang.name}"
            val stored = recordById[id]
            when {
                stored?.status == RecommendationStatus.APPROVED -> {
                    result.add(
                        AdaptiveRecommendation(
                            id = id,
                            type = RecommendationType.DEFAULT_LANGUAGE,
                            title = "Default language set to ${topLang.displayName}",
                            reason = "Applied based on ${ (ratio * 100).toInt() }% of recent sessions.",
                            currentValueLabel = preferences.defaultLanguageMode.displayName,
                            suggestedValueLabel = topLang.displayName,
                            suggestedValueRaw = topLang.name,
                            previousValueRaw = stored.previousValue,
                            status = RecommendationStatus.APPROVED,
                            updatedAt = stored.updatedAt,
                        ),
                    )
                }
                stored?.status == RecommendationStatus.DISMISSED -> Unit
                ratio >= 0.72f && preferences.defaultLanguageMode != topLang -> {
                    result.add(
                        AdaptiveRecommendation(
                            id = id,
                            type = RecommendationType.DEFAULT_LANGUAGE,
                            title = "Set ${topLang.displayName} as default language?",
                            reason = "You switched to ${topLang.displayName} in ${(ratio * 100).toInt()}% of recent sessions.",
                            currentValueLabel = preferences.defaultLanguageMode.displayName,
                            suggestedValueLabel = topLang.displayName,
                            suggestedValueRaw = topLang.name,
                            previousValueRaw = preferences.defaultLanguageMode.name,
                            status = RecommendationStatus.PENDING,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }

        // 2. Autocorrection relaxation if the user repeatedly reverts auto-corrections.
        if (stats.totalCorrections >= MIN_CORRECTION_REVERTS) {
            val suggested = when (preferences.autocorrectionLevel) {
                AutocorrectionLevel.BALANCED -> AutocorrectionLevel.CONSERVATIVE
                AutocorrectionLevel.CONSERVATIVE -> AutocorrectionLevel.OFF
                AutocorrectionLevel.OFF -> null
            }
            val id = "rec_autocorrect_relax"
            val stored = recordById[id]
            when {
                stored?.status == RecommendationStatus.APPROVED -> {
                    result.add(
                        AdaptiveRecommendation(
                            id = id,
                            type = RecommendationType.AUTOCORRECTION_LEVEL,
                            title = "Autocorrection softened",
                            reason = "Adjusted because autocorrections were frequently reverted.",
                            currentValueLabel = preferences.autocorrectionLevel.displayName,
                            suggestedValueLabel = stored.suggestedValue,
                            suggestedValueRaw = stored.suggestedValue,
                            previousValueRaw = stored.previousValue,
                            status = RecommendationStatus.APPROVED,
                            updatedAt = stored.updatedAt,
                        ),
                    )
                }
                stored?.status == RecommendationStatus.DISMISSED -> Unit
                suggested != null -> {
                    result.add(
                        AdaptiveRecommendation(
                            id = id,
                            type = RecommendationType.AUTOCORRECTION_LEVEL,
                            title = "Soften autocorrection to ${suggested.displayName}?",
                            reason = "You reverted ${stats.totalCorrections} automatic corrections recently.",
                            currentValueLabel = preferences.autocorrectionLevel.displayName,
                            suggestedValueLabel = suggested.displayName,
                            suggestedValueRaw = suggested.name,
                            previousValueRaw = preferences.autocorrectionLevel.name,
                            status = RecommendationStatus.PENDING,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }

        // 3. Swipe auto-insert recommendation when user frequently picks alternatives manually.
        if (preferences.swipeTypingEnabled && stats.totalSwipeSelections >= MIN_SWIPE_SELECTIONS && !preferences.swipeAutoInsertEnabled) {
            val id = "rec_swipe_auto_insert"
            val stored = recordById[id]
            if (stored?.status != RecommendationStatus.DISMISSED) {
                result.add(
                    AdaptiveRecommendation(
                        id = id,
                        type = RecommendationType.SWIPE_AUTO_INSERT,
                        title = "Enable automatic swipe insertion?",
                        reason = "You selected ${stats.totalSwipeSelections} swipe words comfortably. Auto-insert speeds up continuous typing.",
                        currentValueLabel = "Manual pick",
                        suggestedValueLabel = "Auto-insert",
                        suggestedValueRaw = "true",
                        previousValueRaw = "false",
                        status = if (stored?.status == RecommendationStatus.APPROVED) {
                            RecommendationStatus.APPROVED
                        } else {
                            RecommendationStatus.PENDING
                        },
                        updatedAt = stored?.updatedAt ?: now,
                    ),
                )
            }
        }

        return result
    }

    companion object {
        const val MIN_LANGUAGE_SAMPLES = 8
        const val MIN_CORRECTION_REVERTS = 5
        const val MIN_SWIPE_SELECTIONS = 10
    }
}
