package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.SoundLevel
import com.callisto.keys.keyboard.engine.config.KeyboardConfiguration
import com.callisto.keys.keyboard.engine.event.KeyAction

/**
 * Executes low-latency haptic and system click feedback for key interactions
 * using [HapticStrength] and [SoundLevel] without requiring extra manifest permissions.
 */
class KeyboardFeedbackController(context: Context) {

    private val audioManager by lazy(LazyThreadSafetyMode.NONE) {
        context.getSystemService(AudioManager::class.java)
    }

    @Volatile
    private var config: KeyboardConfiguration = KeyboardConfiguration()

    fun updateConfiguration(configuration: KeyboardConfiguration) {
        config = configuration
    }

    fun performFeedback(anchorView: View, action: KeyAction) {
        val effectiveHaptic = if (!config.hapticEnabled) {
            HapticStrength.OFF
        } else {
            config.hapticStrength
        }

        when (effectiveHaptic) {
            HapticStrength.OFF -> Unit
            HapticStrength.LIGHT -> anchorView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            HapticStrength.MEDIUM -> anchorView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            HapticStrength.STRONG -> anchorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }

        val volume = if (config.soundLevel != SoundLevel.OFF) {
            config.soundLevel.volume
        } else if (config.soundEnabled) {
            SoundLevel.MEDIUM.volume
        } else {
            0f
        }

        if (volume > 0f && audioManager != null) {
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
            audioManager.playSoundEffect(effect, volume)
        }
    }
}
