package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.layout.KeyIcon

/**
 * Top strip housing the Callisto status indicator and accessible cursor navigation controls.
 */
class KeyboardToolbarView(context: Context) : LinearLayout(context) {

    var onCursorMoveClick: ((CursorDirection) -> Unit)? = null

    private val iconRenderer = KeyboardIconRenderer()
    private val statusLabelView = ToolbarStatusView(context)
    private val cursorLeftButton = ToolbarCursorButton(context, KeyIcon.CURSOR_LEFT, "Move cursor left", iconRenderer)
    private val cursorRightButton = ToolbarCursorButton(context, KeyIcon.CURSOR_RIGHT, "Move cursor right", iconRenderer)

    private var tokens: KeyboardVisualTokens? = null
    private var hapticEnabled: Boolean = true
    private val density = resources.displayMetrics.density
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        orientation = HORIZONTAL
        setWillNotDraw(false)

        addView(
            statusLabelView,
            LayoutParams(0, LayoutParams.MATCH_PARENT, 1f),
        )

        val buttonWidth = (44f * density).toInt()
        cursorLeftButton.setOnClickListener {
            if (hapticEnabled) it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onCursorMoveClick?.invoke(CursorDirection.LEFT)
        }
        cursorRightButton.setOnClickListener {
            if (hapticEnabled) it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            onCursorMoveClick?.invoke(CursorDirection.RIGHT)
        }

        addView(cursorLeftButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
        addView(cursorRightButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            setBackgroundColor(visualTokens.toolbarBackgroundArgb)
            statusLabelView.applyTokens(visualTokens)
            cursorLeftButton.applyTokens(visualTokens)
            cursorRightButton.applyTokens(visualTokens)
            invalidate()
        }
    }

    fun setModeIndicator(sensitive: Boolean, cursorControlActive: Boolean) {
        statusLabelView.setState(sensitive = sensitive, cursorControlActive = cursorControlActive)
        val desc = when {
            cursorControlActive -> "Cursor control mode active"
            sensitive -> "Secure password input mode"
            else -> "Callisto Keys toolbar"
        }
        if (contentDescription != desc) {
            contentDescription = desc
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightDp = tokens?.toolbarHeightDp ?: 36f
        val desiredHeight = (heightDp * density).toInt()
        val exactHeightSpec = MeasureSpec.makeMeasureSpec(desiredHeight, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, exactHeightSpec)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val visualTokens = tokens ?: return
        dividerPaint.color = visualTokens.toolbarDividerArgb
        dividerPaint.strokeWidth = 1f * density
        val h = height.toFloat()
        canvas.drawLine(0f, h - 0.5f * density, width.toFloat(), h - 0.5f * density, dividerPaint)
    }

    private class ToolbarStatusView(context: Context) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var isSensitive: Boolean = false
        private var isCursorControl: Boolean = false

        private val density = resources.displayMetrics.density
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = CallistoTypefaces.primaryMedium
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                11f,
                resources.displayMetrics,
            )
            letterSpacing = 0.08f
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setState(sensitive: Boolean, cursorControlActive: Boolean) {
            if (isSensitive != sensitive || isCursorControl != cursorControlActive) {
                isSensitive = sensitive
                isCursorControl = cursorControlActive
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val h = height.toFloat()
            val dotRadius = 3.5f * density
            val startX = 14f * density
            val centerY = h * 0.5f

            dotPaint.color = when {
                isCursorControl -> visualTokens.accentArgb
                isSensitive -> visualTokens.secureBadgeArgb
                else -> visualTokens.accentArgb
            }
            canvas.drawCircle(startX + dotRadius, centerY, dotRadius, dotPaint)

            textPaint.color = if (isCursorControl) {
                visualTokens.primaryTextArgb
            } else {
                visualTokens.secondaryTextArgb
            }

            val label = when {
                isCursorControl -> "CURSOR · SLIDE SPACEBAR"
                isSensitive -> "CALLISTO · SECURE INPUT"
                else -> "CALLISTO KEYS"
            }
            val fm = textPaint.fontMetrics
            val baseline = centerY - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(label, startX + dotRadius * 2f + 8f * density, baseline, textPaint)
        }
    }

    private class ToolbarCursorButton(
        context: Context,
        private val icon: KeyIcon,
        accessibilityLabel: String,
        private val iconRenderer: KeyboardIconRenderer,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pillRect = RectF()

        init {
            isClickable = true
            isFocusable = false
            contentDescription = accessibilityLabel
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            ViewCompat.setAccessibilityDelegate(
                this,
                object : AccessibilityDelegateCompat() {
                    override fun onInitializeAccessibilityNodeInfo(
                        host: View,
                        info: AccessibilityNodeInfoCompat,
                    ) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = Button::class.java.name
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 5f * density
            val padY = 5f * density
            pillRect.set(padX, padY, width - padX, height - padY)
            pillPaint.color = if (isPressed) visualTokens.pressedKeyArgb else visualTokens.functionalKeyArgb
            val r = 6f * density
            canvas.drawRoundRect(pillRect, r, r, pillPaint)

            iconRenderer.drawIcon(
                canvas = canvas,
                icon = icon,
                centerX = pillRect.centerX(),
                centerY = pillRect.centerY(),
                iconSize = 13f * density,
                colorArgb = visualTokens.primaryTextArgb,
                strokeWidthPx = 1.8f * density,
            )
        }
    }
}
