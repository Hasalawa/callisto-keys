package com.callisto.keys.keyboard.swipe

import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.keyboard.swipe.domain.model.GesturePoint
import com.callisto.keys.keyboard.swipe.domain.model.SwipeRejectionReason
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureRecognitionResult
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureTracker
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyPathExtractor
import com.callisto.keys.keyboard.swipe.domain.recognizer.SwipeGestureRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeGestureRecognitionTest {

    private val hitTester = KeyHitTester()
    private val normalizer = GestureNormalizer()
    private val keyPathExtractor = KeyPathExtractor(hitTester)
    private val recognizer = SwipeGestureRecognizer(normalizer, keyPathExtractor)

    @Test
    fun tapAndShortJitterDoNotActivateSwipe() {
        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val tracker = GestureTracker(hitTester)
        val hKey = geometry.boundsByNormalizedChar.getValue("h")

        tracker.start(hKey.centerX, hKey.centerY, 0L, geometry, config)
        val move = tracker.addPoint(hKey.centerX + 8f, hKey.centerY + 6f, 20L, config, density = 2.625f)
        assertFalse(move.isSwipeActive)
        val snapshot = tracker.finish(hKey.centerX + 10f, hKey.centerY + 6f, 55L, config, density = 2.625f)
        assertNull(snapshot)
    }

    @Test
    fun continuousSwipeActivatesAndProducesNormalizedPath() {
        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val tracker = GestureTracker(hitTester)
        val points = SwipeTestGeometries.synthesizeSwipe(geometry, listOf("h", "e", "l", "o"))

        val first = points.first()
        assertTrue(tracker.start(first.x, first.y, first.timestampMs, geometry, config).accepted)
        var activated = false
        for (pt in points.drop(1).dropLast(1)) {
            val u = tracker.addPoint(pt.x, pt.y, pt.timestampMs, config, density = 2.625f)
            if (u.isSwipeActive) activated = true
        }
        assertTrue(activated)
        val last = points.last()
        val snapshot = tracker.finish(last.x, last.y, last.timestampMs, config, density = 2.625f)
        assertNotNull(snapshot)

        val recognized = recognizer.recognize(snapshot!!.points, geometry, config, density = 2.625f)
        assertTrue(recognized is GestureRecognitionResult.Valid)
        val path = (recognized as GestureRecognitionResult.Valid).path
        assertEquals(config.resampleCount, path.resampledPoints.size)
        assertEquals(config.resampleCount, path.shapeSignature.size)
        assertTrue(path.visitedChars.contains("h"))
        assertTrue(path.visitedChars.contains("o"))
    }

    @Test
    fun actionCancelClearsTrackerStateSafely() {
        val geometry = SwipeTestGeometries.qwerty()
        val config = SwipeTestGeometries.defaultConfig()
        val tracker = GestureTracker(hitTester)
        val points = SwipeTestGeometries.synthesizeSwipe(geometry, listOf("a", "n", "d"))

        tracker.start(points.first().x, points.first().y, 0L, geometry, config)
        tracker.addPoint(points[4].x, points[4].y, 60L, config, density = 2.625f)
        tracker.cancel()
        assertFalse(tracker.isActive)
        assertFalse(tracker.isSwipeMode)
        assertNull(tracker.finish(points.last().x, points.last().y, 120L, config, density = 2.625f))
    }

    @Test
    fun duplicateRemovalAndSmoothingReduceJitterWhileKeepingEndpoints() {
        val raw = listOf(
            GesturePoint(10f, 10f, 0L),
            GesturePoint(10.5f, 10.5f, 5L),
            GesturePoint(11f, 10.5f, 10L),
            GesturePoint(60f, 35f, 40L),
            GesturePoint(110f, 10f, 80L),
            GesturePoint(160f, 40f, 120L),
        )
        val deduped = normalizer.removeDuplicates(raw, minDeltaPx = 4f)
        assertEquals(4, deduped.size)
        val smoothed = normalizer.smooth(deduped, SwipeSmoothingLevel.HIGH)
        assertEquals(deduped.first().x, smoothed.first().x, 0.01f)
        assertEquals(deduped.last().x, smoothed.last().x, 0.01f)
        assertTrue(smoothed[1].y < deduped[1].y)
    }

    @Test
    fun rejectsTooShortOrTooLongGesturesAndAdaptsToDynamicGeometry() {
        val geometry = SwipeTestGeometries.qwerty(width = 720f, height = 480f)
        val config = SwipeTestGeometries.defaultConfig()
        val shortPts = listOf(
            GesturePoint(100f, 80f, 0L),
            GesturePoint(120f, 80f, 30L),
        )
        val shortRes = recognizer.recognize(shortPts, geometry, config, density = 2.0f)
        assertEquals(GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_SHORT), shortRes)

        val slowPts = listOf(
            GesturePoint(50f, 80f, 0L),
            GesturePoint(500f, 80f, 6_000L),
        )
        val slowRes = recognizer.recognize(slowPts, geometry, config, density = 2.0f)
        assertEquals(GestureRecognitionResult.Invalid(SwipeRejectionReason.TOO_LONG_DURATION), slowRes)

        val hit = hitTester.hitTest(geometry.boundsByNormalizedChar.getValue("q").centerX, 20f, geometry)
        assertEquals("q", hit?.normalizedChar)
    }
}
