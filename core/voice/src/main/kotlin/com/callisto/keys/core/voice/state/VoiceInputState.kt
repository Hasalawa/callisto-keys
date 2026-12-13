package com.callisto.keys.core.voice.state

import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.domain.model.VoiceLanguagePreference

/**
 * Predictable finite-state lifecycle of a single Callisto Keys voice typing session.
 */
enum class VoiceInputState {
    IDLE,
    REQUESTING_PERMISSION,
    INITIALIZING,
    LISTENING,
    PROCESSING,
    PARTIAL_RESULT,
    FINAL_RESULT,
    ERROR,
    STOPPED,
    ;

    val isRecordingActive: Boolean
        get() = this == INITIALIZING || this == LISTENING || this == PARTIAL_RESULT || this == PROCESSING
}

/**
 * Immutable snapshot observed by the keyboard toolbar and service.
 */
data class VoiceSessionSnapshot(
    val sessionId: Long = 0L,
    val inputSessionToken: Long = 0L,
    val state: VoiceInputState = VoiceInputState.IDLE,
    val activeLanguage: VoiceLanguagePreference = VoiceLanguagePreference.DEVICE_DEFAULT,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val rmsDb: Float = 0f,
    val error: VoiceRecognitionError? = null,
    val isOnDeviceActive: Boolean = false,
    val awaitingConfirmation: Boolean = false,
    val languageNote: String? = null,
)
