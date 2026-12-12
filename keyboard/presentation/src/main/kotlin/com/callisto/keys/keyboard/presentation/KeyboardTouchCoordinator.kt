package com.callisto.keys.keyboard.presentation

import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import com.callisto.keys.keyboard.engine.KeyAction
import com.callisto.keys.keyboard.engine.KeyDefinition
import com.callisto.keys.keyboard.engine.KeyboardConfiguration

/**
 * Coordinates multi-pointer touch tracking, long-press detection, and key repeat
 * across a [KeyboardGridView]. Overlapping two-thumb taps immediately commit the
 * previously held non-repeatable key when a second finger lands.
 */
class KeyboardTouchCoordinator(
    private val findTileAt: (x: Float, y: Float) -> KeyTileView?,
    private val onKeyCommit: (KeyTileView, KeyAction) -> Unit,
    private val onKeyLongPress: (KeyTileView, KeyDefinition) -> Boolean,
    private val onKeyRepeat: (KeyTileView, KeyDefinition) -> Boolean,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val activePointers = LinkedHashMap<Int, ActivePointer>()

    private var config: KeyboardConfiguration = KeyboardConfiguration()

    private class ActivePointer(
        var tile: KeyTileView,
        var longPressTriggered: Boolean = false,
        var longPressRunnable: Runnable? = null,
        var repeatRunnable: Runnable? = null,
    )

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
        val tile = findTileAt(event.getX(index), event.getY(index)) ?: return true

        // Flush any earlier non-repeatable pointer so fast two-thumb typing never drops or reorders keys.
        if (activePointers.isNotEmpty()) {
            val existingIds = activePointers.keys.toList()
            for (existingId in existingIds) {
                val existing = activePointers[existingId] ?: continue
                val existingKey = existing.tile.keyDefinition ?: continue
                if (!existingKey.isRepeatable) {
                    finalizePointerCommit(existingId)
                }
            }
        }

        tile.setKeyPressedState(true)
        val pointer = ActivePointer(tile = tile)
        activePointers[pointerId] = pointer

        val key = tile.keyDefinition
        if (key != null) {
            if (key.isRepeatable) {
                onKeyCommit(tile, key.primaryAction)
                scheduleRepeat(pointerId, pointer, key)
            } else if (key.longPressAction != null) {
                scheduleLongPress(pointerId, pointer, key)
            }
        }
        return true
    }

    private fun handlePointerMove(event: MotionEvent): Boolean {
        for (i in 0 until event.pointerCount) {
            val pointerId = event.getPointerId(i)
            val pointer = activePointers[pointerId] ?: continue
            if (pointer.longPressTriggered) continue

            val newTile = findTileAt(event.getX(i), event.getY(i))
            if (newTile != null && newTile !== pointer.tile) {
                val oldKey = pointer.tile.keyDefinition
                if (oldKey?.isRepeatable == true) {
                    // Do not slide out of an active repeating backspace into another letter.
                    continue
                }
                cancelPointerTimers(pointer)
                pointer.tile.setKeyPressedState(false)
                pointer.tile = newTile
                newTile.setKeyPressedState(true)
                val newKey = newTile.keyDefinition
                if (newKey != null && !newKey.isRepeatable && newKey.longPressAction != null) {
                    scheduleLongPress(pointerId, pointer, newKey)
                }
            }
        }
        return true
    }

    private fun handlePointerUp(event: MotionEvent): Boolean {
        val index = event.actionIndex
        val pointerId = event.getPointerId(index)
        finalizePointerCommit(pointerId)
        return true
    }

    private fun finalizePointerCommit(pointerId: Int) {
        val pointer = activePointers.remove(pointerId) ?: return
        cancelPointerTimers(pointer)
        pointer.tile.setKeyPressedState(false)

        val key = pointer.tile.keyDefinition ?: return
        if (!pointer.longPressTriggered && !key.isRepeatable) {
            onKeyCommit(pointer.tile, key.primaryAction)
        }
    }

    private fun scheduleLongPress(
        pointerId: Int,
        pointer: ActivePointer,
        key: KeyDefinition,
    ) {
        val runnable = Runnable {
            val current = activePointers[pointerId] ?: return@Runnable
            if (current.tile.keyDefinition == key) {
                val consumed = onKeyLongPress(current.tile, key)
                if (consumed) {
                    current.longPressTriggered = true
                    current.tile.setKeyPressedState(false)
                }
            }
        }
        pointer.longPressRunnable = runnable
        mainHandler.postDelayed(runnable, config.longPressDelayMs)
    }

    private fun scheduleRepeat(
        pointerId: Int,
        pointer: ActivePointer,
        key: KeyDefinition,
    ) {
        val repeatTask = object : Runnable {
            override fun run() {
                val current = activePointers[pointerId] ?: return
                if (onKeyRepeat(current.tile, key)) {
                    mainHandler.postDelayed(this, config.repeatIntervalMs)
                }
            }
        }
        pointer.repeatRunnable = repeatTask
        mainHandler.postDelayed(repeatTask, config.repeatInitialDelayMs)
    }

    private fun cancelPointerTimers(pointer: ActivePointer) {
        pointer.longPressRunnable?.let { mainHandler.removeCallbacks(it) }
        pointer.repeatRunnable?.let { mainHandler.removeCallbacks(it) }
        pointer.longPressRunnable = null
        pointer.repeatRunnable = null
    }

    fun cancelAllTouches() {
        val values = activePointers.values.toList()
        activePointers.clear()
        for (pointer in values) {
            cancelPointerTimers(pointer)
            pointer.tile.setKeyPressedState(false)
        }
    }
}
