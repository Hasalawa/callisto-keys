package com.callisto.keys.core.voice.error

/**
 * Semantic categories of voice typing errors mapped away from raw Android SDK integers.
 */
enum class VoiceErrorCode {
    PERMISSION_DENIED,
    PERMISSION_PERMANENTLY_DENIED,
    MICROPHONE_UNAVAILABLE,
    RECOGNITION_UNAVAILABLE,
    LANGUAGE_UNAVAILABLE,
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    NO_SPEECH,
    SPEECH_TOO_SHORT,
    SPEECH_TOO_LONG,
    AUDIO_ERROR,
    SERVICE_DISCONNECTED,
    INVALID_RESULT,
    SESSION_INTERRUPTED,
    SENSITIVE_FIELD_BLOCKED,
    CANCELLED,
    UNKNOWN,
}

/**
 * User-friendly error surface without exposing raw Android diagnostic integers or spoken content.
 */
data class VoiceRecognitionError(
    val code: VoiceErrorCode,
    val userMessage: String,
    val isRecoverable: Boolean = true,
) {
    companion object {
        fun permissionDenied(permanentlyDenied: Boolean = false): VoiceRecognitionError =
            if (permanentlyDenied) {
                VoiceRecognitionError(
                    code = VoiceErrorCode.PERMISSION_PERMANENTLY_DENIED,
                    userMessage = "Microphone permission is blocked. Open App Settings to enable voice typing.",
                    isRecoverable = false,
                )
            } else {
                VoiceRecognitionError(
                    code = VoiceErrorCode.PERMISSION_DENIED,
                    userMessage = "Microphone permission is needed to type with your voice.",
                    isRecoverable = true,
                )
            }

        fun sensitiveFieldBlocked(): VoiceRecognitionError = VoiceRecognitionError(
            code = VoiceErrorCode.SENSITIVE_FIELD_BLOCKED,
            userMessage = "Voice typing is disabled in password and sensitive fields.",
            isRecoverable = false,
        )

        fun recognitionUnavailable(): VoiceRecognitionError = VoiceRecognitionError(
            code = VoiceErrorCode.RECOGNITION_UNAVAILABLE,
            userMessage = "No compatible speech recognition service is available on this device.",
            isRecoverable = false,
        )

        fun languageUnavailable(languageLabel: String): VoiceRecognitionError = VoiceRecognitionError(
            code = VoiceErrorCode.LANGUAGE_UNAVAILABLE,
            userMessage = "$languageLabel speech recognition is unavailable on this device or provider.",
            isRecoverable = true,
        )
    }
}
