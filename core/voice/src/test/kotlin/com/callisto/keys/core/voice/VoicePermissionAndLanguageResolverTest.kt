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
import com.callisto.keys.domain.model.VoiceLanguagePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePermissionAndLanguageResolverTest {

    private class FakePerm : VoicePermissionManager {
        var current = VoicePermissionStatus.DENIED
        override fun checkStatus(): VoicePermissionStatus = current
        override fun hasMicrophonePermission(): Boolean = current == VoicePermissionStatus.GRANTED
        override fun recordPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
            current = when {
                granted -> VoicePermissionStatus.GRANTED
                shouldShowRationale -> VoicePermissionStatus.DENIED
                else -> VoicePermissionStatus.PERMANENTLY_DENIED
            }
        }
        override fun resetDenialTracking() {
            current = VoicePermissionStatus.DENIED
        }
    }

    private class NoopProvider : SpeechRecognitionProvider {
        override fun isAvailable(): Boolean = true
        override fun isOnDeviceAvailable(): Boolean = false
        override fun getSupportedLanguages(): Set<String> = emptySet()
        override fun getCapabilities() = VoiceProviderCapabilities(true, false, emptySet(), "Test")
        override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) = onUpdated(getCapabilities())
        override fun startListening(sessionId: Long, config: VoiceSessionConfig, callback: SpeechRecognitionCallback) = Unit
        override fun stopListening(sessionId: Long) = Unit
        override fun cancel(sessionId: Long) = Unit
        override fun release() = Unit
    }

    @Test
    fun `handles permission denied permanently denied and granted lifecycle transitions`() {
        val perm = FakePerm()
        val engine = VoiceInputEngine(
            sessionController = VoiceSessionController(
                provider = NoopProvider(),
                languageResolver = VoiceLanguageResolver(),
                privacyGuard = VoicePrivacyGuard(),
                textProcessor = VoiceTextProcessor(SinhalaNormalizationService()),
                logger = NoOpCallistoLogger,
            ),
            permissionManager = perm,
        )

        val needsPrompt = engine.onMicrophoneClicked(KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 1L)
        assertTrue(needsPrompt)
        assertEquals(VoiceInputState.REQUESTING_PERMISSION, engine.snapshot.value.state)

        perm.recordPermissionResult(granted = false, shouldShowRationale = true)
        engine.onPermissionOutcome(granted = false, KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 1L)
        assertEquals(VoiceInputState.ERROR, engine.snapshot.value.state)
        assertEquals(VoiceErrorCode.PERMISSION_DENIED, engine.snapshot.value.error?.code)

        perm.recordPermissionResult(granted = false, shouldShowRationale = false)
        val promptAgainWhenPermanent = engine.onMicrophoneClicked(KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 1L)
        assertFalse(promptAgainWhenPermanent)
        assertEquals(VoiceErrorCode.PERMISSION_PERMANENTLY_DENIED, engine.snapshot.value.error?.code)

        perm.recordPermissionResult(granted = true, shouldShowRationale = false)
        engine.onPermissionOutcome(granted = true, KeyboardPreferences(), isSensitiveField = false, inputSessionToken = 1L)
        assertEquals(VoiceInputState.INITIALIZING, engine.snapshot.value.state)
    }

    @Test
    fun `language resolver detects unsupported Sinhala honestly instead of silent substitution`() {
        val resolver = VoiceLanguageResolver()
        val englishOnlyCaps = VoiceProviderCapabilities(
            isRecognitionAvailable = true,
            isOnDeviceAvailable = true,
            supportedLanguageTags = setOf("en-US"),
            providerSummary = "On-device EN only",
        )
        val siRes = resolver.resolve(VoiceLanguagePreference.SINHALA, englishOnlyCaps)
        assertFalse(siRes.isSupported)
        assertEquals("si-LK", siRes.resolvedTag)
        assertNotNull(siRes.fallbackNote)

        val ukRes = resolver.resolve(VoiceLanguagePreference.ENGLISH_UK, englishOnlyCaps)
        assertFalse(ukRes.isSupported)
        assertEquals("en-GB", ukRes.resolvedTag)

        val usRes = resolver.resolve(VoiceLanguagePreference.ENGLISH_US, englishOnlyCaps)
        assertTrue(usRes.isSupported)
        assertEquals("en-US", usRes.resolvedTag)
    }
}
