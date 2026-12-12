package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction

/**
 * Executes low-latency haptic and system click feedback for key interactions
 * without requiring extra Android manifest permissions.
 */
class KeyboardFeedbackController(context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)

    @Volatile
    private var config: KeyboardConfiguration = KeyboardConfiguration()

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        config = configuration
    }

    fun performFeedback(anchorView: View, action: KeyAction) {
        if (config.hapticEnabled) {
            anchorView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (config.soundEnabled && audioManager != null) {
            val effect = when (action) {
                KeyAction.DeleteBackward,
                KeyAction.DeleteSelection,
                -> AudioManager.FX_KEYPRESS_DELETE
                KeyAction.InsertSpace -> AudioManager.FX_KEYPRESS_SPACEBAR
                KeyAction.InsertNewLine,
                KeyAction.PerformEditorAction,
                -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audioManager.playSoundEffect(effect, -1f)
        }
    }
}
