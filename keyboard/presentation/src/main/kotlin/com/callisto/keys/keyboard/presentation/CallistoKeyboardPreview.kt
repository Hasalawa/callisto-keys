package com.callisto.keys.keyboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.keyboard.engine.EditorContext
import com.callisto.keys.keyboard.engine.KeyAction
import com.callisto.keys.keyboard.engine.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.KeyboardLayoutFactory
import com.callisto.keys.keyboard.engine.KeyboardMode
import com.callisto.keys.keyboard.engine.KeyboardState
import com.callisto.keys.keyboard.engine.ShiftState

/**
 * Interactive preview of [CallistoKeyboardView] rendered inside the Dashboard Compose screen.
 * Allows users to preview layout switching, Shift/Caps Lock, and their selected height/theme
 * before or after enabling the system IME.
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
    var previewMode by remember { mutableStateOf(KeyboardMode.ALPHABET) }
    var previewShift by remember { mutableStateOf(ShiftState.UNSHIFTED) }

    val previewState = remember(
        previewMode,
        previewShift,
        heightPreset,
        soundEnabled,
        hapticEnabled,
    ) {
        KeyboardState(
            mode = previewMode,
            shiftState = previewShift,
            editorContext = EditorContext.Default,
            layout = KeyboardLayoutFactory.buildLayout(
                mode = previewMode,
                shiftState = previewShift,
                editorContext = EditorContext.Default,
            ),
            configuration = KeyboardConfiguration(
                heightPreset = heightPreset,
                soundEnabled = soundEnabled,
                hapticEnabled = hapticEnabled,
            ),
        )
    }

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
                CallistoKeyboardView(context).apply {
                    setCallbacks(
                        onKeyAction = { action ->
                            when (action) {
                                is KeyAction.SwitchMode -> previewMode = action.targetMode
                                KeyAction.Shift -> {
                                    previewShift = when (previewShift) {
                                        ShiftState.UNSHIFTED -> ShiftState.SHIFTED
                                        ShiftState.SHIFTED -> ShiftState.CAPS_LOCK
                                        ShiftState.CAPS_LOCK -> ShiftState.UNSHIFTED
                                    }
                                }
                                KeyAction.CapsLockToggle -> {
                                    previewShift = if (previewShift == ShiftState.CAPS_LOCK) {
                                        ShiftState.UNSHIFTED
                                    } else {
                                        ShiftState.CAPS_LOCK
                                    }
                                }
                                is KeyAction.CommitText -> {
                                    if (previewShift == ShiftState.SHIFTED) {
                                        previewShift = ShiftState.UNSHIFTED
                                    }
                                }
                                else -> Unit
                            }
                        },
                        onKeyLongPress = { key ->
                            if (key.longPressAction == KeyAction.CapsLockToggle) {
                                previewShift = if (previewShift == ShiftState.CAPS_LOCK) {
                                    ShiftState.UNSHIFTED
                                } else {
                                    ShiftState.CAPS_LOCK
                                }
                                true
                            } else {
                                false
                            }
                        },
                        onKeyRepeat = { false },
                    )
                }
            },
            update = { view ->
                view.applyTheme(themeMode)
                view.renderState(previewState)
            },
        )
    }
}
