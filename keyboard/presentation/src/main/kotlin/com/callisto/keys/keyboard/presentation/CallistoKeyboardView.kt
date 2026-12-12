package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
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

    private val bodyContainer = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(toolbarView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(gridView, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    init {
        setWillNotDraw(false)

        addView(bodyContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(flowerOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(popupOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        gridView.onKeyVisualEffect = { cxInGrid, cyInGrid ->
            flowerOverlayView.spawnFromKey(
                originX = gridView.left + cxInGrid,
                originY = toolbarView.height + cyInGrid,
            )
        }

        gridView.onTapPreviewChanged = { label, cxNorm, keyTopNorm ->
            if (label != null) {
                val totalH = height.toFloat().coerceAtLeast(1f)
                val toolbarH = toolbarView.height.toFloat()
                val gridTopNorm = (toolbarH / totalH).coerceIn(0f, 1f)
                val keyTopPx = toolbarH + (gridView.height * keyTopNorm.coerceIn(0f, 1f))
                val topNorm = (keyTopPx / totalH).coerceIn(gridTopNorm, 1f)
                popupOverlayView.showTapPreview(label, cxNorm, topNorm)
            } else {
                popupOverlayView.hideTapPreview()
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            if (view.paddingBottom != navInsets.bottom) {
                view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, navInsets.bottom)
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
                onBitmapReady = { invalidate() },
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
        measureChildWithMargins(bodyContainer, widthMeasureSpec, 0, heightMeasureSpec, 0)
        val measuredW = resolveSize(
            bodyContainer.measuredWidth + paddingLeft + paddingRight,
            widthMeasureSpec,
        )
        val measuredH = resolveSize(
            bodyContainer.measuredHeight + paddingTop + paddingBottom,
            heightMeasureSpec,
        )
        val overlayW = (measuredW - paddingLeft - paddingRight).coerceAtLeast(0)
        val overlayH = (measuredH - paddingTop - paddingBottom).coerceAtLeast(0)
        val overlayWidthSpec = MeasureSpec.makeMeasureSpec(overlayW, MeasureSpec.EXACTLY)
        val overlayHeightSpec = MeasureSpec.makeMeasureSpec(overlayH, MeasureSpec.EXACTLY)
        flowerOverlayView.measure(overlayWidthSpec, overlayHeightSpec)
        popupOverlayView.measure(overlayWidthSpec, overlayHeightSpec)
        setMeasuredDimension(measuredW, measuredH)
    }

    override fun onDraw(canvas: Canvas) {
        backgroundRenderer.draw(canvas, width, height, currentTokens)
        super.onDraw(canvas)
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
            setBackgroundColor(
                if (isOpaqueSolid) tokens.keyboardBackgroundArgb else android.graphics.Color.TRANSPARENT,
            )
            invalidate()
        }
        backgroundRenderer.syncImageBackground(
            imagePath = tokens.backgroundImagePath,
            scope = activeScope,
            onBitmapReady = { invalidate() },
        )
        toolbarView.applyTokens(tokens)
        gridView.applyTokens(tokens)
        popupOverlayView.applyTokens(tokens)
    }

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        toolbarView.setHapticEnabled(configuration.hapticEnabled)
        gridView.updateConfiguration(configuration)
        flowerOverlayView.setEffectEnabled(configuration.fallingFlowersEnabled)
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
        )
        toolbarView.setHapticEnabled(state.configuration.hapticEnabled)
        gridView.setSensitiveField(state.editorConfiguration.isSensitive)
        gridView.updateConfiguration(state.configuration)
        flowerOverlayView.setEffectEnabled(
            state.configuration.fallingFlowersEnabled && !state.editorConfiguration.isSensitive,
        )
        gridView.renderLayout(state.layout)
        popupOverlayView.render(state.interactionState)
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
