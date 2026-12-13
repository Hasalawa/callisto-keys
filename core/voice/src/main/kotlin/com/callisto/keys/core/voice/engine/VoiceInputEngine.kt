package com.callisto.keys.core.voice.engine

import com.callisto.keys.core.voice.model.VoiceCommitEvent
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates microphone permission verification and [VoiceSessionController] session orchestration.
 */
@Singleton
class VoiceInputEngine @Inject constructor(
    private val sessionController: VoiceSessionController,
    private val permissionManager: VoicePermissionManager,
) {
    val snapshot: StateFlow<VoiceSessionSnapshot>
        get() = sessionController.snapshot

    val commitEvents: SharedFlow<VoiceCommitEvent>
        get() = sessionController.commitEvents

    fun updateContext(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        preferences: KeyboardPreferences,
    ) {
        sessionController.updateContext(
            inputSessionToken = inputSessionToken,
            isSensitiveField = isSensitiveField,
            preferences = preferences,
        )
    }

    /**
     * Toggles listening state. Returns `true` if runtime microphone permission must be requested.
     */
    fun onMicrophoneClicked(
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        inputSessionToken: Long,
    ): Boolean {
        val current = sessionController.snapshot.value
        if (current.state.isRecordingActive) {
            sessionController.stopSession()
            return false
        }
        return when (permissionManager.checkStatus()) {
            VoicePermissionStatus.GRANTED -> {
                sessionController.startSession(
                    preferences = preferences,
                    isSensitiveField = isSensitiveField,
                    inputSessionToken = inputSessionToken,
                )
                false
            }

            VoicePermissionStatus.DENIED -> {
                if (isSensitiveField) {
                    sessionController.startSession(preferences, isSensitiveField, inputSessionToken)
                    false
                } else {
                    sessionController.markRequestingPermission(preferences)
                    true
                }
            }

            VoicePermissionStatus.PERMANENTLY_DENIED -> {
                if (isSensitiveField) {
                    sessionController.startSession(preferences, isSensitiveField, inputSessionToken)
                } else {
                    sessionController.markPermissionDenied(permanentlyDenied = true)
                }
                false
            }
        }
    }

    fun onPermissionOutcome(
        granted: Boolean,
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        inputSessionToken: Long,
    ) {
        if (granted && permissionManager.hasMicrophonePermission()) {
            sessionController.startSession(
                preferences = preferences,
                isSensitiveField = isSensitiveField,
                inputSessionToken = inputSessionToken,
            )
        } else {
            val status = permissionManager.checkStatus()
            sessionController.markPermissionDenied(
                permanentlyDenied = status == VoicePermissionStatus.PERMANENTLY_DENIED,
            )
        }
    }

    fun onPermissionRevoked() {
        val active = sessionController.snapshot.value.state.isRecordingActive
        if (active && !permissionManager.hasMicrophonePermission()) {
            sessionController.cancelSession()
            sessionController.markPermissionDenied(
                permanentlyDenied = permissionManager.checkStatus() == VoicePermissionStatus.PERMANENTLY_DENIED,
            )
        }
    }

    fun stopListening() = sessionController.stopSession()
    fun cancelSession() = sessionController.cancelSession()
    fun confirmPendingTranscript() = sessionController.confirmPendingTranscript()
    fun dismissErrorOrPreview() = sessionController.clearToIdle()
    fun release() = sessionController.release()
}
