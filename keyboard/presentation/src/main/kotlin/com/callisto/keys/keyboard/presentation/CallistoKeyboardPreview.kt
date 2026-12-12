package com.callisto.keys.keyboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callisto.keys.core.common.SystemTimeProvider
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.engine.config.ImeActionType
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.editing.BridgeKeyCode
import com.callisto.keys.keyboard.engine.editing.TextEditingBridge
import com.callisto.keys.keyboard.engine.editing.TextEditingController
import com.callisto.keys.keyboard.engine.event.KeyActionDispatcher
import com.callisto.keys.keyboard.engine.event.KeyEventProcessor
import com.callisto.keys.keyboard.engine.event.KeyboardEvent

/**
 * Interactive preview of [CallistoKeyboardView] rendered inside the Dashboard Compose screen.
 * Driven by the real [KeyEventProcessor] so layout switches, Shift/Caps Lock, and long-press
 * popups behave identically to the system IME.
 */
@Composable
fun CallistoKeyboardPreview(
    themeMode: KeyboardThemeMode,
    heightPreset: KeyboardHeightPreset,
    soundEnabled: Boolean,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCallistoPalette.current
    val scope = rememberCoroutineScope()

    val processor = remember {
        val noopBridge = object : TextEditingBridge {
            override fun commitText(text: String, newCursorPosition: Int) = true
            override fun setComposingText(text: CharSequence, newCursorPosition: Int) = true
            override fun finishComposingText() = true
            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) = true
            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) = true
            override fun getTextBeforeCursor(maxChars: Int): CharSequence? = null
            override fun getTextAfterCursor(maxChars: Int): CharSequence? = null
            override fun getSelectedText(): CharSequence? = null
            override fun setSelection(start: Int, end: Int) = true
            override fun sendKeyEvent(keyCode: BridgeKeyCode) = true
            override fun performEditorAction(action: ImeActionType) = true
        }
        KeyEventProcessor(
            dispatcher = KeyActionDispatcher(TextEditingController(noopBridge)),
            timeProvider = SystemTimeProvider(),
        )
    }

    LaunchedEffect(heightPreset, soundEnabled, hapticEnabled) {
        processor.process(
            KeyboardEvent.ConfigurationUpdated(
                KeyboardConfiguration(
                    heightPreset = heightPreset,
                    soundEnabled = soundEnabled,
                    hapticEnabled = hapticEnabled,
                ),
            ),
        )
    }

    val previewState by processor.state.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, palette.borderSubtle),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            factory = { context ->
                CallistoKeyboardView(context, externalScope = scope).apply {
                    onKeyboardEvent = { event -> processor.process(event) }
                }
            },
            update = { view ->
                view.applyTheme(themeMode)
                view.renderState(previewState)
            },
        )
    }
}
