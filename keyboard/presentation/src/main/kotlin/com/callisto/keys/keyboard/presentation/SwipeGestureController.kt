package com.callisto.keys.keyboard.presentation

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureNormalizer
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureRecognitionResult
import com.callisto.keys.keyboard.swipe.domain.recognizer.GestureTracker
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyHitTester
import com.callisto.keys.keyboard.swipe.domain.recognizer.KeyPathExtractor
import com.callisto.keys.keyboard.swipe.domain.recognizer.SwipeGestureRecognizer

sealed interface SwipeMoveOutcome {
    data object NotTracking : SwipeMoveOutcome
    data object TrackingPending : SwipeMoveOutcome
    data object SwipeJustActivated : SwipeMoveOutcome
    data object SwipeContinuing : SwipeMoveOutcome
}

sealed interface SwipeUpOutcome {
    data object NotSwiping : SwipeUpOutcome
    data object InvalidOrCancelled : SwipeUpOutcome
    data class Completed(val path: GesturePath, val geometry: KeyboardGeometry) : SwipeUpOutcome
}

/**
 * Presentation-layer controller coordinating [GestureTracker], [SwipeGestureRecognizer],
 * visited key highlighting, and [GestureTrailOverlayView] updates.
 *
 * Ensures swipe gestures never interfere with normal taps, multi-pointer typing,
 * sensitive fields, non-alphabet modes, or active overlay panels.
 */
class SwipeGestureController(
    private val density: Float,
    private val onTrailStart: (Float, Float) -> Unit,
    private val onTrailPoint: (Float, Float) -> Unit,
    private val onTrailFinish: () -> Unit,
    private val onTrailClear: () -> Unit,
    private val findTileById: (String) -> KeyTileView?,
) {
    private val hitTester = KeyHitTester()
    private val normalizer = GestureNormalizer()
    private val keyPathExtractor = KeyPathExtractor(hitTester)
    private val tracker = GestureTracker(hitTester)
    private val recognizer = SwipeGestureRecognizer(normalizer, keyPathExtractor)

    private var swipeConfig: SwipeConfiguration = SwipeConfiguration()
    private var currentGeometry: KeyboardGeometry = KeyboardGeometry.Empty
    private var sensitiveField: Boolean = false
    private var blockedByOverlayOrVoice: Boolean = false
    private var trackedPointerId: Int? = null
    private var downX: Float = 0f
    private var downY: Float = 0f
    private val highlightedTiles = LinkedHashSet<KeyTileView>(16)

    val isSwipeActive: Boolean
        get() = tracker.isSwipeMode

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        swipeConfig = SwipeConfiguration.fromKeyboardConfiguration(configuration)
        if (!swipeConfig.enabled) {
            cancel()
        }
    }

    fun updateGeometry(geometry: KeyboardGeometry) {
        currentGeometry = geometry
    }

    fun updateGuards(sensitive: Boolean, blockedByOverlayOrVoice: Boolean) {
        this.sensitiveField = sensitive
        this.blockedByOverlayOrVoice = blockedByOverlayOrVoice
        if (sensitive || blockedByOverlayOrVoice) {
            cancel()
        }
    }

    private fun isEligible(): Boolean {
        if (!swipeConfig.enabled || sensitiveField || blockedByOverlayOrVoice) return false
        if (currentGeometry.mode != KeyboardMode.ALPHABET) return false
        if (currentGeometry.swipeableKeys.isEmpty()) return false
        return when (currentGeometry.languageMode) {
            LanguageMode.ENGLISH -> swipeConfig.englishEnabled
            LanguageMode.SINHALA_PHONETIC,
            LanguageMode.SINHALA_DIRECT,
            -> swipeConfig.sinhalaExperimentalEnabled
        }
    }

    fun onDown(
        pointerId: Int,
        tile: KeyTileView,
        x: Float,
        y: Float,
        timestampMs: Long,
    ) {
        cancel()
        if (!isEligible()) return
        val key = tile.keyDefinition ?: return
        if (key.isRepeatable || key.supportsCursorDrag) return
        val result = tracker.start(x, y, timestampMs, currentGeometry, swipeConfig)
        if (result.accepted) {
            trackedPointerId = pointerId
            downX = x
            downY = y
        }
    }

    fun onMove(
        pointerId: Int,
        x: Float,
        y: Float,
        timestampMs: Long,
    ): SwipeMoveOutcome {
        if (trackedPointerId != pointerId || !tracker.isActive) {
            return SwipeMoveOutcome.NotTracking
        }
        if (!isEligible()) {
            cancel()
            return SwipeMoveOutcome.NotTracking
        }

        val update = tracker.addPoint(x, y, timestampMs, swipeConfig, density)
        return when {
            update.justActivated -> {
                if (swipeConfig.trailEnabled) {
                    onTrailStart(downX, downY)
                    onTrailPoint(x, y)
                }
                update.currentKeyId?.let(::highlightTileById)
                SwipeMoveOutcome.SwipeJustActivated
            }

            update.isSwipeActive -> {
                if (swipeConfig.trailEnabled) {
                    onTrailPoint(x, y)
                }
                update.currentKeyId?.let(::highlightTileById)
                SwipeMoveOutcome.SwipeContinuing
            }

            else -> SwipeMoveOutcome.TrackingPending
        }
    }

    fun onUp(
        pointerId: Int,
        x: Float,
        y: Float,
        timestampMs: Long,
    ): SwipeUpOutcome {
        if (trackedPointerId != pointerId) {
            return SwipeUpOutcome.NotSwiping
        }
        val wasSwiping = tracker.isSwipeMode
        val snapshot = tracker.finish(x, y, timestampMs, swipeConfig, density)
        trackedPointerId = null
        clearHighlights()

        if (!wasSwiping) {
            return SwipeUpOutcome.NotSwiping
        }

        if (swipeConfig.trailEnabled) {
            onTrailPoint(x, y)
            onTrailFinish()
        } else {
            onTrailClear()
        }

        if (snapshot == null || !isEligible()) {
            return SwipeUpOutcome.InvalidOrCancelled
        }

        return when (val recognized = recognizer.recognize(snapshot.points, snapshot.geometry, swipeConfig, density)) {
            is GestureRecognitionResult.Valid -> SwipeUpOutcome.Completed(recognized.path, snapshot.geometry)
            is GestureRecognitionResult.Invalid -> SwipeUpOutcome.InvalidOrCancelled
        }
    }

    fun cancel() {
        trackedPointerId = null
        tracker.cancel()
        clearHighlights()
        onTrailClear()
    }

    private fun highlightTileById(keyId: String) {
        val tile = findTileById(keyId) ?: return
        if (highlightedTiles.add(tile)) {
            tile.setSwipeHighlighted(true)
        }
    }

    private fun clearHighlights() {
        if (highlightedTiles.isEmpty()) return
        for (tile in highlightedTiles) {
            tile.setSwipeHighlighted(false)
        }
        highlightedTiles.clear()
    }
}
