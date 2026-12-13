package com.callisto.keys.core.voice

import com.callisto.keys.core.voice.engine.VoiceInputEngine
import com.callisto.keys.core.voice.engine.VoiceTextProcessor
import com.callisto.keys.core.voice.model.VoiceCommitEvent
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.privacy.VoicePrivacyGuard
import com.callisto.keys.core.voice.repository.VoiceInputRepository
import com.callisto.keys.core.voice.state.VoiceSessionSnapshot
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.VoiceLanguagePreference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Single clean entry point consumed by `:keyboard:service` and `:feature:settings`.
 */
@Singleton
class VoiceInputManager @Inject constructor(
    private val engine: VoiceInputEngine,
    private val repository: VoiceInputRepository,
    val permissionManager: VoicePermissionManager,
    val textProcessor: VoiceTextProcessor,
    val privacyGuard: VoicePrivacyGuard,
) {
    val snapshot: StateFlow<VoiceSessionSnapshot>
        get() = engine.snapshot

    val commitEvents: SharedFlow<VoiceCommitEvent>
        get() = engine.commitEvents

    fun getCapabilities(): VoiceProviderCapabilities = repository.getCapabilities()

    fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit = {}) {
        repository.refreshCapabilities(onUpdated)
    }

    fun getPermissionStatus(): VoicePermissionStatus = repository.getPermissionStatus()

    fun updateContext(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        preferences: KeyboardPreferences,
    ) {
        engine.updateContext(
            inputSessionToken = inputSessionToken,
            isSensitiveField = isSensitiveField,
            preferences = preferences,
        )
    }

    fun onMicrophoneClicked(
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        inputSessionToken: Long,
    ): Boolean = engine.onMicrophoneClicked(
        preferences = preferences,
        isSensitiveField = isSensitiveField,
        inputSessionToken = inputSessionToken,
    )

    fun onPermissionOutcome(
        granted: Boolean,
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        inputSessionToken: Long,
    ) {
        engine.onPermissionOutcome(
            granted = granted,
            preferences = preferences,
            isSensitiveField = isSensitiveField,
            inputSessionToken = inputSessionToken,
        )
    }

    fun onPermissionRevoked() = engine.onPermissionRevoked()
    fun refreshAfterPermissionReturn() {
        if (snapshot.value.state == com.callisto.keys.core.voice.state.VoiceInputState.REQUESTING_PERMISSION &&
            permissionManager.hasMicrophonePermission()
        ) {
            engine.dismissErrorOrPreview()
        }
    }
    fun stopListening() = engine.stopListening()
    fun cancel() = engine.cancelSession()
    fun confirmPendingTranscript() = engine.confirmPendingTranscript()
    fun dismiss() = engine.dismissErrorOrPreview()
    suspend fun cycleVoiceLanguage(current: VoiceLanguagePreference): VoiceLanguagePreference {
        val next = current.next()
        repository.updatePreferredLanguage(next)
        return next
    }
    fun release() = engine.release()
}
