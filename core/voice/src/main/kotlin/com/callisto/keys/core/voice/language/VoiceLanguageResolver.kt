package com.callisto.keys.core.voice.language

import com.callisto.keys.core.voice.model.VoiceLanguageResolution
import com.callisto.keys.core.voice.model.VoiceProviderCapabilities
import com.callisto.keys.domain.model.VoiceLanguagePreference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves the user's preferred speech recognition language against known provider capabilities
 * without silently substituting an unrelated language.
 */
@Singleton
class VoiceLanguageResolver @Inject constructor() {

    fun resolve(
        requested: VoiceLanguagePreference,
        capabilities: VoiceProviderCapabilities,
    ): VoiceLanguageResolution {
        if (!capabilities.isRecognitionAvailable) {
            return VoiceLanguageResolution(
                requestedName = requested.displayName,
                resolvedTag = null,
                isSupported = false,
                fallbackNote = "Speech recognition service is unavailable on this device.",
            )
        }

        val supported = capabilities.supportedLanguageTags
            .map { it.lowercase() }
            .toSet()

        return when (requested) {
            VoiceLanguagePreference.DEVICE_DEFAULT -> VoiceLanguageResolution(
                requestedName = requested.displayName,
                resolvedTag = null,
                isSupported = true,
            )

            VoiceLanguagePreference.AUTO -> VoiceLanguageResolution(
                requestedName = requested.displayName,
                resolvedTag = null,
                isSupported = true,
                fallbackNote = "Automatic switching depends on the active device speech provider.",
            )

            VoiceLanguagePreference.SINHALA -> {
                if (supported.isNotEmpty() && supported.none { it == "si" || it.startsWith("si-") }) {
                    VoiceLanguageResolution(
                        requestedName = requested.displayName,
                        resolvedTag = "si-LK",
                        isSupported = false,
                        fallbackNote = "Sinhala (si-LK) was not reported as supported by the active speech provider.",
                    )
                } else {
                    VoiceLanguageResolution(
                        requestedName = requested.displayName,
                        resolvedTag = "si-LK",
                        isSupported = true,
                    )
                }
            }

            VoiceLanguagePreference.ENGLISH_US -> {
                val explicitUnsupported = supported.isNotEmpty() &&
                    supported.none { it == "en-us" || it == "en" }
                VoiceLanguageResolution(
                    requestedName = requested.displayName,
                    resolvedTag = "en-US",
                    isSupported = !explicitUnsupported,
                    fallbackNote = if (explicitUnsupported) "English (US) was not reported by the speech provider." else null,
                )
            }

            VoiceLanguagePreference.ENGLISH_UK -> {
                val explicitUnsupported = supported.isNotEmpty() &&
                    supported.none { it == "en-gb" }
                VoiceLanguageResolution(
                    requestedName = requested.displayName,
                    resolvedTag = "en-GB",
                    isSupported = !explicitUnsupported,
                    fallbackNote = if (explicitUnsupported) {
                        "English (UK) was not reported as supported by the active speech provider."
                    } else {
                        null
                    },
                )
            }
        }
    }
}
