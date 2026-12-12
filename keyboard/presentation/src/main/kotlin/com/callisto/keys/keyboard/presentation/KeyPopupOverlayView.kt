package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.layout.PopupOption
import com.callisto.keys.keyboard.engine.state.KeyboardInteractionState

/**
 * Lightweight floating popup overlay rendering both:
 * 1) Brief single-character tap preview bubbles when pressing character keys.
 * 2) Multi-option horizontal strip during long-press drag selection.
 */
class KeyPopupOverlayView(context: Context) : View(context) {

    private var tokens: KeyboardVisualTokens? = null
    private var options: List<PopupOption> = emptyList()
    private var highlightedIndex: Int = 0
    private var anchorCenterXNorm: Float = 0.5f
    private var anchorTopNorm: Float = 0.5f

    private var tapPreviewLabel: String? = null
    private var tapPreviewCenterXNorm: Float = 0.5f
    private var tapPreviewTopNorm: Float = 0.5f
    private var lastRenderedInteraction: KeyboardInteractionState? = null

    val isShowingPopup: Boolean
        get() = visibility == VISIBLE && (options.isNotEmpty() || tapPreviewLabel != null)

    private val density = resources.displayMetrics.density
    private val containerRect = RectF()
    private val itemRect = RectF()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val activeItemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = CallistoTypefaces.primaryMedium
        letterSpacing = 0f
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            18f,
            resources.displayMetrics,
        )
    }

    init {
        visibility = INVISIBLE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            invalidate()
        }
    }

    fun showTapPreview(label: String, centerXNorm: Float, topNorm: Float) {
        if (options.isNotEmpty() || label.isEmpty()) return
        if (
            tapPreviewLabel == label &&
            tapPreviewCenterXNorm == centerXNorm &&
            tapPreviewTopNorm == topNorm &&
            visibility == VISIBLE
        ) {
            return
        }
        tapPreviewLabel = label
        tapPreviewCenterXNorm = centerXNorm.coerceIn(0.05f, 0.95f)
        tapPreviewTopNorm = topNorm.coerceIn(0f, 1f)
        if (visibility != VISIBLE) visibility = VISIBLE
        updateContainerBounds()
        invalidate()
    }

    fun hideTapPreview() {
        if (tapPreviewLabel == null) return
        tapPreviewLabel = null
        if (options.isEmpty() && visibility != INVISIBLE) {
            // Toggle INVISIBLE instead of GONE so hiding the popup never requests an IME window relayout.
            visibility = INVISIBLE
        } else {
            invalidate()
        }
    }

    fun render(interaction: KeyboardInteractionState) {
        if (lastRenderedInteraction == interaction &&
            !(interaction.popupOptions.isEmpty() && tapPreviewLabel != null && visibility == VISIBLE)
        ) {
            return
        }
        lastRenderedInteraction = interaction
        val hadPopup = options.isNotEmpty()
        options = interaction.popupOptions
        highlightedIndex = interaction.highlightedPopupIndex
        anchorCenterXNorm = interaction.popupAnchorCenterXNorm
        anchorTopNorm = interaction.popupAnchorTopNorm
        if (options.isNotEmpty()) {
            tapPreviewLabel = null
        }

        if (options.isEmpty() && tapPreviewLabel == null) {
            if (hadPopup || visibility != INVISIBLE) {
                visibility = INVISIBLE
            }
        } else {
            if (visibility != VISIBLE) {
                visibility = VISIBLE
            }
            updateContainerBounds()
            invalidate()
        }
    }

    /**
     * Resolves an X screen coordinate within this overlay into a popup option index.
     */
    fun optionIndexAt(x: Float): Int {
        if (options.isEmpty()) return 0
        val width = containerRect.width().coerceAtLeast(1f)
        val relative = ((x - containerRect.left) / width).coerceIn(0f, 0.999f)
        return (relative * options.size).toInt().coerceIn(0, options.lastIndex)
    }

    private fun updateContainerBounds() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val preview = tapPreviewLabel
        when {
            options.isNotEmpty() -> {
                val itemWidth = 38f * density
                val itemHeight = 44f * density
                val pad = 5f * density
                val totalWidth = (options.size * itemWidth + pad * 2f).coerceAtMost(w - 16f * density)
                val totalHeight = itemHeight + pad * 2f
                val anchorX = w * anchorCenterXNorm
                val left = (anchorX - totalWidth * 0.5f)
                    .coerceIn(8f * density, (w - totalWidth - 8f * density).coerceAtLeast(8f * density))
                val anchorY = h * anchorTopNorm
                val top = (anchorY - totalHeight - 6f * density).coerceAtLeast(4f * density)
                containerRect.set(left, top, left + totalWidth, top + totalHeight)
            }

            preview != null -> {
                val bubbleW = 46f * density
                val bubbleH = 52f * density
                val anchorX = w * tapPreviewCenterXNorm
                val left = (anchorX - bubbleW * 0.5f)
                    .coerceIn(6f * density, (w - bubbleW - 6f * density).coerceAtLeast(6f * density))
                val anchorY = h * tapPreviewTopNorm
                val top = (anchorY - bubbleH - 4f * density).coerceAtLeast(2f * density)
                containerRect.set(left, top, left + bubbleW, top + bubbleH)
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateContainerBounds()
    }

    override fun onDraw(canvas: Canvas) {
        val visualTokens = tokens ?: return
        if (options.isEmpty() && tapPreviewLabel == null) return
        if (containerRect.isEmpty) updateContainerBounds()

        val outerRadius = 12f * density
        bgPaint.color = visualTokens.toolbarBackgroundArgb
        canvas.drawRoundRect(containerRect, outerRadius, outerRadius, bgPaint)

        borderPaint.color = if (options.isNotEmpty()) visualTokens.accentArgb else visualTokens.keyStrokeArgb
        canvas.drawRoundRect(containerRect, outerRadius, outerRadius, borderPaint)

        if (options.isNotEmpty()) {
            val pad = 5f * density
            val innerWidth = ((containerRect.width() - pad * 2f) / options.size).coerceAtLeast(1f)
            val innerTop = containerRect.top + pad
            val innerBottom = containerRect.bottom - pad
            val itemRadius = 8f * density

            for (i in options.indices) {
                val left = containerRect.left + pad + i * innerWidth
                itemRect.set(left, innerTop, left + innerWidth, innerBottom)

                val selected = i == highlightedIndex
                if (selected) {
                    activeItemPaint.color = visualTokens.accentArgb
                    canvas.drawRoundRect(itemRect, itemRadius, itemRadius, activeItemPaint)
                }

                textPaint.color = if (selected) 0xFFFFFFFF.toInt() else visualTokens.primaryTextArgb
                val fm = textPaint.fontMetrics
                val baseline = itemRect.centerY() - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(options[i].label, itemRect.centerX(), baseline, textPaint)
            }
        } else {
            val label = tapPreviewLabel ?: return
            textPaint.color = visualTokens.primaryTextArgb
            val fm = textPaint.fontMetrics
            val baseline = containerRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(label, containerRect.centerX(), baseline, textPaint)
        }
    }
}
