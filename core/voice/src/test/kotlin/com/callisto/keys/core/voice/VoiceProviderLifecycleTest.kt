package com.callisto.keys.core.voice

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.model.VoiceSessionConfig
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.provider.SpeechRecognitionCallback
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.repository.DefaultVoiceInputRepository
import com.callisto.keys.domain.model.VoiceLanguagePreference
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceProviderLifecycleTest {

    @Test
    fun `repository delegates provider capabilities permission check and language updates`() = runTest {
        val provider = mockk<SpeechRecognitionProvider>(relaxed = true)
        every { provider.getCapabilities() } returns VoiceProviderCapabilities(
            isRecognitionAvailable = true,
            isOnDeviceAvailable = false,
            supportedLanguageTags = setOf("en-US", "si-LK"),
            providerSummary = "Mocked provider",
        )
        val perm = mockk<VoicePermissionManager>()
        every { perm.checkStatus() } returns VoicePermissionStatus.GRANTED

        val prefsRepo = FakeKeyboardPreferencesRepository()
        val repository = DefaultVoiceInputRepository(
            provider = provider,
            languageResolver = VoiceLanguageResolver(),
            permissionManager = perm,
            preferencesRepository = prefsRepo,
        )

        val caps = repository.getCapabilities()
        assertTrue(caps.isRecognitionAvailable)
        assertFalse(caps.isOnDeviceAvailable)
        assertEquals(VoicePermissionStatus.GRANTED, repository.getPermissionStatus())
        assertTrue(repository.resolveLanguage(VoiceLanguagePreference.SINHALA).isSupported)

        val result = repository.updatePreferredLanguage(VoiceLanguagePreference.SINHALA)
        assertTrue(result is AppResult.Success)
        assertEquals(VoiceLanguagePreference.SINHALA, prefsRepo.preferences.first().voiceLanguagePreference)

        repository.refreshCapabilities { }
        verify { provider.refreshCapabilities(any()) }
    }
}
