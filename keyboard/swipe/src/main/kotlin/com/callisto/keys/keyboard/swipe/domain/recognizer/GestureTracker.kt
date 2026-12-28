package com.callisto.keys.keyboard.swipe.domain.recognizer

import com.callisto.keys.keyboard.swipe.domain.model.GesturePoint
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import kotlin.math.hypot

data class GestureTrackUpdate(
    val accepted: Boolean,
    val isSwipeActive: Boolean,
    val justActivated: Boolean,
    val currentKeyId: String?,
    val distinctKeyCount: Int,
    val totalDistancePx: Float,
)

data class RawGestureSnapshot(
    val points: List<GesturePoint>,
    val geometry: KeyboardGeometry,
    val totalDistancePx: Float,
    val durationMs: Long,
    val distinctKeyCount: Int,
)

/**
 * Per-gesture stateful finger tracker owned by the presentation controller (never global state).
 * Bounds memory usage and separates cheap movement sampling from expensive word decoding.
 */
class GestureTracker(
    private val hitTester: KeyHitTester = KeyHitTester(),
) {
    private val points = ArrayList<GesturePoint>(64)
    private val visitedKeyIds = LinkedHashSet<String>(16)

    private var activeGeometry: KeyboardGeometry? = null
    private var totalDistancePx: Float = 0f
    private var isTracking: Boolean = false
    private var swipeActivated: Boolean = false
    private var lastKeyId: String? = null

    val isActive: Boolean get() = isTracking
    val isSwipeMode: Boolean get() = swipeActivated

    fun start(
        x: Float,
        y: Float,
        timestampMs: Long,
        geometry: KeyboardGeometry,
        config: SwipeConfiguration,
    ): GestureTrackUpdate {
        cancel()
        if (!config.enabled || geometry.swipeableKeys.isEmpty()) {
            return GestureTrackUpdate(false, false, false, null, 0, 0f)
        }
        val startKey = hitTester.hitTest(x, y, geometry, maxFallbackKeyUnits = 0.85f)
            ?: return GestureTrackUpdate(false, false, false, null, 0, 0f)

        activeGeometry = geometry
        isTracking = true
        swipeActivated = false
        totalDistancePx = 0f
        points.add(GesturePoint(x, y, timestampMs))
        visitedKeyIds.add(startKey.keyId)
        lastKeyId = startKey.keyId
        return GestureTrackUpdate(
            accepted = true,
            isSwipeActive = false,
            justActivated = false,
            currentKeyId = startKey.keyId,
            distinctKeyCount = visitedKeyIds.size,
            totalDistancePx = 0f,
        )
    }

    fun addPoint(
        x: Float,
        y: Float,
        timestampMs: Long,
        config: SwipeConfiguration,
        density: Float,
    ): GestureTrackUpdate {
        val geometry = activeGeometry
        if (!isTracking || geometry == null || points.isEmpty()) {
            return GestureTrackUpdate(false, false, false, null, 0, 0f)
        }

        val last = points.last()
        val delta = hypot(x - last.x, y - last.y)
        val minStepPx = (2.0f * density.coerceAtLeast(0.75f))
        if (delta < minStepPx && (timestampMs - last.timestampMs) < 16L) {
            return GestureTrackUpdate(false, swipeActivated, false, lastKeyId, visitedKeyIds.size, totalDistancePx)
        }

        totalDistancePx += delta
        if (points.size < config.maxRawPoints) {
            points.add(GesturePoint(x, y, timestampMs))
        } else {
            // Keep memory bounded while preserving start and latest trajectory.
            val keepIndex = points.lastIndex
            points[keepIndex] = GesturePoint(x, y, timestampMs)
        }

        val hit = hitTester.hitTest(x, y, geometry, maxFallbackKeyUnits = 1.25f)
        if (hit != null) {
            visitedKeyIds.add(hit.keyId)
            lastKeyId = hit.keyId
        }

        val wasActive = swipeActivated
        if (!swipeActivated) {
            val minDistancePx = config.effectiveMinDistancePx(density)
            if (totalDistancePx >= minDistancePx && visitedKeyIds.size >= 2) {
                swipeActivated = true
            }
        }

        return GestureTrackUpdate(
            accepted = true,
            isSwipeActive = swipeActivated,
            justActivated = swipeActivated && !wasActive,
            currentKeyId = lastKeyId,
            distinctKeyCount = visitedKeyIds.size,
            totalDistancePx = totalDistancePx,
        )
    }

    fun finish(
        x: Float,
        y: Float,
        timestampMs: Long,
        config: SwipeConfiguration,
        density: Float,
    ): RawGestureSnapshot? {
        val geometry = activeGeometry
        if (!isTracking || geometry == null || points.isEmpty()) {
            cancel()
            return null
        }

        val last = points.last()
        val delta = hypot(x - last.x, y - last.y)
        if (delta >= 1f) {
            totalDistancePx += delta
            if (points.size < config.maxRawPoints) {
                points.add(GesturePoint(x, y, timestampMs))
            } else {
                points[points.lastIndex] = GesturePoint(x, y, timestampMs)
            }
            val hit = hitTester.hitTest(x, y, geometry, maxFallbackKeyUnits = 1.25f)
            if (hit != null) {
                visitedKeyIds.add(hit.keyId)
            }
        }

        val durationMs = (points.last().timestampMs - points.first().timestampMs).coerceAtLeast(0L)
        val minDistancePx = config.effectiveMinDistancePx(density)
        val snapshot = if (swipeActivated && totalDistancePx >= minDistancePx && visitedKeyIds.size >= 2) {
            RawGestureSnapshot(
                points = points.toList(),
                geometry = geometry,
                totalDistancePx = totalDistancePx,
                durationMs = durationMs,
                distinctKeyCount = visitedKeyIds.size,
            )
        } else {
            null
        }
        cancel()
        return snapshot
    }

    fun cancel() {
        points.clear()
        visitedKeyIds.clear()
        activeGeometry = null
        totalDistancePx = 0f
        isTracking = false
        swipeActivated = false
        lastKeyId = null
    }
}
