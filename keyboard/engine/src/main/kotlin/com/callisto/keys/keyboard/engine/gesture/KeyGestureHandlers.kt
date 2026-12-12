package com.callisto.keys.keyboard.engine.gesture

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lifecycle-safe coroutine scheduler for single-shot key long-press triggers.
 */
class LongPressHandler(
    private val scope: CoroutineScope,
) {
    private var activeJob: Job? = null

    fun schedule(delayMs: Long, onTrigger: () -> Unit) {
        cancel()
        activeJob = scope.launch {
            delay(delayMs)
            if (isActive) {
                onTrigger()
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
    }

    val isScheduled: Boolean
        get() = activeJob?.isActive == true
}

/**
 * Lifecycle-safe coroutine scheduler for continuous key repeat (e.g., Backspace deletion).
 * Guarantees immediate termination on release, cancellation, or scope destruction.
 */
class RepeatHandler(
    private val scope: CoroutineScope,
) {
    private var repeatJob: Job? = null

    fun start(
        initialDelayMs: Long,
        repeatIntervalMs: Long,
        onRepeat: () -> Boolean,
    ) {
        cancel()
        repeatJob = scope.launch {
            delay(initialDelayMs)
            while (isActive) {
                val shouldContinue = onRepeat()
                if (!shouldContinue) break
                delay(repeatIntervalMs)
            }
        }
    }

    fun cancel() {
        repeatJob?.cancel()
        repeatJob = null
    }

    val isRepeating: Boolean
        get() = repeatJob?.isActive == true
}

/**
 * Coordinates lifecycle-safe long-press, repeat, and Spacebar cursor-drag accumulation.
 */
class KeyGestureHandler(
    scope: CoroutineScope,
) {
    private val longPressHandler = LongPressHandler(scope)
    private val repeatHandler = RepeatHandler(scope)
    private var accumulatedCursorDeltaPx: Float = 0f

    fun startLongPress(delayMs: Long, onTrigger: () -> Unit) {
        longPressHandler.schedule(delayMs, onTrigger)
    }

    fun cancelLongPress() {
        longPressHandler.cancel()
    }

    fun startRepeat(
        initialDelayMs: Long,
        repeatIntervalMs: Long,
        onRepeat: () -> Boolean,
    ) {
        repeatHandler.start(initialDelayMs, repeatIntervalMs, onRepeat)
    }

    fun cancelRepeat() {
        repeatHandler.cancel()
    }

    fun resetCursorDrag() {
        accumulatedCursorDeltaPx = 0f
    }

    /**
     * Accumulates horizontal pointer delta and returns signed cursor steps
     * (negative = left, positive = right) once threshold [stepPx] is crossed.
     */
    fun accumulateCursorDrag(deltaXPx: Float, stepPx: Float): Int {
        if (stepPx <= 0f) return 0
        accumulatedCursorDeltaPx += deltaXPx
        val steps = (accumulatedCursorDeltaPx / stepPx).toInt()
        if (steps != 0) {
            accumulatedCursorDeltaPx -= steps * stepPx
        }
        return steps
    }

    fun cancelAll() {
        longPressHandler.cancel()
        repeatHandler.cancel()
        accumulatedCursorDeltaPx = 0f
    }

    val hasActiveLongPress: Boolean
        get() = longPressHandler.isScheduled

    val isRepeating: Boolean
        get() = repeatHandler.isRepeating
}
