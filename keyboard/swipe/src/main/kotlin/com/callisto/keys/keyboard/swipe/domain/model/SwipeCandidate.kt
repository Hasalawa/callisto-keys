package com.callisto.keys.keyboard.swipe.domain.model

import com.callisto.keys.domain.model.LanguageMode

/**
 * Ranked word candidate decoded from a continuous swipe gesture.
 */
data class SwipeCandidate(
    val word: String,
    val rawKeySequence: String,
    val languageTag: String,
    val languageMode: LanguageMode,
    val score: Float,
    val confidence: Float,
    val locationScore: Float,
    val shapeScore: Float,
    val sequenceScore: Float,
    val frequencyScore: Float,
    val isLowConfidence: Boolean,
    val isExperimental: Boolean = false,
)
