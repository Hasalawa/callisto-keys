package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.content.res.Configuration
import android.view.MotionEvent
import android.view.ViewGroup
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.KeyAction
import com.callisto.keys.keyboard.engine.KeyDefinition
import com.callisto.keys.keyboard.engine.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.KeyboardLayout

/**
 * Responsive [ViewGroup] laying out [KeyTileView] rows proportional to key weights,
 * respecting user height presets in portrait and capping height in landscape.
 */
class KeyboardGridView(
    context: Context,
) : ViewGroup(context) {

    var onKeyAction: ((KeyAction) -> Unit)? = null
    var onKeyLongPress: ((KeyDefinition) -> Boolean)? = null
    var onKeyRepeat: ((KeyDefinition) -> Boolean)? = null

    private val iconRenderer = KeyboardIconRenderer()
    private val feedbackController = KeyboardFeedbackController(context)
    private val touchCoordinator = KeyboardTouchCoordinator(
        findTileAt = ::findTileAt,
        onKeyCommit = { tile, action ->
            feedbackController.performFeedback(tile, action)
            onKeyAction?.invoke(action)
        },
        onKeyLongPress = { tile, key ->
            val consumed = onKeyLongPress?.invoke(key) == true
            if (consumed) {
                feedbackController.performFeedback(tile, key.longPressAction ?: key.primaryAction)
            }
            consumed
        },
        onKeyRepeat = { tile, key ->
            val repeated = onKeyRepeat?.invoke(key) == true
            if (repeated) {
                feedbackController.performFeedback(tile, key.primaryAction)
            }
            repeated
        },
    )

    private var layoutModel: KeyboardLayout? = null
    private var tokens: KeyboardVisualTokens? = null
    private var configuration: KeyboardConfiguration = KeyboardConfiguration()
    private val rowTiles = mutableListOf<List<KeyTileView>>()
    private val tilePool = mutableListOf<KeyTileView>()

    private val density = resources.displayMetrics.density

    fun updateConfiguration(newConfig: KeyboardConfiguration) {
        if (configuration != newConfig) {
            val heightChanged = configuration.heightPreset != newConfig.heightPreset
            configuration = newConfig
            feedbackController.updateConfiguration(newConfig)
            touchCoordinator.updateConfiguration(newConfig)
            if (heightChanged) {
                requestLayout()
            }
        }
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            setBackgroundColor(visualTokens.keyboardBackgroundArgb)
            rebindTiles()
            invalidate()
        }
    }

    fun renderLayout(newLayout: KeyboardLayout) {
        val structureChanged = hasStructureChanged(layoutModel, newLayout)
        layoutModel = newLayout
        if (structureChanged) {
            rebuildTileHierarchy(newLayout)
        } else {
            rebindTiles()
        }
    }

    fun cancelActiveTouches() {
        touchCoordinator.cancelAllTouches()
    }

    override fun onDetachedFromWindow() {
        cancelActiveTouches()
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return touchCoordinator.onTouchEvent(event)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        return true
    }

    private fun hasStructureChanged(previous: KeyboardLayout?, next: KeyboardLayout): Boolean {
        if (previous == null) return true
        if (previous.rows.size != next.rows.size) return true
        for (i in previous.rows.indices) {
            val oldRow = previous.rows[i]
            val newRow = next.rows[i]
            if (oldRow.keys.size != newRow.keys.size) return true
            if (oldRow.horizontalInsetRatio != newRow.horizontalInsetRatio) return true
        }
        return false
    }

    private fun rebuildTileHierarchy(layout: KeyboardLayout) {
        touchCoordinator.cancelAllTouches()
        for (row in rowTiles) {
            for (tile in row) {
                tilePool.add(tile)
            }
        }
        rowTiles.clear()
        removeAllViews()

        val visualTokens = tokens
        for (row in layout.rows) {
            val rowList = ArrayList<KeyTileView>(row.keys.size)
            for (key in row.keys) {
                val tile = if (tilePool.isNotEmpty()) {
                    tilePool.removeAt(tilePool.lastIndex)
                } else {
                    KeyTileView(context, iconRenderer)
                }
                tile.onAccessibilityClickListener = { clickedKey ->
                    feedbackController.performFeedback(tile, clickedKey.primaryAction)
                    onKeyAction?.invoke(clickedKey.primaryAction)
                }
                if (visualTokens != null) {
                    tile.bind(key, visualTokens)
                }
                rowList.add(tile)
                addView(tile)
            }
            rowTiles.add(rowList)
        }
        requestLayout()
    }

    private fun rebindTiles() {
        val layout = layoutModel ?: return
        val visualTokens = tokens ?: return
        for (r in layout.rows.indices) {
            val keys = layout.rows[r].keys
            val views = rowTiles.getOrNull(r) ?: continue
            for (c in keys.indices) {
                views.getOrNull(c)?.bind(keys[c], visualTokens)
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val visualTokens = tokens
        val configuredHeightPx = (configuration.heightPreset.keyboardBodyHeightDp * density).toInt()
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val maxLandscapeHeight = (resources.displayMetrics.heightPixels * 0.44f).toInt()
        val targetHeight = if (isLandscape) {
            minOf(configuredHeightPx, maxLandscapeHeight)
        } else {
            configuredHeightPx
        }
        val measuredHeight = resolveSize(targetHeight, heightMeasureSpec)

        val layout = layoutModel
        if (layout == null || layout.rows.isEmpty() || visualTokens == null) {
            setMeasuredDimension(width, measuredHeight)
            return
        }

        val sidePaddingPx = (6f * density).toInt()
        val topPaddingPx = (8f * density).toInt()
        val bottomPaddingPx = (8f * density).toInt()
        val hGapPx = (visualTokens.keyHorizontalGapDp * density).toInt()
        val vGapPx = (visualTokens.keyVerticalGapDp * density).toInt()

        val rowCount = layout.rows.size
        val availableHeight = (measuredHeight - topPaddingPx - bottomPaddingPx - vGapPx * (rowCount - 1)).coerceAtLeast(rowCount)
        val rowHeight = availableHeight / rowCount

        for (r in layout.rows.indices) {
            val row = layout.rows[r]
            val tiles = rowTiles.getOrNull(r) ?: continue
            val insetPx = (width * row.horizontalInsetRatio).toInt()
            val rowWidth = (width - sidePaddingPx * 2 - insetPx * 2).coerceAtLeast(1)
            val totalGap = hGapPx * (row.keys.size - 1).coerceAtLeast(0)
            val usableRowWidth = (rowWidth - totalGap).coerceAtLeast(row.keys.size)
            val totalWeight = row.keys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)

            for (c in row.keys.indices) {
                val tile = tiles.getOrNull(c) ?: continue
                val keyWeight = row.keys[c].weight
                val tileWidth = ((usableRowWidth * (keyWeight / totalWeight))).toInt().coerceAtLeast(1)
                tile.measure(
                    MeasureSpec.makeMeasureSpec(tileWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(rowHeight, MeasureSpec.EXACTLY),
                )
            }
        }

        setMeasuredDimension(width, measuredHeight)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val layout = layoutModel ?: return
        val visualTokens = tokens ?: return
        if (layout.rows.isEmpty()) return

        val width = r - l
        val height = b - t
        val sidePaddingPx = (6f * density).toInt()
        val topPaddingPx = (8f * density).toInt()
        val bottomPaddingPx = (8f * density).toInt()
        val hGapPx = (visualTokens.keyHorizontalGapDp * density).toInt()
        val vGapPx = (visualTokens.keyVerticalGapDp * density).toInt()

        val rowCount = layout.rows.size
        val availableHeight = (height - topPaddingPx - bottomPaddingPx - vGapPx * (rowCount - 1)).coerceAtLeast(rowCount)
        val rowHeight = availableHeight / rowCount

        var currentTop = topPaddingPx
        for (rowIndex in layout.rows.indices) {
            val row = layout.rows[rowIndex]
            val tiles = rowTiles.getOrNull(rowIndex) ?: continue
            val insetPx = (width * row.horizontalInsetRatio).toInt()
            var currentLeft = sidePaddingPx + insetPx

            for (colIndex in tiles.indices) {
                val tile = tiles[colIndex]
                val w = tile.measuredWidth
                val h = tile.measuredHeight
                tile.layout(currentLeft, currentTop, currentLeft + w, currentTop + h)
                currentLeft += w + hGapPx
            }
            currentTop += rowHeight + vGapPx
        }
    }

    private fun findTileAt(x: Float, y: Float): KeyTileView? {
        var nearest: KeyTileView? = null
        var bestDistanceSq = Float.MAX_VALUE
        for (row in rowTiles) {
            for (tile in row) {
                if (x >= tile.left && x <= tile.right && y >= tile.top && y <= tile.bottom) {
                    return tile
                }
                val cx = (tile.left + tile.right) * 0.5f
                val cy = (tile.top + tile.bottom) * 0.5f
                val dx = x - cx
                val dy = y - cy
                val distSq = dx * dx + dy * dy
                if (distSq < bestDistanceSq) {
                    bestDistanceSq = distSq
                    nearest = tile
                }
            }
        }
        return nearest
    }
}
