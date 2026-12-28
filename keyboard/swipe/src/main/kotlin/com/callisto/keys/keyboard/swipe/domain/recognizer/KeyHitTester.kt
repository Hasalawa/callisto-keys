package com.callisto.keys.keyboard.swipe.domain.recognizer

import com.callisto.keys.keyboard.swipe.domain.model.KeyBounds
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

/**
 * Pure-Kotlin key hit tester operating strictly on measured [KeyboardGeometry].
 */
@Singleton
class KeyHitTester @Inject constructor() {

    /**
     * Returns the swipeable key containing `(x, y)` or the nearest swipeable key within
     * `1.25` key units. Returns `null` when far outside the alphabet area.
     */
    fun hitTest(
        x: Float,
        y: Float,
        geometry: KeyboardGeometry,
        maxFallbackKeyUnits: Float = 1.25f,
    ): KeyBounds? {
        val candidates = geometry.swipeableKeys
        if (candidates.isEmpty()) return null

        var nearest: KeyBounds? = null
        var bestDistSq = Float.MAX_VALUE
        for (key in candidates) {
            if (key.contains(x, y)) return key
            val dx = x - key.centerX
            val dy = y - key.centerY
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                nearest = key
            }
        }
        val maxDist = geometry.keyUnitPx * maxFallbackKeyUnits
        return if (bestDistSq <= maxDist * maxDist) nearest else null
    }

    /**
     * Returns up to [maxCount] swipeable keys closest to `(x, y)` within [radiusInKeyUnits].
     * Always includes the single nearest key if one exists within `1.85` key units.
     */
    fun nearbySwipeableKeys(
        x: Float,
        y: Float,
        geometry: KeyboardGeometry,
        radiusInKeyUnits: Float,
        maxCount: Int = 4,
    ): List<KeyBounds> {
        val candidates = geometry.swipeableKeys
        if (candidates.isEmpty() || maxCount <= 0) return emptyList()

        val radiusPx = radiusInKeyUnits * geometry.keyUnitPx
        val radiusSq = radiusPx * radiusPx

        val within = ArrayList<Pair<KeyBounds, Float>>(8)
        var nearest: KeyBounds? = null
        var nearestDistSq = Float.MAX_VALUE

        for (key in candidates) {
            val dx = x - key.centerX
            val dy = y - key.centerY
            val distSq = dx * dx + dy * dy
            if (distSq < nearestDistSq) {
                nearestDistSq = distSq
                nearest = key
            }
            if (distSq <= radiusSq) {
                within.add(key to distSq)
            }
        }

        if (within.isEmpty()) {
            val fallbackPx = 1.85f * geometry.keyUnitPx
            return if (nearest != null && nearestDistSq <= fallbackPx * fallbackPx) {
                listOf(nearest)
            } else {
                emptyList()
            }
        }

        within.sortBy { it.second }
        return within.take(maxCount).map { it.first }
    }

    /**
     * Returns the Euclidean distance between `(x, y)` and a key's center in key-unit coordinates.
     */
    fun distanceInKeyUnits(x: Float, y: Float, key: KeyBounds, keyUnitPx: Float): Float {
        val dx = x - key.centerX
        val dy = y - key.centerY
        return sqrt(dx * dx + dy * dy) / keyUnitPx.coerceAtLeast(1f)
    }
}
