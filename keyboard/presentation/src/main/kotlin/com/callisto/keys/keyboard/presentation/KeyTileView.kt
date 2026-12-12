package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.KeyDefinition
import com.callisto.keys.keyboard.engine.KeyVisualStyle

/**
 * Lightweight custom [View] representing a single virtual keycap.
 * All [Paint] and [RectF] objects are pre-allocated to keep drawing allocation-free.
 */
class KeyTileView(
    context: Context,
    private val iconRenderer: KeyboardIconRenderer = KeyboardIconRenderer(),
) : View(context) {

    var keyDefinition: KeyDefinition? = null
        private set

    var onAccessibilityClickListener: ((KeyDefinition) -> Unit)? = null

    private var tokens: KeyboardVisualTokens? = null
    private var isKeyPressed: Boolean = false

    private val density = resources.displayMetrics.density
    private val shadowRect = RectF()
    private val faceRect = RectF()

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    init {
        isClickable = true
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setOnClickListener {
            keyDefinition?.let { key -> onAccessibilityClickListener?.invoke(key) }
        }
    }

    fun bind(key: KeyDefinition, visualTokens: KeyboardVisualTokens) {
        val changed = keyDefinition != key || tokens != visualTokens
        keyDefinition = key
        tokens = visualTokens
        if (contentDescription != key.accessibilityLabel) {
            contentDescription = key.accessibilityLabel
        }
        if (changed) {
            updatePaintMetrics(visualTokens, key)
            invalidate()
        }
    }

    fun setKeyPressedState(pressed: Boolean) {
        if (isKeyPressed != pressed) {
            isKeyPressed = pressed
            invalidate()
        }
    }

    private fun updatePaintMetrics(visualTokens: KeyboardVisualTokens, key: KeyDefinition) {
        val textSp = when {
            key.visualStyle == KeyVisualStyle.SPACEBAR -> 12f
            key.visualStyle != KeyVisualStyle.STANDARD -> visualTokens.functionalLabelSp
            key.primaryLabel.length > 1 -> visualTokens.functionalLabelSp
            else -> visualTokens.primaryLabelSp
        }
        primaryTextPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            textSp,
            resources.displayMetrics,
        )
        secondaryTextPaint.textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            visualTokens.secondaryHintSp,
            resources.displayMetrics,
        )
    }

    override fun onDraw(canvas: Canvas) {
        val key = keyDefinition ?: return
        val visualTokens = tokens ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cornerRadius = visualTokens.keyCornerRadiusDp * density
        val shadowDepth = visualTokens.keyShadowDepthDp * density

        shadowRect.set(0f, shadowDepth, w, h)
        faceRect.set(0f, 0f, w, (h - shadowDepth).coerceAtLeast(1f))

        shadowPaint.color = visualTokens.keyShadowArgb
        canvas.drawRoundRect(shadowRect, cornerRadius, cornerRadius, shadowPaint)

        facePaint.color = resolveFaceColor(key.visualStyle, visualTokens, isKeyPressed)
        canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, facePaint)

        strokePaint.color = visualTokens.keyStrokeArgb
        canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, strokePaint)

        val centerX = faceRect.centerX()
        val centerY = faceRect.centerY()
        val contentColor = resolveContentColor(key.visualStyle, visualTokens)

        val secondary = key.secondaryLabel
        if (!secondary.isNullOrEmpty()) {
            secondaryTextPaint.color = visualTokens.secondaryTextArgb
            val marginEnd = 6f * density
            val marginTop = 4f * density - secondaryTextPaint.fontMetrics.ascent
            canvas.drawText(secondary, faceRect.right - marginEnd, marginTop, secondaryTextPaint)
        }

        val icon = key.icon
        if (icon != null && key.primaryLabel.isEmpty()) {
            val iconSize = (minOf(faceRect.width(), faceRect.height()) * 0.44f).coerceAtMost(20f * density)
            iconRenderer.drawIcon(
                canvas = canvas,
                icon = icon,
                centerX = centerX,
                centerY = centerY,
                iconSize = iconSize,
                colorArgb = contentColor,
                strokeWidthPx = 1.9f * density,
            )
        } else if (key.primaryLabel.isNotEmpty()) {
            primaryTextPaint.color = if (key.visualStyle == KeyVisualStyle.SPACEBAR) {
                visualTokens.secondaryTextArgb
            } else {
                contentColor
            }
            val fm = primaryTextPaint.fontMetrics
            val baseline = centerY - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(key.primaryLabel, centerX, baseline, primaryTextPaint)
        }
    }

    private fun resolveFaceColor(
        style: KeyVisualStyle,
        visualTokens: KeyboardVisualTokens,
        pressed: Boolean,
    ): Int {
        if (pressed) {
            return if (style == KeyVisualStyle.ACCENT_ACTION) {
                visualTokens.accentPressedArgb
            } else {
                visualTokens.pressedKeyArgb
            }
        }
        return when (style) {
            KeyVisualStyle.STANDARD -> visualTokens.standardKeyArgb
            KeyVisualStyle.FUNCTIONAL -> visualTokens.functionalKeyArgb
            KeyVisualStyle.SPACEBAR -> visualTokens.spacebarKeyArgb
            KeyVisualStyle.ACCENT_ACTION -> visualTokens.accentArgb
        }
    }

    private fun resolveContentColor(
        style: KeyVisualStyle,
        visualTokens: KeyboardVisualTokens,
    ): Int = when (style) {
        KeyVisualStyle.ACCENT_ACTION -> 0xFFFFFFFF.toInt()
        else -> visualTokens.primaryTextArgb
    }
}
