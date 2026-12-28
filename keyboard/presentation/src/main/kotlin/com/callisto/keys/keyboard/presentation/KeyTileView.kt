package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import android.widget.Button
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.layout.KeyDefinition
import com.callisto.keys.keyboard.engine.layout.KeyVisualStyle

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
    var onAccessibilityLongClickListener: ((KeyDefinition) -> Boolean)? = null

    private var tokens: KeyboardVisualTokens? = null
    private var isKeyPressed: Boolean = false
    private var isSwipeHighlighted: Boolean = false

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
    private val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = CallistoTypefaces.primaryMedium
        letterSpacing = 0f
    }
    private val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
        typeface = CallistoTypefaces.secondaryRegular
        letterSpacing = 0f
    }

    init {
        isClickable = true
        isLongClickable = true
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setOnClickListener {
            keyDefinition?.let { key -> onAccessibilityClickListener?.invoke(key) }
        }
        setOnLongClickListener {
            keyDefinition?.let { key -> onAccessibilityLongClickListener?.invoke(key) } ?: false
        }

        ViewCompat.setAccessibilityDelegate(
            this,
            object : AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfoCompat,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                    val stateDesc = keyDefinition?.accessibilityStateDescription
                    if (stateDesc != null) {
                        info.stateDescription = stateDesc
                    }
                    val key = keyDefinition
                    if (key != null && (key.longPressAction != null || key.longPressOptions.isNotEmpty())) {
                        info.isLongClickable = true
                    }
                }
            },
        )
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

    fun setSwipeHighlighted(highlighted: Boolean) {
        if (isSwipeHighlighted != highlighted) {
            isSwipeHighlighted = highlighted
            invalidate()
        }
    }

    private fun updatePaintMetrics(visualTokens: KeyboardVisualTokens, key: KeyDefinition) {
        val textSp = when {
            key.visualStyle == KeyVisualStyle.SPACEBAR -> 12f
            key.visualStyle != KeyVisualStyle.STANDARD -> visualTokens.functionalLabelSp
            key.primaryLabel.all { it.code < 128 } && key.primaryLabel.length > 1 -> visualTokens.functionalLabelSp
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

        val shadowDepth = visualTokens.keyShadowDepthDp * density
        val maxCorner = minOf(w, h) * 0.45f
        val cornerRadius = (visualTokens.keyCornerRadiusDp * density).coerceIn(0f, maxCorner)
        val pressInsetY = if (isKeyPressed) 1.0f * density else 0f

        if (shadowDepth > 0.15f) {
            shadowRect.set(0f, shadowDepth, w, h)
            shadowPaint.color = visualTokens.keyShadowArgb
            canvas.drawRoundRect(shadowRect, cornerRadius, cornerRadius, shadowPaint)
            faceRect.set(0f, pressInsetY, w, (h - shadowDepth + pressInsetY * 0.5f).coerceAtLeast(1f))
        } else {
            faceRect.set(0f, pressInsetY, w, h)
        }

        val highlightActive = isKeyPressed || isSwipeHighlighted
        facePaint.color = resolveFaceColor(key.visualStyle, visualTokens, isKeyPressed, isSwipeHighlighted)
        canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, facePaint)

        strokePaint.color = if (highlightActive) visualTokens.accentArgb else visualTokens.keyStrokeArgb
        canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, strokePaint)

        if (highlightActive && key.visualStyle != KeyVisualStyle.ACCENT_ACTION) {
            accentBarPaint.color = visualTokens.accentArgb
            val barH = 2.2f * density
            val barMargin = cornerRadius * 0.7f
            canvas.drawRoundRect(
                faceRect.left + barMargin,
                faceRect.top + 1.5f * density,
                faceRect.right - barMargin,
                faceRect.top + 1.5f * density + barH,
                barH * 0.5f,
                barH * 0.5f,
                accentBarPaint,
            )
        }

        val centerX = faceRect.centerX()
        val centerY = faceRect.centerY()
        val contentColor = resolveContentColor(key.visualStyle, visualTokens)

        val secondary = key.secondaryLabel
        if (!secondary.isNullOrEmpty()) {
            secondaryTextPaint.color = visualTokens.secondaryTextArgb
            val marginEnd = 6f * density
            val marginTop = faceRect.top + 4f * density - secondaryTextPaint.fontMetrics.ascent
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
        swipeHighlighted: Boolean,
    ): Int {
        if (pressed) {
            return if (style == KeyVisualStyle.ACCENT_ACTION) {
                visualTokens.accentPressedArgb
            } else {
                visualTokens.pressedKeyArgb
            }
        }
        val base = when (style) {
            KeyVisualStyle.STANDARD -> visualTokens.standardKeyArgb
            KeyVisualStyle.FUNCTIONAL -> visualTokens.functionalKeyArgb
            KeyVisualStyle.SPACEBAR -> visualTokens.spacebarKeyArgb
            KeyVisualStyle.ACCENT_ACTION -> visualTokens.accentArgb
        }
        return if (swipeHighlighted && style != KeyVisualStyle.ACCENT_ACTION) {
            blendColor(base, visualTokens.accentArgb, 0.24f)
        } else {
            base
        }
    }

    private fun blendColor(base: Int, accent: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val a = android.graphics.Color.alpha(base)
        val r = (android.graphics.Color.red(base) * inv + android.graphics.Color.red(accent) * ratio).toInt().coerceIn(0, 255)
        val g = (android.graphics.Color.green(base) * inv + android.graphics.Color.green(accent) * ratio).toInt().coerceIn(0, 255)
        val b = (android.graphics.Color.blue(base) * inv + android.graphics.Color.blue(accent) * ratio).toInt().coerceIn(0, 255)
        return android.graphics.Color.argb(a, r, g, b)
    }

    private fun resolveContentColor(
        style: KeyVisualStyle,
        visualTokens: KeyboardVisualTokens,
    ): Int = when (style) {
        KeyVisualStyle.ACCENT_ACTION -> 0xFFFFFFFF.toInt()
        KeyVisualStyle.FUNCTIONAL -> visualTokens.specialKeyTextArgb
        else -> visualTokens.primaryTextArgb
    }
}
