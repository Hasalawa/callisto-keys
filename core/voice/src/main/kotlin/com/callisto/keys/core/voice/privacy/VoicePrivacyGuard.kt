package com.callisto.keys.core.voice.privacy

import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.core.voice.state.VoiceInputState
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enforces microphone privacy guarantees:
 * - Blocks voice capture in passwords, PINs, and sensitive contexts.
 * - Rejects transcript commits if the user switched input fields/apps mid-recording.
 * - Produces strictly text-free diagnostic messages.
 */
@Singleton
class VoicePrivacyGuard @Inject constructor() {

    fun canStartVoiceSession(
        isSensitiveField: Boolean,
        voiceTypingEnabled: Boolean,
    ): VoiceRecognitionError? {
        if (!voiceTypingEnabled) {
            return VoiceRecognitionError(
                code = VoiceErrorCode.RECOGNITION_UNAVAILABLE,
                userMessage = "Voice typing is turned off in Settings.",
                isRecoverable = false,
            )
        }
        if (isSensitiveField) {
            return VoiceRecognitionError.sensitiveFieldBlocked()
        }
        return null
    }

    fun canCommitTranscript(
        expectedInputToken: Long,
        currentInputToken: Long,
        isSensitiveField: Boolean,
    ): Boolean {
        if (isSensitiveField) return false
        if (expectedInputToken <= 0L || currentInputToken <= 0L) return false
        return expectedInputToken == currentInputToken
    }

    fun sanitizeDiagnosticEvent(
        sessionId: Long,
        state: VoiceInputState,
        errorCode: VoiceErrorCode? = null,
    ): String = "voice_session=$sessionId state=${state.name}" +
        (errorCode?.let { " error=${it.name}" } ?: "")
}
