package com.callisto.keys.core.voice.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.voice.model.VoiceLanguageResolution
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.core.voice.language.VoiceLanguageResolver
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exposes speech recognition provider capabilities, language resolution, and permission status
 * for both the IME service and companion app Settings.
 */
interface VoiceInputRepository {
    fun getCapabilities(): VoiceProviderCapabilities
    fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit = {})
    fun resolveLanguage(preference: VoiceLanguagePreference): VoiceLanguageResolution
    fun getPermissionStatus(): VoicePermissionStatus
    suspend fun updatePreferredLanguage(preference: VoiceLanguagePreference): AppResult<Unit>
}

@Singleton
class DefaultVoiceInputRepository @Inject constructor(
    private val provider: SpeechRecognitionProvider,
    private val languageResolver: VoiceLanguageResolver,
    private val permissionManager: VoicePermissionManager,
    private val preferencesRepository: KeyboardPreferencesRepository,
) : VoiceInputRepository {

    override fun getCapabilities(): VoiceProviderCapabilities = provider.getCapabilities()

    override fun refreshCapabilities(onUpdated: (VoiceProviderCapabilities) -> Unit) {
        provider.refreshCapabilities(onUpdated)
    }

    override fun resolveLanguage(preference: VoiceLanguagePreference): VoiceLanguageResolution =
        languageResolver.resolve(preference, provider.getCapabilities())

    override fun getPermissionStatus(): VoicePermissionStatus = permissionManager.checkStatus()

    override suspend fun updatePreferredLanguage(preference: VoiceLanguagePreference): AppResult<Unit> =
        preferencesRepository.setVoiceLanguagePreference(preference)
}
