package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.widget.LinearLayout
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.engine.KeyAction
import com.callisto.keys.keyboard.engine.KeyDefinition
import com.callisto.keys.keyboard.engine.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.KeyboardState

/**
 * Root View container for Callisto Keys IME input view.
 * Composes [KeyboardToolbarView] above [KeyboardGridView] with zero Compose/Activity references.
 */
class CallistoKeyboardView(
    context: Context,
) : LinearLayout(context) {

    val toolbarView = KeyboardToolbarView(context)
    val gridView = KeyboardGridView(context)

    init {
        orientation = VERTICAL
        val initialTokens = KeyboardVisualTokens.forTheme(KeyboardThemeMode.CALLISTO_GRAPHITE)
        setBackgroundColor(initialTokens.keyboardBackgroundArgb)

        addView(
            toolbarView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT),
        )
        addView(
            gridView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT),
        )

        applyTokens(initialTokens)
        renderState(KeyboardState())
    }

    fun setCallbacks(
        onKeyAction: (KeyAction) -> Unit,
        onKeyLongPress: (KeyDefinition) -> Boolean,
        onKeyRepeat: (KeyDefinition) -> Boolean,
    ) {
        gridView.onKeyAction = onKeyAction
        gridView.onKeyLongPress = onKeyLongPress
        gridView.onKeyRepeat = onKeyRepeat
    }

    fun applyTheme(themeMode: KeyboardThemeMode) {
        applyTokens(KeyboardVisualTokens.forTheme(themeMode))
    }

    fun applyTokens(tokens: KeyboardVisualTokens) {
        setBackgroundColor(tokens.keyboardBackgroundArgb)
        toolbarView.applyTokens(tokens)
        gridView.applyTokens(tokens)
    }

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        gridView.updateConfiguration(configuration)
    }

    fun renderState(state: KeyboardState) {
        toolbarView.setSensitiveMode(state.editorContext.isSensitive)
        gridView.updateConfiguration(state.configuration)
        gridView.renderLayout(state.layout)
    }

    fun cancelActiveTouches() {
        gridView.cancelActiveTouches()
    }

    override fun onDetachedFromWindow() {
        cancelActiveTouches()
        super.onDetachedFromWindow()
    }
}
