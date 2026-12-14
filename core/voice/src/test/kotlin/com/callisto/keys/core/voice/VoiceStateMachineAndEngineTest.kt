package com.callisto.keys.core.voice

import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.voice.engine.VoiceInputEngine
import com.callisto.keys.core.voice.engine.VoiceSessionController
import com.callisto.keys.core.voice.engine.VoiceTextProcessor
import com.callisto.keys.core.voice.error.VoiceErrorCode
import com.callisto.keys.core.voice.error.VoiceRecognitionError
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceCommitEvent
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.privacy.VoicePrivacyGuard
import com.callisto.keys.core.voice.provider.SpeechRecognitionCallback
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.state.VoiceInputState
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.VoiceLanguagePreference
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceStateMachineAndEngineTest {

    private class FakeProvider : SpeechRecognitionProvider {
        var available = true
        var onDevice = false
        var startCount = 0
        var stopCount = 0
        var cancelCount = 0
        var releaseCount = 0
        var lastSessionId = 0L
        var lastCallback: SpeechRecognitionCallback? = null
        var lastConfig: VoiceSessionConfig? = null

        override fun isAvailable(): Boolean = available
        override fun isOnDeviceAvailable(): Boolean = onDevice
        override fun getSupportedLanguages(): Set<String> = setOf("en-US", "en-GB", "si-LK")
        override fun getCapabilities(): VoiceProviderCapabilities = VoiceProviderCapabilities(
            isRecognitionAvailable = available,
            isOnDeviceAvailable = onDevice,
            supportedLanguageTags = getSupportedLanguages(),
            providerSummary = "FakeProvider",
        )

        override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) {
            onUpdated(getCapabilities())
        }

        override fun startListening(sessionId: Long, config: VoiceSessionConfig, callback: SpeechRecognitionCallback) {
            startCount++
            lastSessionId = sessionId
            lastConfig = config
            lastCallback = callback
        }

        override fun stopListening(sessionId: Long) {
            stopCount++
        }

        override fun cancel(sessionId: Long) {
            cancelCount++
        }

        override fun release() {
            releaseCount++
        }
    }

    private class FakePermissionManager(
        var status: VoicePermissionStatus = VoicePermissionStatus.GRANTED,
    ) : VoicePermissionManager {
        override fun checkStatus(): VoicePermissionStatus = status
        override fun hasMicrophonePermission(): Boolean = status == VoicePermissionStatus.GRANTED
        override fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
            status = when {
                granted -> VoicePermissionStatus.GRANTED
                shouldShowRationale -> VoicePermissionStatus.DENIED
                else -> VoicePermissionStatus.PERMANENTLY_DENIED
            }
        }
        override fun resetDenialTracking() {
            status = VoicePermissionStatus.DENIED
        }
    }

    private fun createEngine(
        provider: SpeechRecognitionProvider = FakeProvider(),
        perms: FakePermissionManager = FakePermissionManager(),
    ): VoiceInputEngine {
        val controller = VoiceSessionController(
            provider = provider,
            languageResolver = VoiceLanguageResolver(),
            privacyGuard = VoicePrivacyGuard(),
            textProcessor = VoiceTextProcessor(SinhalaNormalizationService()),
            logger = NoOpCallistoLogger,
        )
        return VoiceInputEngine(controller, perms)
    }

    @Test
    fun `transitions idle initializing listening partial final and resets cleanly`() = runTest {
        val provider = FakeProvider()
        val engine = createEngine(provider)
        val committed = mutableListOf<VoiceCommitEvent>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            engine.commitEvents.take(1).collect { committed.add(it) }
        }

        val needsPerm = engine.onMicrophoneClicked(
            preferences = KeyboardPreferences(voiceLanguagePreference = VoiceLanguagePreference.SINHALA),
            isSensitiveField = false,
            inputSessionToken = 10L,
        )
        assertFalse(needsPerm)
        assertEquals(VoiceInputState.INITIALIZING, engine.snapshot.value.state)
        assertEquals("si-LK", provider.lastConfig?.languageTag)

        val sid = provider.lastSessionId
        provider.lastCallback?.onReadyForSpeech(sid)
        assertEquals(VoiceInputState.LISTENING, engine.snapshot.value.state)

        provider.lastCallback?.onPartialResult(sid, "මම")
        assertEquals(VoiceInputState.PARTIAL_RESULT, engine.snapshot.value.state)
        assertEquals("මම", engine.snapshot.value.partialTranscript)

        provider.lastCallback?.onFinalResult(sid, "මම ගෙදර යනවා")
        // Duplicate final callback for the same session must never trigger a second commit
        provider.lastCallback?.onFinalResult(sid, "මම ගෙදර යනවා")
        testScheduler.advanceUntilIdle()
        job.join()

        assertEquals(1, committed.size)
        assertEquals("මම ගෙදර යනවා", committed.first().rawText)
        assertEquals(VoiceInputState.IDLE, engine.snapshot.value.state)
    }

    @Test
    fun `rejects stale callbacks prevents double tap initialization and handles confirmation mode`() = runTest {
        val provider = FakeProvider()
        val engine = createEngine(provider)
        val prefs = KeyboardPreferences(voiceAutoInsertFinal = false)

        // Tap once -> INITIALIZING; rapid second tap during INITIALIZING must NOT start a second session
        engine.onMicrophoneClicked(prefs, isSensitiveField = false, inputSessionToken = 1L)
        engine.onMicrophoneClicked(prefs, isSensitiveField = false, inputSessionToken = 1L)
        assertEquals(1, provider.startCount)

        val staleSession = provider.lastSessionId
        val staleCb = provider.lastCallback

        // Ready, then user cancels
        staleCb?.onReadyForSpeech(staleSession)
        assertEquals(VoiceInputState.LISTENING, engine.snapshot.value.state)
        engine.cancelSession()
        assertEquals(1, provider.cancelCount)
        assertEquals(VoiceInputState.IDLE, engine.snapshot.value.state)

        // Late callback from staleSession must be completely ignored
        staleCb?.onFinalResult(staleSession, "stale text")
        assertEquals(VoiceInputState.IDLE, engine.snapshot.value.state)
        assertEquals("", engine.snapshot.value.finalTranscript)

        // Start a fresh session with manual confirmation
        engine.onMicrophoneClicked(prefs, isSensitiveField = false, inputSessionToken = 2L)
        val sid2 = provider.lastSessionId
        provider.lastCallback?.onReadyForSpeech(sid2)
        provider.lastCallback?.onFinalResult(sid2, "hello world")
        assertEquals(VoiceInputState.FINAL_RESULT, engine.snapshot.value.state)
        assertTrue(engine.snapshot.value.awaitingConfirmation)

        val committed = mutableListOf<VoiceCommitEvent>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            engine.commitEvents.take(1).collect { committed.add(it) }
        }
        engine.confirmPendingTranscript()
        testScheduler.advanceUntilIdle()
        job.join()

        assertEquals(1, committed.size)
        assertEquals("hello world", committed.first().rawText)
        assertEquals(VoiceInputState.IDLE, engine.snapshot.value.state)
    }

    @Test
    fun `handles stopListening to processing and error transition safely`() {
        val provider = FakeProvider()
        val engine = createEngine(provider)
        engine.onMicrophoneClicked(KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 5L)
        val sid = provider.lastSessionId
        provider.lastCallback?.onReadyForSpeech(sid)
        assertEquals(VoiceInputState.LISTENING, engine.snapshot.value.state)

        engine.stopListening()
        assertEquals(1, provider.stopCount)
        assertEquals(VoiceInputState.PROCESSING, engine.snapshot.value.state)

        provider.lastCallback?.onError(
            sid,
            VoiceRecognitionError(VoiceErrorCode.NO_SPEECH, "No speech"),
        )
        assertEquals(VoiceInputState.ERROR, engine.snapshot.value.state)
        assertEquals(VoiceErrorCode.NO_SPEECH, engine.snapshot.value.error?.code)
        assertNull(engine.snapshot.value.finalTranscript.ifEmpty { null })
    }

    @Test
    fun `sinhala voice session attempts si-LK even when offline provider lists only en-US`() {
        val enOnlyOfflineProvider = object : SpeechRecognitionProvider {
            var startedTag: String? = null
            override fun isAvailable(): Boolean = true
            override fun isOnDeviceAvailable(): Boolean = true
            override fun getSupportedLanguages(): Set<String> = setOf("en-US")
            override fun getCapabilities() = VoiceProviderCapabilities(
                isRecognitionAvailable = true,
                isOnDeviceAvailable = true,
                supportedLanguageTags = setOf("en-US"),
                onDeviceLanguageTags = setOf("en-US"),
                providerSummary = "English-only offline probe",
            )
            override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) = onUpdated(getCapabilities())
            override fun startListening(sessionId: Long, config: VoiceSessionConfig, callback: SpeechRecognitionCallback) {
                startedTag = config.languageTag
            }
            override fun stopListening(sessionId: Long) = Unit
            override fun cancel(sessionId: Long) = Unit
            override fun release() = Unit
        }
        val engine = createEngine(provider = enOnlyOfflineProvider)
        engine.onMicrophoneClicked(
            preferences = KeyboardPreferences(
                voiceLanguagePreference = VoiceLanguagePreference.SINHALA,
                voicePreferOffline = true,
            ),
            isSensitiveField = false,
            inputSessionToken = 42L,
        )
        assertEquals(VoiceInputState.INITIALIZING, engine.snapshot.value.state)
        assertEquals("si-LK", enOnlyOfflineProvider.startedTag)
        // Must not falsely claim on-device offline badge when only en-US offline pack is present
        assertFalse(engine.snapshot.value.isOnDeviceActive)
    }
}
