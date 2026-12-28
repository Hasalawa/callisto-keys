package com.callisto.keys.keyboard.presentation

import android.view.MotionEvent
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.event.KeyAction
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.gesture.KeyGestureHandler
import com.callisto.keys.keyboard.engine.layout.KeyDefinition
import com.callisto.keys.keyboard.swipe.domain.model.GesturePath
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs

/**
 * Coordinates multi-pointer touch tracking, coroutine-managed long-press/repeat timers,
 * popup drag selection, and Spacebar cursor control across [KeyboardGridView].
 */
class KeyboardTouchCoordinator(
    scope: CoroutineScope,
    private val density: Float,
    private val gridWidthProvider: () -> Int,
    private val gridHeightProvider: () -> Int,
    private val findTileAt: (x: Float, y: Float) -> KeyTileView?,
    private val popupIndexAt: (x: Float) -> Int,
    private val onFeedback: (KeyTileView, KeyAction) -> Unit,
    private val onEvent: (KeyboardEvent) -> Unit,
    private val onTapPreview: (label: String?, centerXNorm: Float, topNorm: Float) -> Unit = { _, _, _ -> },
    private val swipeController: SwipeGestureController? = null,
    private val onSwipeCompleted: (GesturePath, KeyboardGeometry) -> Unit = { _, _ -> },
    private val onSwipeCancelled: () -> Unit = {},
) {
    private var gestureHandler = KeyGestureHandler(scope)
    private val activePointers = LinkedHashMap<Int, ActivePointer>()

    private var config: KeyboardConfiguration = KeyboardConfiguration()
    private var popupPointerId: Int? = null
    private var popupSelectedIndex: Int = 0
    private var cursorControlPointerId: Int? = null

    private class ActivePointer(
        var tile: KeyTileView,
        var downX: Float,
        var lastX: Float,
        var longPressTriggered: Boolean = false,
        var cursorDragActive: Boolean = false,
    )

    fun attachScope(newScope: CoroutineScope) {
        gestureHandler.cancelAll()
        gestureHandler = KeyGestureHandler(newScope)
    }

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        config = configuration
    }

    fun onTouchEvent(event: MotionEvent): Boolean {
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN,
            -> handlePointerDown(event)

            MotionEvent.ACTION_MOVE -> handlePointerMove(event)

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP,
            -> handlePointerUp(event)

            MotionEvent.ACTION_CANCEL -> {
                cancelAllTouches()
                true
            }

            else -> false
        }
    }

    private fun handlePointerDown(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val pointerId = event.getPointerId(index)
        val x = event.getX(index)
        val y = event.getY(index)
        val tile = findTileAt(x, y) ?: return true

        // Flush any earlier non-repeatable pointer so fast two-thumb typing never drops keys.
        if (activePointers.isNotEmpty()) {
            swipeController?.cancel()
            val existingIds = activePointers.keys.toList()
            for (existingId in existingIds) {
                val existing = activePointers[existingId] ?: continue
                val existingKey = existing.tile.keyDefinition ?: continue
                if (!existingKey.isRepeatable && !existing.cursorDragActive && popupPointerId != existingId) {
                    finalizePointerCommit(existingId, event.eventTime)
                }
            }
        }

        tile.setKeyPressedState(true)
        val pointer = ActivePointer(tile = tile, downX = x, lastX = x)
        activePointers[pointerId] = pointer

        val key = tile.keyDefinition ?: return true
        when {
            key.isRepeatable -> {
                swipeController?.cancel()
                onFeedback(tile, key.primaryAction)
                onEvent(KeyboardEvent.KeyPress(key.primaryAction))
                gestureHandler.startRepeat(
                    initialDelayMs = config.repeatInitialDelayMs,
                    repeatIntervalMs = config.repeatIntervalMs,
                ) {
                    val active = activePointers[pointerId] ?: return@startRepeat false
                    if (active.tile.keyDefinition != key) return@startRepeat false
                    onFeedback(active.tile, key.primaryAction)
                    onEvent(KeyboardEvent.KeyRepeat(key))
                    true
                }
            }

            key.supportsCursorDrag || key.longPressOptions.isNotEmpty() || key.longPressAction != null -> {
                if (!key.supportsCursorDrag) {
                    swipeController?.onDown(pointerId, tile, x, y, event.eventTime)
                }
                showTapPreviewIfEligible(tile, key)
                scheduleLongPressForPointer(pointerId, key)
            }

            else -> {
                swipeController?.onDown(pointerId, tile, x, y, event.eventTime)
                showTapPreviewIfEligible(tile, key)
            }
        }
        return true
    }

    private fun showTapPreviewIfEligible(tile: KeyTileView, key: KeyDefinition) {
        if (config.keyPressPreviewEnabled &&
            !key.supportsCursorDrag &&
            !key.isRepeatable &&
            key.primaryLabel.isNotEmpty() &&
            key.primaryAction is KeyAction.CommitText
        ) {
            val gw = gridWidthProvider().toFloat().coerceAtLeast(1f)
            val gh = gridHeightProvider().toFloat().coerceAtLeast(1f)
            val cxNorm = ((tile.left + tile.right) * 0.5f) / gw
            val topNorm = tile.top.toFloat() / gh
            onTapPreview(key.primaryLabel, cxNorm, topNorm)
        }
    }

    private fun handlePointerMove(event: MotionEvent): Boolean {
        val cursorStepPx = (config.cursorSwipeStepDp * density).coerceAtLeast(10f)
        val dragActivationSlopPx = 18f * density

        for (i in 0 until event.pointerCount) {
            val pointerId = event.getPointerId(i)
            val pointer = activePointers[pointerId] ?: continue
            val x = event.getX(i)
            val y = event.getY(i)

            if (popupPointerId == pointerId) {
                val optionIdx = popupIndexAt(x)
                if (optionIdx != popupSelectedIndex) {
                    popupSelectedIndex = optionIdx
                    onEvent(KeyboardEvent.PopupOptionHover(optionIdx))
                }
                pointer.lastX = x
                continue
            }

            val key = pointer.tile.keyDefinition
            if (key?.supportsCursorDrag == true) {
                val totalDelta = abs(x - pointer.downX)
                if (!pointer.cursorDragActive && totalDelta >= dragActivationSlopPx) {
                    gestureHandler.cancelLongPress()
                    gestureHandler.resetCursorDrag()
                    pointer.cursorDragActive = true
                    cursorControlPointerId = pointerId
                    onEvent(KeyboardEvent.SpacebarCursorStart)
                }
                if (pointer.cursorDragActive) {
                    val delta = x - pointer.lastX
                    val steps = gestureHandler.accumulateCursorDrag(delta, cursorStepPx)
                    if (steps != 0) {
                        val direction = if (steps < 0) CursorDirection.LEFT else CursorDirection.RIGHT
                        onFeedback(pointer.tile, KeyAction.MoveCursor(direction))
                        onEvent(KeyboardEvent.SpacebarCursorMove(direction, abs(steps)))
                    }
                    pointer.lastX = x
                    continue
                }
            }

            if (pointer.longPressTriggered) {
                swipeController?.cancel()
                pointer.lastX = x
                continue
            }

            val swipeOutcome = swipeController?.onMove(pointerId, x, y, event.eventTime)
                ?: SwipeMoveOutcome.NotTracking
            if (swipeOutcome == SwipeMoveOutcome.SwipeJustActivated ||
                swipeOutcome == SwipeMoveOutcome.SwipeContinuing
            ) {
                if (swipeOutcome == SwipeMoveOutcome.SwipeJustActivated) {
                    gestureHandler.cancelLongPress()
                    onTapPreview(null, 0.5f, 0.5f)
                    pointer.tile.setKeyPressedState(false)
                }
                pointer.lastX = x
                continue
            }

            val newTile = findTileAt(x, y)
            if (newTile != null && newTile !== pointer.tile) {
                if (key?.isRepeatable == true) {
                    pointer.lastX = x
                    continue
                }
                gestureHandler.cancelLongPress()
                pointer.tile.setKeyPressedState(false)
                pointer.tile = newTile
                pointer.downX = x
                pointer.lastX = x
                newTile.setKeyPressedState(true)
                val newKey = newTile.keyDefinition
                if (newKey != null) {
                    showTapPreviewIfEligible(newTile, newKey)
                } else {
                    onTapPreview(null, 0.5f, 0.5f)
                }
                if (newKey != null && !newKey.isRepeatable &&
                    (newKey.supportsCursorDrag || newKey.longPressOptions.isNotEmpty() || newKey.longPressAction != null)
                ) {
                    scheduleLongPressForPointer(pointerId, newKey)
                }
            }
            pointer.lastX = x
        }
        return true
    }

    private fun handlePointerUp(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val pointerId = event.getPointerId(index)
        finalizePointerCommit(pointerId, event.eventTime, event.getX(index), event.getY(index))
        return true
    }

    private fun finalizePointerCommit(
        pointerId: Int,
        eventTimeMs: Long = 0L,
        upX: Float? = null,
        upY: Float? = null,
    ) {
        val pointer = activePointers.remove(pointerId) ?: return
        pointer.tile.setKeyPressedState(false)
        onTapPreview(null, 0.5f, 0.5f)

        val key = pointer.tile.keyDefinition
        if (key?.isRepeatable == true) {
            swipeController?.cancel()
            gestureHandler.cancelRepeat()
            onEvent(KeyboardEvent.CancelInteractions)
            return
        }

        gestureHandler.cancelLongPress()

        if (popupPointerId == pointerId) {
            swipeController?.cancel()
            popupPointerId = null
            onFeedback(pointer.tile, KeyAction.CommitPunctuation("."))
            onEvent(KeyboardEvent.PopupOptionCommit(popupSelectedIndex))
            return
        }

        if (cursorControlPointerId == pointerId || pointer.cursorDragActive) {
            swipeController?.cancel()
            cursorControlPointerId = null
            gestureHandler.resetCursorDrag()
            onEvent(KeyboardEvent.SpacebarCursorEnd)
            return
        }

        if (swipeController != null && upX != null && upY != null) {
            when (val swipeUp = swipeController.onUp(pointerId, upX, upY, eventTimeMs)) {
                is SwipeUpOutcome.Completed -> {
                    onFeedback(pointer.tile, KeyAction.InsertSpace)
                    onSwipeCompleted(swipeUp.path, swipeUp.geometry)
                    return
                }

                SwipeUpOutcome.InvalidOrCancelled -> {
                    onSwipeCancelled()
                    return
                }

                SwipeUpOutcome.NotSwiping -> Unit
            }
        } else {
            swipeController?.cancel()
        }

        if (!pointer.longPressTriggered && key != null) {
            onFeedback(pointer.tile, key.primaryAction)
            onEvent(KeyboardEvent.KeyPress(key.primaryAction))
        }
    }

    private fun scheduleLongPressForPointer(pointerId: Int, key: KeyDefinition) {
        gestureHandler.startLongPress(config.longPressDelayMs) {
            val current = activePointers[pointerId] ?: return@startLongPress
            if (current.tile.keyDefinition != key) return@startLongPress

            when {
                key.supportsCursorDrag -> {
                    current.cursorDragActive = true
                    current.longPressTriggered = true
                    cursorControlPointerId = pointerId
                    gestureHandler.resetCursorDrag()
                    onFeedback(current.tile, KeyAction.InsertSpace)
                    onEvent(KeyboardEvent.SpacebarCursorStart)
                }

                key.longPressOptions.isNotEmpty() -> {
                    onTapPreview(null, 0.5f, 0.5f)
                    val gw = gridWidthProvider().toFloat().coerceAtLeast(1f)
                    val gh = gridHeightProvider().toFloat().coerceAtLeast(1f)
                    val centerXNorm = ((current.tile.left + current.tile.right) * 0.5f) / gw
                    val topNorm = current.tile.top.toFloat() / gh
                    current.longPressTriggered = true
                    popupPointerId = pointerId
                    popupSelectedIndex = 0
                    onFeedback(current.tile, key.primaryAction)
                    onEvent(
                        KeyboardEvent.KeyLongPress(
                            key = key,
                            anchorCenterXNorm = centerXNorm,
                            anchorTopNorm = topNorm,
                        ),
                    )
                }

                key.longPressAction != null -> {
                    val longPressAction = key.longPressAction ?: return@startLongPress
                    current.longPressTriggered = true
                    current.tile.setKeyPressedState(false)
                    onFeedback(current.tile, longPressAction)
                    onEvent(KeyboardEvent.KeyLongPress(key = key))
                }
            }
        }
    }

    fun cancelAllTouches() {
        swipeController?.cancel()
        onSwipeCancelled()
        gestureHandler.cancelAll()
        popupPointerId = null
        cursorControlPointerId = null
        popupSelectedIndex = 0
        val values = activePointers.values.toList()
        activePointers.clear()
        for (pointer in values) {
            pointer.tile.setKeyPressedState(false)
        }
        onTapPreview(null, 0.5f, 0.5f)
        onEvent(KeyboardEvent.CancelInteractions)
    }
}
