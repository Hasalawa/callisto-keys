package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyboardEvent
import com.callisto.keys.keyboard.engine.state.KeyboardState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Root View container for Callisto Keys IME input view.
 * Hosts [KeyboardToolbarView], [KeyboardGridView], and [KeyPopupOverlayView] inside a safe-area-aware
 * container with zero Compose/Activity references.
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
        val initialTokens = KeyboardVisualTokens.forTheme(KeyboardThemeMode.CALLISTO_GRAPHITE)
        setBackgroundColor(initialTokens.keyboardBackgroundArgb)

        addView(bodyContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(popupOverlayView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            if (view.paddingBottom != navInsets.bottom) {
                view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, navInsets.bottom)
            }
            insets
        }

        applyTokens(initialTokens)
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
    }

    override fun onDetachedFromWindow() {
        cancelActiveTouches()
        ownedScope?.cancel()
        ownedScope = null
        super.onDetachedFromWindow()
    }

    fun applyTheme(themeMode: KeyboardThemeMode) {
        applyTokens(KeyboardVisualTokens.forTheme(themeMode))
    }

    fun applyTokens(tokens: KeyboardVisualTokens) {
        setBackgroundColor(tokens.keyboardBackgroundArgb)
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
        gridView.updateConfiguration(state.configuration)
        gridView.renderLayout(state.layout)
        popupOverlayView.render(state.interactionState)
    }

    fun cancelActiveTouches() {
        gridView.cancelActiveTouches()
        popupOverlayView.render(KeyboardState().interactionState)
    }
}
