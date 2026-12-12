package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import com.callisto.keys.core.designsystem.KeyboardVisualTokens

/**
 * Minimal top strip reserved for future Callisto Keys toolbar features (Phase 2+),
 * showing subtle branding or a secure-field indicator in Phase 1.
 */
class KeyboardToolbarView(context: Context) : View(context) {

    private var tokens: KeyboardVisualTokens? = null
    private var isSensitiveField: Boolean = false

    private val density = resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            11f,
            resources.displayMetrics,
        )
        letterSpacing = 0.08f
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            invalidate()
        }
    }

    fun setSensitiveMode(sensitive: Boolean) {
        if (isSensitiveField != sensitive) {
            isSensitiveField = sensitive
            contentDescription = if (sensitive) {
                "Secure password input mode"
            } else {
                "Callisto Keys toolbar"
            }
            invalidate()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightDp = tokens?.toolbarHeightDp ?: 36f
        val desiredHeight = (heightDp * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val visualTokens = tokens ?: return
        val w = width.toFloat()
        val h = height.toFloat()

        bgPaint.color = visualTokens.toolbarBackgroundArgb
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        dividerPaint.color = visualTokens.toolbarDividerArgb
        dividerPaint.strokeWidth = 1f * density
        canvas.drawLine(0f, h - 0.5f * density, w, h - 0.5f * density, dividerPaint)

        val dotRadius = 3.5f * density
        val startX = 14f * density
        val centerY = h * 0.5f
        dotPaint.color = if (isSensitiveField) {
            visualTokens.secureBadgeArgb
        } else {
            visualTokens.accentArgb
        }
        canvas.drawCircle(startX + dotRadius, centerY, dotRadius, dotPaint)

        textPaint.color = visualTokens.secondaryTextArgb
        val label = if (isSensitiveField) {
            "CALLISTO · SECURE INPUT"
        } else {
            "CALLISTO KEYS"
        }
        val fm = textPaint.fontMetrics
        val baseline = centerY - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(label, startX + dotRadius * 2f + 8f * density, baseline, textPaint)
    }
}
