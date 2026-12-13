package com.callisto.keys.core.voice.provider

import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig

/**
 * Callback interface scoped strictly to an individual recognition [sessionId].
 */
interface SpeechRecognitionCallback {
    fun onReadyForSpeech(sessionId: Long)
    fun onBeginningOfSpeech(sessionId: Long)
    fun onRmsChanged(sessionId: Long, rmsDb: Float)
    fun onEndOfSpeech(sessionId: Long)
    fun onPartialResult(sessionId: Long, text: String)
    fun onFinalResult(sessionId: Long, text: String, alternatives: List<String> = emptyList())
    fun onError(sessionId: Long, error: VoiceRecognitionError)
}

/**
 * Abstraction over Android SpeechRecognizer or pluggable speech-to-text backends.
 */
interface SpeechRecognitionProvider {
    fun isAvailable(): Boolean
    fun isOnDeviceAvailable(): Boolean
    fun getSupportedLanguages(): Set<String>
    fun getCapabilities(): VoiceProviderCapabilities
    fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit = {})
    fun startListening(
        sessionId: Long,
        config: VoiceSessionConfig,
        callback: SpeechRecognitionCallback,
    )
    fun stopListening(sessionId: Long)
    fun cancel(sessionId: Long)
    fun release()
}
