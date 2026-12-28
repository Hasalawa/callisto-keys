package com.callisto.keys.keyboard.swipe.domain.model

import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration

/**
 * Configurable weights governing swipe candidate ranking.
 */
data class SwipeScoringWeights(
    val location: Float = 0.40f,
    val shape: Float = 0.22f,
    val sequence: Float = 0.20f,
    val frequency: Float = 0.14f,
    val context: Float = 0.04f,
)

/**
 * Runtime configuration governing gesture tracking, smoothing, decoding, and thresholds.
 */
data class SwipeConfiguration(
    val enabled: Boolean = true,
    val trailEnabled: Boolean = true,
    val sensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    val minDistanceDp: Int = 36,
    val smoothingLevel: SwipeSmoothingLevel = SwipeSmoothingLevel.MEDIUM,
    val candidateCount: Int = 3,
    val autoInsertEnabled: Boolean = true,
    val englishEnabled: Boolean = true,
    val sinhalaExperimentalEnabled: Boolean = false,
    val maxRawPoints: Int = 256,
    val maxGestureDurationMs: Long = 4_500L,
    val minConfidenceThreshold: Float = 0.42f,
    val minRejectThreshold: Float = 0.27f,
    val resampleCount: Int = 24,
    val weights: SwipeScoringWeights = SwipeScoringWeights(),
) {
    fun effectiveMinDistancePx(density: Float): Float =
        (minDistanceDp.coerceIn(20, 64) * density.coerceAtLeast(0.75f) * sensitivity.distanceMultiplier)
            .coerceAtLeast(16f * density.coerceAtLeast(0.75f))

    fun proximityRadiusKeyUnits(): Float =
        (1.35f + sensitivity.proximityRadiusBonus).coerceIn(0.95f, 1.85f)

    companion object {
        fun fromPreferences(preferences: KeyboardPreferences): SwipeConfiguration = SwipeConfiguration(
            enabled = preferences.swipeTypingEnabled,
            trailEnabled = preferences.swipeTrailEnabled,
            sensitivity = preferences.swipeSensitivity,
            minDistanceDp = preferences.swipeMinDistanceDp.coerceIn(20, 64),
            smoothingLevel = preferences.swipeSmoothingLevel,
            candidateCount = preferences.swipeCandidateCount.coerceIn(1, 5),
            autoInsertEnabled = preferences.swipeAutoInsertEnabled,
            englishEnabled = preferences.swipeEnglishEnabled,
            sinhalaExperimentalEnabled = preferences.swipeSinhalaExperimentalEnabled,
        )

        fun fromKeyboardConfiguration(configuration: KeyboardConfiguration): SwipeConfiguration =
            SwipeConfiguration(
                enabled = configuration.swipeTypingEnabled,
                trailEnabled = configuration.swipeTrailEnabled,
                sensitivity = configuration.swipeSensitivity,
                minDistanceDp = configuration.swipeMinDistanceDp.coerceIn(20, 64),
                smoothingLevel = configuration.swipeSmoothingLevel,
                candidateCount = configuration.swipeCandidateCount.coerceIn(1, 5),
                autoInsertEnabled = configuration.swipeAutoInsertEnabled,
                englishEnabled = configuration.swipeEnglishEnabled,
                sinhalaExperimentalEnabled = configuration.swipeSinhalaExperimentalEnabled,
            )
    }
}
