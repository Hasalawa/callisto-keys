package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardState
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Root View container for Callisto Keys IME input view.
 * Hosts [KeyboardToolbarView], [KeyboardGridView], [KeyPopupOverlayView], and
 * [KeyboardBackgroundRenderer] inside a safe-area-aware container with zero Compose/Activity references.
 */
class CallistoKeyboardView @JvmOverloads constructor(
    context: Context,
    private val externalScope: CoroutineScope? = null,
    private val fullScreenOverlaySupported: Boolean = false,
) : FrameLayout(context) {

    var onKeyboardEvent: ((KeyboardEvent) -> Unit)? = null
        set(value) {
            field = value
            gridView.onKeyboardEvent = value
            toolbarView.onCursorMoveClick = { dir ->
                value?.invoke(KeyboardEvent.CursorMove(dir))
            }
            toolbarView.onCycleLanguageClick = {
                value?.invoke(KeyboardEvent.CycleLanguageMode)
            }
            toolbarView.onLanguageModeClick = { mode ->
                value?.invoke(KeyboardEvent.SetLanguageMode(mode))
            }
            toolbarView.onCandidateClick = { candidate ->
                value?.invoke(KeyboardEvent.CandidateSelected(candidate))
            }
            toolbarView.onSuggestionClick = { suggestion ->
                value?.invoke(KeyboardEvent.SuggestionSelected(suggestion))
            }
            toolbarView.onDismissSuggestionsClick = {
                value?.invoke(KeyboardEvent.DismissSuggestions)
            }
            toolbarView.onSentenceAssistClick = { style ->
                value?.invoke(KeyboardEvent.RequestSentenceAssist(style))
            }
            toolbarView.onApplySentenceAssistClick = { suggestion ->
                value?.invoke(KeyboardEvent.ApplySentenceAssist(suggestion))
            }
            toolbarView.onDismissSentenceAssistClick = {
                value?.invoke(KeyboardEvent.DismissSentenceAssist)
            }
        }

    var onVoiceMicClick: (() -> Unit)?
        get() = toolbarView.onVoiceMicClick
        set(value) { toolbarView.onVoiceMicClick = value }

    var onVoiceStopClick: (() -> Unit)?
        get() = toolbarView.onVoiceStopClick
        set(value) { toolbarView.onVoiceStopClick = value }

    var onVoiceCancelClick: (() -> Unit)?
        get() = toolbarView.onVoiceCancelClick
        set(value) { toolbarView.onVoiceCancelClick = value }

    var onVoiceConfirmClick: (() -> Unit)?
        get() = toolbarView.onVoiceConfirmClick
        set(value) { toolbarView.onVoiceConfirmClick = value }

    var onVoiceCycleLanguageClick: (() -> Unit)?
        get() = toolbarView.onVoiceCycleLanguageClick
        set(value) { toolbarView.onVoiceCycleLanguageClick = value }

    var onVoiceRetryOrPermissionClick: (() -> Unit)?
        get() = toolbarView.onVoiceRetryOrPermissionClick
        set(value) { toolbarView.onVoiceRetryOrPermissionClick = value }

    private var ownedScope: CoroutineScope? = null
    private val activeScope: CoroutineScope
        get() = externalScope ?: (ownedScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            ownedScope = it
        })

    private val backgroundRenderer = KeyboardBackgroundRenderer(resources.displayMetrics.density)
    private var currentTokens: KeyboardVisualTokens = KeyboardVisualTokens.fromKeyboardTheme(BuiltInThemes.CallistoMidnight)

    val toolbarView = KeyboardToolbarView(context)
    val flowerOverlayView = FallingFlowerOverlayView(context)
    val popupOverlayView = KeyPopupOverlayView(context)
    val gridView = KeyboardGridView(
        context = context,
        coroutineScope = activeScope,
        popupIndexAt = { x -> popupOverlayView.optionIndexAt(x) },
    )

    private inner class KeyboardBodyContainer(context: Context) : LinearLayout(context) {
        init {
            orientation = VERTICAL
            setWillNotDraw(false)
        }

        override fun onDraw(canvas: Canvas) {
            backgroundRenderer.draw(canvas, width, height, currentTokens)
            super.onDraw(canvas)
        }
    }

    private var fullScreenSkyActive: Boolean = fullScreenOverlaySupported

    private val bodyContainer = KeyboardBodyContainer(context).apply {
        addView(toolbarView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(gridView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private val keyboardBodyFrame = FrameLayout(context).apply {
        addView(bodyContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(popupOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    val keyboardBodyView: View
        get() = keyboardBodyFrame

    init {
        setWillNotDraw(true)
        setBackgroundColor(Color.TRANSPARENT)

        addView(
            keyboardBodyFrame,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM),
        )
        addView(flowerOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        gridView.onKeyVisualEffect = { cxInGrid, cyInGrid ->
            flowerOverlayView.spawnFromKey(
                originX = keyboardBodyFrame.left + bodyContainer.paddingLeft + gridView.left + cxInGrid,
                originY = keyboardBodyFrame.top + toolbarView.height + cyInGrid,
                fullScreenSky = fullScreenSkyActive,
            )
        }

        gridView.onTapPreviewChanged = { label, cxNorm, keyTopNorm ->
            if (label != null) {
                val totalH = keyboardBodyFrame.height.toFloat().coerceAtLeast(1f)
                val toolbarH = toolbarView.height.toFloat()
                val gridTopNorm = (toolbarH / totalH).coerceIn(0f, 1f)
                val keyTopPx = toolbarH + (gridView.height * keyTopNorm.coerceIn(0f, 1f))
                val topNorm = (keyTopPx / totalH).coerceIn(gridTopNorm, 1f)
                popupOverlayView.showTapPreview(label, cxNorm, topNorm)
            } else {
                popupOverlayView.hideTapPreview()
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            if (bodyContainer.paddingBottom != navInsets.bottom) {
                bodyContainer.setPadding(
                    bodyContainer.paddingLeft,
                    bodyContainer.paddingTop,
                    bodyContainer.paddingRight,
                    navInsets.bottom,
                )
            }
            insets
        }

        applyTokens(currentTokens)
        renderState(KeyboardState())
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (externalScope == null) {
            val freshScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            ownedScope?.cancel()
            ownedScope = freshScope
            gridView.attachScope(freshScope)
        }
        if (!currentTokens.backgroundImagePath.isNullOrBlank()) {
            backgroundRenderer.syncImageBackground(
                imagePath = currentTokens.backgroundImagePath,
                scope = activeScope,
                onBitmapReady = { bodyContainer.invalidate() },
            )
        }
    }

    override fun onDetachedFromWindow() {
        cancelActiveTouches()
        ownedScope?.cancel()
        ownedScope = null
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        measureChildWithMargins(keyboardBodyFrame, widthMeasureSpec, 0, heightMeasureSpec, 0)
        val bodyW = keyboardBodyFrame.measuredWidth
        val bodyH = keyboardBodyFrame.measuredHeight
        val measuredW = resolveSize(
            bodyW + paddingLeft + paddingRight,
            widthMeasureSpec,
        )
        val measuredH = if (fullScreenSkyActive) {
            val heightMode = MeasureSpec.getMode(heightMeasureSpec)
            val heightSize = MeasureSpec.getSize(heightMeasureSpec)
            if (heightMode != MeasureSpec.UNSPECIFIED && heightSize > 0) {
                heightSize.coerceAtLeast(bodyH + paddingTop + paddingBottom)
            } else {
                resources.displayMetrics.heightPixels.coerceAtLeast(bodyH + paddingTop + paddingBottom)
            }
        } else {
            resolveSize(
                bodyH + paddingTop + paddingBottom,
                heightMeasureSpec,
            )
        }
        val overlayW = (measuredW - paddingLeft - paddingRight).coerceAtLeast(0)
        val overlayH = (measuredH - paddingTop - paddingBottom).coerceAtLeast(0)
        flowerOverlayView.measure(
            MeasureSpec.makeMeasureSpec(overlayW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(overlayH, MeasureSpec.EXACTLY),
        )
        setMeasuredDimension(measuredW, measuredH)
    }

    fun applyTheme(themeMode: KeyboardThemeMode) {
        applyTokens(KeyboardVisualTokens.forTheme(themeMode))
    }

    fun applyKeyboardTheme(
        theme: KeyboardTheme,
        preferences: KeyboardPreferences = KeyboardPreferences(),
    ) {
        applyTokens(KeyboardVisualTokens.fromKeyboardTheme(theme, preferences))
    }

    fun applyTokens(tokens: KeyboardVisualTokens) {
        if (currentTokens != tokens) {
            currentTokens = tokens
            val isOpaqueSolid = tokens.backgroundType == BackgroundStyleType.SOLID &&
                tokens.patternType == BackgroundPatternType.NONE &&
                tokens.keyboardOpacity >= 0.99f
            bodyContainer.setBackgroundColor(
                if (isOpaqueSolid) tokens.keyboardBackgroundArgb else Color.TRANSPARENT,
            )
            bodyContainer.invalidate()
        }
        backgroundRenderer.syncImageBackground(
            imagePath = tokens.backgroundImagePath,
            scope = activeScope,
            onBitmapReady = { bodyContainer.invalidate() },
        )
        toolbarView.applyTokens(tokens)
        gridView.applyTokens(tokens)
        popupOverlayView.applyTokens(tokens)
    }

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        toolbarView.setHapticEnabled(configuration.hapticEnabled)
        gridView.updateConfiguration(configuration)
        updateFlowerEffectState(
            flowersEnabled = configuration.fallingFlowersEnabled,
            heartsEnabled = configuration.fallingHeartsEnabled,
        )
    }

    fun renderState(state: KeyboardState) {
        toolbarView.renderState(
            sensitive = state.editorConfiguration.isSensitive,
            cursorControlActive = state.cursorState.isCursorControlActive,
            languageMode = state.languageMode,
            phoneticEnabled = state.configuration.sinhalaPhoneticEnabled,
            candidates = state.composingState.candidates,
            suggestionsEnabled = state.configuration.suggestionsEnabled,
            smartSuggestions = state.composingState.smartSuggestions,
            isAiLoading = state.composingState.isAiLoading,
            hasSelection = state.composingState.selectedTextPreview.isNotEmpty(),
            sentenceAssistEnabled = state.configuration.sentenceImprovementEnabled &&
                !state.editorConfiguration.isSensitive &&
                !state.editorConfiguration.noSuggestions,
            sentenceAssistVisible = state.composingState.sentenceAssistVisible,
            sentenceAssistStyle = state.composingState.sentenceAssistStyle,
            sentenceAssistSuggestions = state.composingState.sentenceAssistSuggestions,
            voiceTypingEnabled = state.configuration.voiceTypingEnabled,
        )
        toolbarView.setHapticEnabled(state.configuration.hapticEnabled)
        gridView.setSensitiveField(state.editorConfiguration.isSensitive)
        gridView.updateConfiguration(state.configuration)
        updateFlowerEffectState(
            flowersEnabled = state.configuration.fallingFlowersEnabled && !state.editorConfiguration.isSensitive,
            heartsEnabled = state.configuration.fallingHeartsEnabled && !state.editorConfiguration.isSensitive,
        )
        gridView.renderLayout(state.layout)
        popupOverlayView.render(state.interactionState)
    }

    fun renderVoiceState(
        snapshot: VoiceSessionSnapshot,
        voiceTypingEnabled: Boolean,
        sensitive: Boolean,
    ) {
        toolbarView.renderVoiceState(
            voiceTypingEnabled = voiceTypingEnabled,
            sensitive = sensitive,
            voiceSnapshot = snapshot,
        )
    }

    private fun updateFlowerEffectState(flowersEnabled: Boolean, heartsEnabled: Boolean) {
        flowerOverlayView.setEffectsEnabled(flowers = flowersEnabled, hearts = heartsEnabled)
        val shouldExpand = fullScreenOverlaySupported && (flowersEnabled || heartsEnabled)
        if (fullScreenSkyActive != shouldExpand) {
            fullScreenSkyActive = shouldExpand
            requestLayout()
        }
    }

    fun cancelActiveTouches() {
        gridView.cancelActiveTouches()
        flowerOverlayView.clearAndStop()
        popupOverlayView.hideTapPreview()
        popupOverlayView.render(KeyboardState().interactionState)
    }

    fun releaseCachedResources() {
        backgroundRenderer.release()
    }
}
