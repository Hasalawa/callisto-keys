package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.content.res.Configuration
import android.view.MotionEvent
import android.view.ViewGroup
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.layout.KeyboardLayout
import kotlinx.coroutines.CoroutineScope

/**
 * Responsive [ViewGroup] laying out [KeyTileView] rows proportional to key weights,
 * adapting to portrait height presets, landscape caps, and screen densities.
 */
class KeyboardGridView(
    context: Context,
    coroutineScope: CoroutineScope,
    popupIndexAt: (x: Float) -> Int,
) : ViewGroup(context) {

    var onKeyboardEvent: ((KeyboardEvent) -> Unit)? = null
    var onTapPreviewChanged: ((label: String?, centerXNorm: Float, topNorm: Float) -> Unit)? = null
    var onKeyVisualEffect: ((centerXInGrid: Float, centerYInGrid: Float) -> Unit)? = null

    private val iconRenderer = KeyboardIconRenderer()
    private val feedbackController = KeyboardFeedbackController(context)
    private val density = resources.displayMetrics.density
    private var sensitiveField: Boolean = false

    private val touchCoordinator = KeyboardTouchCoordinator(
        scope = coroutineScope,
        density = density,
        gridWidthProvider = { width },
        gridHeightProvider = { height },
        findTileAt = ::findTileAt,
        popupIndexAt = popupIndexAt,
        onFeedback = { tile, action ->
            feedbackController.performFeedback(tile, action)
            if (!sensitiveField && (configuration.fallingFlowersEnabled || configuration.fallingHeartsEnabled)) {
                onKeyVisualEffect?.invoke(
                    (tile.left + tile.right) * 0.5f,
                    (tile.top + tile.bottom) * 0.5f,
                )
            }
        },
        onEvent = { event -> onKeyboardEvent?.invoke(event) },
        onTapPreview = { label, cx, top ->
            if (label != null && !sensitiveField) {
                onTapPreviewChanged?.invoke(label, cx, top)
            } else {
                onTapPreviewChanged?.invoke(null, cx, top)
            }
        },
    )

    private var layoutModel: KeyboardLayout? = null
    private var tokens: KeyboardVisualTokens? = null
    private var configuration: KeyboardConfiguration = KeyboardConfiguration()
    private val rowTiles = mutableListOf<List<KeyTileView>>()
    private val tilePool = mutableListOf<KeyTileView>()
    private val cachedRowWidths = mutableListOf<List<Int>>()

    fun attachScope(scope: CoroutineScope) {
        touchCoordinator.attachScope(scope)
    }

    fun setSensitiveField(sensitive: Boolean) {
        sensitiveField = sensitive
        if (sensitive) {
            onTapPreviewChanged?.invoke(null, 0.5f, 0.5f)
        }
    }

    fun updateConfiguration(newConfig: KeyboardConfiguration) {
        if (configuration != newConfig) {
            val layoutMetricsChanged = configuration.effectiveHeightDp != newConfig.effectiveHeightDp ||
                configuration.keySizePreset != newConfig.keySizePreset ||
                configuration.keySpacingPreset != newConfig.keySpacingPreset ||
                configuration.keyboardWidthPercent != newConfig.keyboardWidthPercent
            configuration = newConfig
            feedbackController.updateConfiguration(newConfig)
            touchCoordinator.updateConfiguration(newConfig)
            if (layoutMetricsChanged) {
                requestLayout()
            }
        }
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            val spacingChanged = tokens?.keyHorizontalGapDp != visualTokens.keyHorizontalGapDp ||
                tokens?.keyVerticalGapDp != visualTokens.keyVerticalGapDp
            tokens = visualTokens
            // Background rendering is handled uniformly by CallistoKeyboardView's KeyboardBackgroundRenderer.
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            rebindTiles()
            if (spacingChanged) {
                requestLayout()
            } else {
                invalidate()
            }
        }
    }

    fun renderLayout(newLayout: KeyboardLayout) {
        if (layoutModel === newLayout || layoutModel == newLayout) return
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
            for (k in oldRow.keys.indices) {
                if (oldRow.keys[k].weight != newRow.keys[k].weight) return true
            }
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
                    onKeyboardEvent?.invoke(KeyboardEvent.KeyPress(clickedKey.primaryAction))
                }
                tile.onAccessibilityLongClickListener = { clickedKey ->
                    val handled = clickedKey.longPressAction != null || clickedKey.longPressOptions.isNotEmpty()
                    if (handled) {
                        feedbackController.performFeedback(tile, clickedKey.longPressAction ?: clickedKey.primaryAction)
                        val gw = width.toFloat().coerceAtLeast(1f)
                        val gh = height.toFloat().coerceAtLeast(1f)
                        onKeyboardEvent?.invoke(
                            KeyboardEvent.KeyLongPress(
                                key = clickedKey,
                                anchorCenterXNorm = ((tile.left + tile.right) * 0.5f) / gw,
                                anchorTopNorm = tile.top.toFloat() / gh,
                            ),
                        )
                    }
                    handled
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
        val effectiveWidth = ((width * (configuration.keyboardWidthPercent / 100f)).toInt())
            .coerceIn(1, width.coerceAtLeast(1))
        val visualTokens = tokens
        val configuredHeightPx = (configuration.effectiveHeightDp * configuration.keySizePreset.scaleFactor * density)
            .toInt()
            .coerceIn((170f * density).toInt(), (336f * density).toInt())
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

        cachedRowWidths.clear()
        for (r in layout.rows.indices) {
            val row = layout.rows[r]
            val tiles = rowTiles.getOrNull(r) ?: continue
            val widths = row.computeKeyWidthsPx(
                containerWidthPx = effectiveWidth,
                sidePaddingPx = sidePaddingPx,
                horizontalGapPx = hGapPx,
            )
            cachedRowWidths.add(widths)

            for (c in widths.indices) {
                val tile = tiles.getOrNull(c) ?: continue
                tile.measure(
                    MeasureSpec.makeMeasureSpec(widths[c], MeasureSpec.EXACTLY),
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
        val effectiveWidth = ((width * (configuration.keyboardWidthPercent / 100f)).toInt())
            .coerceIn(1, width.coerceAtLeast(1))
        val centeredLeftOffset = (width - effectiveWidth) / 2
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
            val insetPx = (effectiveWidth * row.horizontalInsetRatio).toInt()
            var currentLeft = centeredLeftOffset + sidePaddingPx + insetPx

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
