package com.callisto.keys.core.voice

import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.voice.engine.VoiceInputEngine
import com.callisto.keys.core.voice.engine.VoiceSessionController
import com.callisto.keys.core.voice.engine.VoiceTextProcessor
import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.privacy.VoicePrivacyGuard
import com.callisto.keys.core.voice.provider.SpeechRecognitionCallback
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.domain.model.KeyboardPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePrivacyAndInputConnectionTest {

    private class StubProvider : SpeechRecognitionProvider {
        var cancelledSessions = mutableListOf<Long>()
        var lastCallback: SpeechRecognitionCallback? = null
        override fun isAvailable(): Boolean = true
        override fun isOnDeviceAvailable(): Boolean = false
        override fun getSupportedLanguages(): Set<String> = emptySet()
        override fun getCapabilities() = VoiceProviderCapabilities(true, false, emptySet(), "Stub")
        override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) = onUpdated(getCapabilities())
        override fun startListening(sessionId: Long, config: VoiceSessionConfig, callback: SpeechRecognitionCallback) {
            lastCallback = callback
        }
        override fun stopListening(sessionId: Long) = Unit
        override fun cancel(sessionId: Long) {
            cancelledSessions.add(sessionId)
        }
        override fun release() = Unit
    }

    private class MutablePermManager(var granted: Boolean = true) : VoicePermissionManager {
        override fun checkStatus(): VoicePermissionStatus =
            if (granted) VoicePermissionStatus.GRANTED else VoicePermissionStatus.DENIED
        override fun hasMicrophonePermission(): Boolean = granted
        override fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
            this.granted = granted
        }
        override fun resetDenialTracking() {
            granted = false
        }
    }

    @Test
    fun `blocks sensitive fields cancels on field switch handles permission revoke and sanitizes logs`() {
        val guard = VoicePrivacyGuard()
        val provider = StubProvider()
        val perm = MutablePermManager(granted = true)
        val controller = VoiceSessionController(
            provider = provider,
            languageResolver = VoiceLanguageResolver(),
            privacyGuard = guard,
            textProcessor = VoiceTextProcessor(SinhalaNormalizationService()),
            logger = NoOpCallistoLogger,
        )
        val engine = VoiceInputEngine(controller, perm)

        // Password field must never launch recognition or mic prompt
        val needsPerm = engine.onMicrophoneClicked(
            preferences = KeyboardPreferences(),
            isSensitiveField = true,
            inputSessionToken = 1L,
        )
        assertFalse(needsPerm)
        assertEquals(VoiceInputState.ERROR, engine.snapshot.value.state)
        assertEquals(VoiceErrorCode.SENSITIVE_FIELD_BLOCKED, engine.snapshot.value.error?.code)

        // Switching input field token during recording cancels active recognizer cleanly
        engine.onMicrophoneClicked(KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 10L)
        val sid = engine.snapshot.value.sessionId
        provider.lastCallback?.onReadyForSpeech(sid)
        engine.updateContext(inputSessionToken = 11L, isSensitiveField = false, preferences = KeyboardPreferences())
        assertTrue(provider.cancelledSessions.contains(sid))
        assertEquals(VoiceInputState.IDLE, engine.snapshot.value.state)

        // Guard prevents committing across mismatched field tokens or sensitive fields
        assertFalse(guard.canCommitTranscript(expectedInputToken = 10L, currentInputToken = 11L, isSensitiveField = false))
        assertFalse(guard.canCommitTranscript(expectedInputToken = 11L, currentInputToken = 11L, isSensitiveField = true))
        assertTrue(guard.canCommitTranscript(expectedInputToken = 11L, currentInputToken = 11L, isSensitiveField = false))

        // Revoking microphone permission mid-session cancels immediately
        engine.onMicrophoneClicked(KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 11L)
        perm.granted = false
        engine.onPermissionRevoked()
        assertEquals(VoiceInputState.ERROR, engine.snapshot.value.state)
        assertEquals(VoiceErrorCode.PERMISSION_DENIED, engine.snapshot.value.error?.code)

        val logLine = guard.sanitizeDiagnosticEvent(99L, VoiceInputState.FINAL_RESULT, null)
        assertTrue(logLine.contains("voice_session=99"))
        assertFalse(logLine.contains("secret"))
    }
}
