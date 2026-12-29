package com.callisto.keys.core.personalization.domain.model

/**
 * Aggregate privacy-safe feedback counters for a single sanitized suggestion token.
 * Never stores surrounding sentences, raw keystrokes, or message contexts.
 */
data class SuggestionFeedbackRecord(
    val normalizedCandidate: String,
    val languageTag: String,
    val acceptedCount: Int = 0,
    val rejectedCount: Int = 0,
    val correctionCount: Int = 0,
    val swipeAcceptedCount: Int = 0,
    val lastUpdatedAt: Long = 0L,
)
