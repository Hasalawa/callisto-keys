package com.callisto.keys.keyboard.swipe.domain.recognizer

import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.keyboard.swipe.domain.model.GesturePoint
import com.callisto.keys.keyboard.swipe.domain.model.NormalizedPoint
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot

/**
 * Pure-Kotlin path preprocessing utilities: deduplication, smoothing, arc-length resampling,
 * and translation/scale shape normalization.
 */
@Singleton
class GestureNormalizer @Inject constructor() {

    fun removeDuplicates(
        points: List<GesturePoint>,
        minDeltaPx: Float = 2.5f,
    ): List<GesturePoint> {
        if (points.size <= 2) return points
        val minDistSq = minDeltaPx * minDeltaPx
        val result = ArrayList<GesturePoint>(points.size)
        result.add(points.first())
        for (i in 1 until points.lastIndex) {
            val prev = result.last()
            val cur = points[i]
            val dx = cur.x - prev.x
            val dy = cur.y - prev.y
            if (dx * dx + dy * dy >= minDistSq) {
                result.add(cur)
            }
        }
        val last = points.last()
        val prev = result.last()
        val dx = last.x - prev.x
        val dy = last.y - prev.y
        if (dx * dx + dy * dy >= 0.25f) {
            result.add(last)
        }
        return result
    }

    fun smooth(
        points: List<GesturePoint>,
        level: SwipeSmoothingLevel,
    ): List<GesturePoint> {
        val passes = level.passes.coerceIn(0, 3)
        if (passes == 0 || points.size < 3) return points

        var current = points
        repeat(passes) {
            val next = ArrayList<GesturePoint>(current.size)
            next.add(current.first())
            for (i in 1 until current.lastIndex) {
                val p = current[i - 1]
                val c = current[i]
                val n = current[i + 1]
                next.add(
                    GesturePoint(
                        x = p.x * 0.22f + c.x * 0.56f + n.x * 0.22f,
                        y = p.y * 0.22f + c.y * 0.56f + n.y * 0.22f,
                        timestampMs = c.timestampMs,
                    ),
                )
            }
            next.add(current.last())
            current = next
        }
        return current
    }

    /**
     * Resamples a polyline to exactly [targetCount] uniformly spaced points by arc length.
     */
    fun resample(
        points: List<NormalizedPoint>,
        targetCount: Int = 24,
    ): List<NormalizedPoint> {
        if (points.isEmpty() || targetCount <= 0) return emptyList()
        if (points.size == 1 || targetCount == 1) {
            return List(targetCount) { points.first() }
        }

        val cumDist = FloatArray(points.size)
        var total = 0f
        for (i in 1 until points.size) {
            val dx = points[i].x - points[i - 1].x
            val dy = points[i].y - points[i - 1].y
            total += hypot(dx, dy)
            cumDist[i] = total
        }

        if (total <= 1e-4f) {
            return List(targetCount) { points.first() }
        }

        val result = ArrayList<NormalizedPoint>(targetCount)
        result.add(points.first())
        val step = total / (targetCount - 1)
        var segIdx = 0

        for (k in 1 until targetCount - 1) {
            val targetDist = step * k
            while (segIdx < points.size - 2 && cumDist[segIdx + 1] < targetDist) {
                segIdx++
            }
            val segStart = cumDist[segIdx]
            val segEnd = cumDist[segIdx + 1]
            val segLen = segEnd - segStart
            val t = if (segLen > 1e-5f) ((targetDist - segStart) / segLen).coerceIn(0f, 1f) else 0f
            val a = points[segIdx]
            val b = points[segIdx + 1]
            result.add(
                NormalizedPoint(
                    x = a.x + (b.x - a.x) * t,
                    y = a.y + (b.y - a.y) * t,
                ),
            )
        }
        result.add(points.last())
        return result
    }

    /**
     * Centers points on their centroid and normalizes by max bounding dimension for
     * translation- and scale-invariant shape comparison.
     */
    fun normalizeShape(points: List<NormalizedPoint>): List<NormalizedPoint> {
        if (points.isEmpty()) return emptyList()
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var sumX = 0f
        var sumY = 0f
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
            sumX += p.x
            sumY += p.y
        }
        val cx = sumX / points.size
        val cy = sumY / points.size
        val span = maxOf(maxX - minX, maxY - minY)
        if (span <= 1e-4f) {
            return List(points.size) { NormalizedPoint(0f, 0f) }
        }
        val inv = 1f / span
        return points.map { NormalizedPoint((it.x - cx) * inv, (it.y - cy) * inv) }
    }

    fun computeTotalDistance(points: List<GesturePoint>): Float {
        if (points.size < 2) return 0f
        var total = 0f
        for (i in 1 until points.size) {
            total += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        return total
    }
}
