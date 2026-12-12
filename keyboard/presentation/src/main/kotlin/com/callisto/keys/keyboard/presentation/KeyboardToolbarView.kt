package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.core.language.model.WordCandidate
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.editing.CursorDirection
import com.callisto.keys.keyboard.engine.layout.KeyIcon

/**
 * Top strip housing the compact language mode switcher (`EN` / `සිං` / `සිං Ph`),
 * offline Sinhala suggestion candidate strip, status badges, and cursor controls.
 */
class KeyboardToolbarView(context: Context) : LinearLayout(context) {

    var onCursorMoveClick: ((CursorDirection) -> Unit)? = null
    var onCycleLanguageClick: (() -> Unit)? = null
    var onLanguageModeClick: ((LanguageMode) -> Unit)? = null
    var onCandidateClick: ((WordCandidate) -> Unit)? = null

    private val iconRenderer = KeyboardIconRenderer()
    private val density = resources.displayMetrics.density
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val statusLabelView = ToolbarStatusView(context)
    private val globeButton = ToolbarGlobeButton(context) {
        triggerHaptic()
        onCycleLanguageClick?.invoke()
    }
    private val centerSlot = FrameLayout(context)
    private val modeSwitcherContainer = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val candidateScrollView by lazy(LazyThreadSafetyMode.NONE) {
        HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_NEVER
            visibility = INVISIBLE
        }
    }
    private val candidateContainer by lazy(LazyThreadSafetyMode.NONE) {
        LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
    }
    private var candidateViews: List<ToolbarPillView>? = null
    private var candidateContainerAttached: Boolean = false

    private val cursorLeftButton = ToolbarCursorButton(
        context = context,
        icon = KeyIcon.CURSOR_LEFT,
        accessibilityLabel = "Move cursor left",
        iconRenderer = iconRenderer,
    )
    private val cursorRightButton = ToolbarCursorButton(
        context = context,
        icon = KeyIcon.CURSOR_RIGHT,
        accessibilityLabel = "Move cursor right",
        iconRenderer = iconRenderer,
    )

    private val modeButtons: Map<LanguageMode, ToolbarPillView>

    private var tokens: KeyboardVisualTokens? = null
    private var hapticEnabled: Boolean = true

    private var renderedSensitive: Boolean? = null
    private var renderedCursorControl: Boolean? = null
    private var renderedLanguageMode: LanguageMode? = null
    private var renderedPhoneticEnabled: Boolean? = null
    private var renderedCandidates: List<WordCandidate> = emptyList()
    private var renderedSuggestionsEnabled: Boolean? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setWillNotDraw(false)

        val pillHeight = (28f * density).toInt()
        val pillMarginEnd = (4f * density).toInt()

        modeButtons = LanguageMode.entries.associateWith { mode ->
            ToolbarPillView(context).apply {
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = pillMarginEnd
                }
                setOnClickListener {
                    triggerHaptic()
                    animate().scaleX(0.95f).scaleY(0.95f).setDuration(60L).withEndAction {
                        animate().scaleX(1f).scaleY(1f).setDuration(80L).start()
                    }.start()
                    onLanguageModeClick?.invoke(mode)
                }
                modeSwitcherContainer.addView(this)
            }
        }

        val globeWidth = (48f * density).toInt()
        addView(globeButton, LayoutParams(globeWidth, LayoutParams.MATCH_PARENT))
        statusLabelView.visibility = INVISIBLE
        centerSlot.addView(
            modeSwitcherContainer,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        centerSlot.addView(
            statusLabelView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        addView(centerSlot, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))

        val buttonWidth = (42f * density).toInt()
        cursorLeftButton.setOnClickListener {
            triggerHaptic()
            onCursorMoveClick?.invoke(CursorDirection.LEFT)
        }
        cursorRightButton.setOnClickListener {
            triggerHaptic()
            onCursorMoveClick?.invoke(CursorDirection.RIGHT)
        }

        addView(cursorLeftButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
        addView(cursorRightButton, LayoutParams(buttonWidth, LayoutParams.MATCH_PARENT))
    }

    private fun ensureCandidateStrip(): List<ToolbarPillView> {
        candidateViews?.let { return it }
        val pillHeight = (28f * density).toInt()
        val list = List(5) {
            ToolbarPillView(context).apply {
                visibility = GONE
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, pillHeight).apply {
                    marginEnd = (6f * density).toInt()
                }
                tokens?.let { applyTokens(it) }
                candidateContainer.addView(this)
            }
        }
        candidateScrollView.addView(
            candidateContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        if (!candidateContainerAttached) {
            centerSlot.addView(
                candidateScrollView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            candidateContainerAttached = true
        }
        candidateViews = list
        return list
    }

    fun setHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun applyTokens(visualTokens: KeyboardVisualTokens) {
        if (tokens != visualTokens) {
            tokens = visualTokens
            val bgColor = if (visualTokens.backgroundType == com.callisto.keys.keyboard.theme.model.BackgroundStyleType.SOLID) {
                visualTokens.toolbarBackgroundArgb
            } else {
                android.graphics.Color.TRANSPARENT
            }
            setBackgroundColor(bgColor)
            globeButton.applyTokens(visualTokens)
            statusLabelView.applyTokens(visualTokens)
            modeButtons.values.forEach { it.applyTokens(visualTokens) }
            candidateViews?.forEach { it.applyTokens(visualTokens) }
            cursorLeftButton.applyTokens(visualTokens)
            cursorRightButton.applyTokens(visualTokens)
            invalidate()
        }
    }

    fun renderState(
        sensitive: Boolean,
        cursorControlActive: Boolean,
        languageMode: LanguageMode = LanguageMode.ENGLISH,
        phoneticEnabled: Boolean = true,
        candidates: List<WordCandidate> = emptyList(),
        suggestionsEnabled: Boolean = true,
    ) {
        val visibleCandidates = if (!sensitive && !cursorControlActive && suggestionsEnabled) {
            candidates.take(5)
        } else {
            emptyList()
        }

        if (
            renderedSensitive == sensitive &&
            renderedCursorControl == cursorControlActive &&
            renderedLanguageMode == languageMode &&
            renderedPhoneticEnabled == phoneticEnabled &&
            renderedCandidates == visibleCandidates &&
            renderedSuggestionsEnabled == suggestionsEnabled
        ) {
            return
        }

        renderedSensitive = sensitive
        renderedCursorControl = cursorControlActive
        renderedLanguageMode = languageMode
        renderedPhoneticEnabled = phoneticEnabled
        renderedCandidates = visibleCandidates
        renderedSuggestionsEnabled = suggestionsEnabled

        when {
            cursorControlActive || sensitive -> {
                globeButton.visibility = INVISIBLE
                modeSwitcherContainer.visibility = INVISIBLE
                if (candidateContainerAttached) {
                    candidateScrollView.visibility = INVISIBLE
                }
                statusLabelView.visibility = VISIBLE
                statusLabelView.setState(sensitive = sensitive, cursorControlActive = cursorControlActive)
            }

            visibleCandidates.isNotEmpty() -> {
                statusLabelView.visibility = INVISIBLE
                modeSwitcherContainer.visibility = INVISIBLE
                globeButton.visibility = VISIBLE
                globeButton.setBadgeLabel(languageMode.compactLabel)
                val chips = ensureCandidateStrip()
                candidateScrollView.visibility = VISIBLE

                chips.forEachIndexed { index, pill ->
                    val candidate = visibleCandidates.getOrNull(index)
                    if (candidate == null) {
                        pill.visibility = GONE
                        pill.setOnClickListener(null)
                    } else {
                        pill.visibility = VISIBLE
                        pill.bind(
                            text = candidate.text,
                            active = index == 0,
                            accessibility = "Suggestion ${candidate.text}",
                        )
                        pill.setOnClickListener {
                            triggerHaptic()
                            onCandidateClick?.invoke(candidate)
                        }
                    }
                }
                candidateScrollView.scrollTo(0, 0)
            }

            else -> {
                statusLabelView.visibility = INVISIBLE
                if (candidateContainerAttached) {
                    candidateScrollView.visibility = INVISIBLE
                }
                globeButton.visibility = VISIBLE
                globeButton.setBadgeLabel(null)
                modeSwitcherContainer.visibility = VISIBLE

                modeButtons.forEach { (mode, pill) ->
                    val available = mode != LanguageMode.SINHALA_PHONETIC || phoneticEnabled
                    pill.visibility = if (available) VISIBLE else GONE
                    if (available) {
                        pill.bind(
                            text = mode.compactLabel,
                            active = mode == languageMode,
                            accessibility = "Switch to ${mode.displayName}",
                        )
                    }
                }
            }
        }

        val desc = when {
            cursorControlActive -> "Cursor control mode active"
            sensitive -> "Secure password input mode"
            else -> "Callisto Keys toolbar · ${languageMode.displayName}"
        }
        if (contentDescription != desc) {
            contentDescription = desc
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val heightDp = (tokens?.toolbarHeightDp ?: 38f).coerceAtLeast(38f)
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

    private fun triggerHaptic() {
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private class ToolbarGlobeButton(
        context: Context,
        onClick: () -> Unit,
    ) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var badgeLabel: String? = null
        private val density = resources.displayMetrics.density
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = CallistoTypefaces.primaryMedium
            letterSpacing = 0f
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 10f, resources.displayMetrics)
        }

        init {
            isClickable = true
            isFocusable = false
            contentDescription = "Cycle keyboard language"
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
            setOnClickListener { onClick() }
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun setBadgeLabel(label: String?) {
            if (badgeLabel != label) {
                badgeLabel = label
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            val padX = 4f * density
            val padY = 5f * density
            rect.set(padX, padY, width - padX, height - padY)
            bgPaint.color = if (isPressed) visualTokens.pressedKeyArgb else visualTokens.functionalKeyArgb
            canvas.drawRoundRect(rect, 7f * density, 7f * density, bgPaint)

            val label = badgeLabel
            if (label != null) {
                textPaint.color = visualTokens.accentArgb
                val fm = textPaint.fontMetrics
                val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(label, rect.centerX(), baseline, textPaint)
            } else {
                ringPaint.color = visualTokens.accentArgb
                val cx = rect.centerX()
                val cy = rect.centerY()
                val r = 6.5f * density
                canvas.drawCircle(cx, cy, r, ringPaint)
                canvas.drawLine(cx - r, cy, cx + r, cy, ringPaint)
                canvas.drawOval(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r, ringPaint)
            }
        }
    }

    private class ToolbarPillView(context: Context) : View(context) {
        private var tokens: KeyboardVisualTokens? = null
        private var labelText: String = ""
        private var isActive: Boolean = false

        private val density = resources.displayMetrics.density
        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        private val pillRect = RectF()
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = CallistoTypefaces.primaryMedium
            letterSpacing = 0f
            textSize = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                12.5f,
                resources.displayMetrics,
            )
        }

        init {
            isClickable = true
            isFocusable = false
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
                        info.isSelected = isActive
                    }
                },
            )
        }

        fun applyTokens(visualTokens: KeyboardVisualTokens) {
            tokens = visualTokens
            invalidate()
        }

        fun bind(text: String, active: Boolean, accessibility: String) {
            val changed = labelText != text || isActive != active
            labelText = text
            isActive = active
            if (contentDescription != accessibility) {
                contentDescription = accessibility
            }
            if (changed) {
                requestLayout()
                invalidate()
            }
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val measuredTextWidth = textPaint.measureText(labelText)
            val horizontalPadding = 20f * density
            val desiredWidth = (measuredTextWidth + horizontalPadding).toInt().coerceAtLeast((36f * density).toInt())
            val desiredHeight = MeasureSpec.getSize(heightMeasureSpec).coerceAtLeast((26f * density).toInt())
            setMeasuredDimension(desiredWidth, desiredHeight)
        }

        override fun onDraw(canvas: Canvas) {
            val visualTokens = tokens ?: return
            pillRect.set(0.5f * density, 1f * density, width - 0.5f * density, height - 1f * density)
            val corner = 7f * density

            pillPaint.color = when {
                isPressed -> visualTokens.pressedKeyArgb
                isActive -> visualTokens.accentArgb
                else -> visualTokens.functionalKeyArgb
            }
            canvas.drawRoundRect(pillRect, corner, corner, pillPaint)

            if (!isActive) {
                borderPaint.color = visualTokens.keyStrokeArgb
                canvas.drawRoundRect(pillRect, corner, corner, borderPaint)
            }

            textPaint.color = if (isActive) {
                0xFFFFFFFF.toInt()
            } else {
                visualTokens.primaryTextArgb
            }
            val fm = textPaint.fontMetrics
            val baseline = pillRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(labelText, pillRect.centerX(), baseline, textPaint)
        }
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
            val startX = 12f * density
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
            val padX = 4f * density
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
