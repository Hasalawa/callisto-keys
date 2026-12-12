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
        }

    private var ownedScope: CoroutineScope? = null
    private val activeScope: CoroutineScope
        get() = externalScope ?: (ownedScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also {
            ownedScope = it
        })

    private val backgroundRenderer = KeyboardBackgroundRenderer(resources.displayMetrics.density)
    private var currentTokens: KeyboardVisualTokens = KeyboardVisualTokens.fromKeyboardTheme(BuiltInThemes.CallistoMidnight)

    val toolbarView = KeyboardToolbarView(context)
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
        addView(popupOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        gridView.onTapPreviewChanged = { label, cxNorm, _ ->
            if (label != null) {
                val toolbarHeight = toolbarView.height.toFloat().coerceAtLeast(1f)
                val gridTopNorm = toolbarHeight / height.toFloat().coerceAtLeast(1f)
                val keyTopPx = toolbarView.height + (gridView.height * 0.25f)
                val topNorm = (keyTopPx / height.toFloat().coerceAtLeast(1f)).coerceAtLeast(gridTopNorm)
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
    }

    fun renderState(state: KeyboardState) {
        toolbarView.renderState(
            sensitive = state.editorConfiguration.isSensitive,
            cursorControlActive = state.cursorState.isCursorControlActive,
            languageMode = state.languageMode,
            phoneticEnabled = state.configuration.sinhalaPhoneticEnabled,
            candidates = state.composingState.candidates,
            suggestionsEnabled = state.configuration.suggestionsEnabled,
        )
        toolbarView.setHapticEnabled(state.configuration.hapticEnabled)
        gridView.setSensitiveField(state.editorConfiguration.isSensitive)
        gridView.updateConfiguration(state.configuration)
        gridView.renderLayout(state.layout)
        popupOverlayView.render(state.interactionState)
    }

    fun cancelActiveTouches() {
        gridView.cancelActiveTouches()
        popupOverlayView.hideTapPreview()
        popupOverlayView.render(KeyboardState().interactionState)
    }

    fun releaseCachedResources() {
        backgroundRenderer.release()
    }
}
