package com.callisto.keys.core.personalization.domain.model

enum class RecommendationType {
    DEFAULT_LANGUAGE,
    KEYBOARD_HEIGHT,
    AUTOCORRECTION_LEVEL,
    SWIPE_AUTO_INSERT,
    HAPTIC_FEEDBACK,
}

enum class RecommendationStatus {
    PENDING,
    APPROVED,
    DISMISSED,
    REVERTED,
}

/**
 * Persisted approval/dismissal state for an adaptive keyboard recommendation.
 */
data class RecommendationRecord(
    val id: String,
    val type: RecommendationType,
    val status: RecommendationStatus,
    val previousValue: String? = null,
    val suggestedValue: String,
    val updatedAt: Long,
)

/**
 * Explainable, reversible recommendation surfaced to the user before applying any setting change.
 */
data class AdaptiveRecommendation(
    val id: String,
    val type: RecommendationType,
    val title: String,
    val reason: String,
    val currentValueLabel: String,
    val suggestedValueLabel: String,
    val suggestedValueRaw: String,
    val previousValueRaw: String? = null,
    val status: RecommendationStatus = RecommendationStatus.PENDING,
    val updatedAt: Long = 0L,
)
