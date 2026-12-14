package com.callisto.keys.core.voice.model

import com.callisto.keys.domain.model.VoiceStopBehavior

/**
 * Runtime capabilities reported by the active device [android.speech.SpeechRecognizer] provider.
 */
data class VoiceProviderCapabilities(
    val isRecognitionAvailable: Boolean = false,
    val isOnDeviceAvailable: Boolean = false,
    val supportedLanguageTags: Set<String> = emptySet(),
    val providerSummary: String = "Checking device speech service",
    val onDeviceLanguageTags: Set<String> = emptySet(),
)

/**
 * Result of resolving the user's requested voice recognition language against provider support.
 */
data class VoiceLanguageResolution(
    val requestedName: String,
    val resolvedTag: String?,
    val isSupported: Boolean,
    val fallbackNote: String? = null,
)

/**
 * Immutable session configuration passed into [com.callisto.keys.core.voice.provider.SpeechRecognitionProvider].
 */
data class VoiceSessionConfig(
    val languageTag: String? = null,
    val autoDetectLanguage: Boolean = false,
    val partialResults: Boolean = true,
    val stopBehavior: VoiceStopBehavior = VoiceStopBehavior.AUTO_SILENCE,
    val autoCapitalization: Boolean = true,
    val autoPunctuation: Boolean = true,
    val preferOffline: Boolean = false,
)

/**
 * Recognized speech result tied strictly to a single [sessionId].
 */
data class VoiceInputResult(
    val sessionId: Long,
    val rawText: String,
    val formattedText: String,
    val isFinal: Boolean,
    val languageTag: String?,
    val alternatives: List<String> = emptyList(),
)

/**
 * Emitted when a voice session finalizes text ready for guarded insertion into an [android.view.inputmethod.InputConnection].
 */
data class VoiceCommitEvent(
    val sessionId: Long,
    val inputSessionToken: Long,
    val rawText: String,
    val languageTag: String?,
    val autoCapitalization: Boolean,
    val autoPunctuation: Boolean,
)
