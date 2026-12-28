package com.callisto.keys.keyboard.swipe.domain.recognizer

import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.model.SwipeRejectionReason
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result of preprocessing raw touch samples into a normalized [GesturePath].
 */
sealed interface GestureRecognitionResult {
    data class Valid(val path: GesturePath) : GestureRecognitionResult
    data class Invalid(val reason: SwipeRejectionReason) : GestureRecognitionResult
}

/**
 * Converts raw gesture points and measured [KeyboardGeometry] into a normalized [GesturePath]
 * ready for dictionary decoding.
 */
@Singleton
class SwipeGestureRecognizer @Inject constructor(
    private val normalizer: GestureNormalizer,
    private val keyPathExtractor: KeyPathExtractor,
) {
    fun recognize(
        rawPoints: List<com.callisto.keys.keyboard.swipe.domain.model.GesturePoint>,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
        density: Float = 2.625f,
    ): GestureRecognitionResult {
        if (!config.enabled) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.DISABLED)
        }
        if (geometry.swipeableKeys.isEmpty() || rawPoints.size < 2) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_FEW_KEYS)
        }

        val deduped = normalizer.removeDuplicates(rawPoints, minDeltaPx = 2f * density.coerceAtLeast(0.75f))
        if (deduped.size < 2) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_SHORT)
        }

        val durationMs = (deduped.last().timestampMs - deduped.first().timestampMs).coerceAtLeast(0L)
        if (durationMs > config.maxGestureDurationMs) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_LONG_DURATION)
        }

        val totalDistance = normalizer.computeTotalDistance(deduped)
        val minDistancePx = config.effectiveMinDistancePx(density)
        if (totalDistance < minDistancePx) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_SHORT)
        }

        val smoothed = normalizer.smooth(deduped, config.smoothingLevel)
        val visited = keyPathExtractor.extractVisitedSequence(smoothed, geometry)
        if (visited.chars.distinct().size < 2) {
            return GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_FEW_KEYS)
        }

        val keyUnitPoints = smoothed.map { geometry.toKeyUnit(it.x, it.y) }
        val resampled = normalizer.resample(keyUnitPoints, config.resampleCount.coerceIn(12, 48))
        val shape = normalizer.normalizeShape(resampled)
        val inflections = keyPathExtractor.extractInflectionChars(smoothed, geometry)

        return GestureRecognitionResult.Valid(
            GesturePath(
                rawPoints = rawPoints,
                smoothedPoints = smoothed,
                resampledPoints = resampled,
                shapeSignature = shape,
                visitedKeyIds = visited.keyIds,
                visitedChars = visited.chars,
                inflectionChars = inflections,
                startPoint = smoothed.first(),
                endPoint = smoothed.last(),
                totalDistancePx = totalDistance,
                durationMs = durationMs,
                keyUnitPx = geometry.keyUnitPx,
            ),
        )
    }
}
