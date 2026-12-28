package com.callisto.keys.keyboard.swipe.domain.recognizer

import com.callisto.keys.keyboard.swipe.domain.model.GesturePoint
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.acos
import kotlin.math.hypot

data class VisitedKeySequence(
    val keyIds: List<String>,
    val chars: List<String>,
)

/**
 * Extracts consecutive deduplicated key sequences and high-intent inflection points
 * (sharp direction turns and brief dwells) from a gesture trajectory.
 */
@Singleton
class KeyPathExtractor @Inject constructor(
    private val hitTester: KeyHitTester,
) {
    fun extractVisitedSequence(
        points: List<GesturePoint>,
        geometry: KeyboardGeometry,
    ): VisitedKeySequence {
        if (points.isEmpty()) return VisitedKeySequence(emptyList(), emptyList())
        val keyIds = ArrayList<String>(16)
        val chars = ArrayList<String>(16)
        var lastKeyId: String? = null
        for (point in points) {
            val hit = hitTester.hitTest(point.x, point.y, geometry) ?: continue
            if (hit.keyId != lastKeyId) {
                keyIds.add(hit.keyId)
                chars.add(hit.normalizedChar)
                lastKeyId = hit.keyId
            }
        }
        return VisitedKeySequence(keyIds = keyIds, chars = chars)
    }

    /**
     * Identifies keys where the user clearly paused or turned direction (> 38°),
     * always including the start and end keys.
     */
    fun extractInflectionChars(
        points: List<GesturePoint>,
        geometry: KeyboardGeometry,
        turnThresholdDeg: Float = 38f,
        dwellThresholdMs: Long = 55L,
    ): List<String> {
        if (points.isEmpty()) return emptyList()
        val result = ArrayList<String>(10)
        fun appendChar(point: GesturePoint) {
            val ch = hitTester.hitTest(point.x, point.y, geometry)?.normalizedChar ?: return
            if (result.lastOrNull() != ch) {
                result.add(ch)
            }
        }

        appendChar(points.first())
        val step = if (points.size >= 16) 2 else 1
        for (i in step until points.size - step) {
            val prev = points[i - step]
            val cur = points[i]
            val next = points[i + step]

            val dt = next.timestampMs - prev.timestampMs
            val v1x = cur.x - prev.x
            val v1y = cur.y - prev.y
            val v2x = next.x - cur.x
            val v2y = next.y - cur.y
            val mag1 = hypot(v1x, v1y)
            val mag2 = hypot(v2x, v2y)

            val isDwell = dt >= dwellThresholdMs && (mag1 + mag2) < geometry.keyUnitPx * 0.45f
            val isTurn = if (mag1 > 1.5f && mag2 > 1.5f) {
                val cosTheta = ((v1x * v2x + v1y * v2y) / (mag1 * mag2)).coerceIn(-1f, 1f)
                val angleDeg = Math.toDegrees(acos(cosTheta.toDouble())).toFloat()
                angleDeg >= turnThresholdDeg
            } else {
                false
            }
            if (isDwell || isTurn) {
                appendChar(cur)
            }
        }
        appendChar(points.last())
        return result
    }
}
