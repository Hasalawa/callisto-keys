package com.callisto.keys.core.personalization.domain.engine

import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.personalization.domain.model.PersonalizationSettings
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Strict privacy guardrails governing what personalization signals are permitted.
 * Guarantees zero recording of sensitive fields, raw sentences, OTPs, cards, or secrets.
 */
@Singleton
class PersonalizationPolicy @Inject constructor(
    private val normalizationService: SinhalaNormalizationService,
) {
    fun canRecordAnyBehavior(
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean,
        isPasswordOrPin: Boolean = isSensitiveField,
    ): Boolean {
        if (!settings.enabled) return false
        if (isSensitiveField || isPasswordOrPin || noPersonalizedLearning) return false
        return true
    }

    fun canRecordAcceptedSuggestion(
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean,
        isPasswordOrPin: Boolean = isSensitiveField,
    ): Boolean = canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning, isPasswordOrPin) &&
        settings.learnAcceptedSuggestions

    fun canRecordCorrectionOrRejection(
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean,
        isPasswordOrPin: Boolean = isSensitiveField,
    ): Boolean = canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning, isPasswordOrPin) &&
        settings.learnFromCorrections

    fun canRecordLanguagePreference(
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean,
        isPasswordOrPin: Boolean = isSensitiveField,
    ): Boolean = canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning, isPasswordOrPin) &&
        settings.languagePreferenceAssistanceEnabled

    fun canRecordEmojiCategory(
        settings: PersonalizationSettings,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean,
        isPasswordOrPin: Boolean = isSensitiveField,
    ): Boolean = canRecordAnyBehavior(settings, isSensitiveField, noPersonalizedLearning, isPasswordOrPin) &&
        settings.personalizedEmojiOrderingEnabled

    /**
     * Sanitizes a single word/token before saving aggregate feedback counters.
     * Returns `null` if the input resembles a message, OTP, credit card, URL, email, or secret.
     */
    fun sanitizeCandidateToken(raw: String, languageTag: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TOKEN_LENGTH) return null
        if (trimmed.any { it.isWhitespace() }) return null
        if (trimmed.contains("@") || trimmed.contains("://") || trimmed.contains("bearer", ignoreCase = true)) {
            return null
        }

        var digitCount = 0
        var letterCount = 0
        for (ch in trimmed) {
            if (ch.isDigit()) digitCount++
            else if (ch.isLetter() || ch.code in 0x0D80..0x0DFF) letterCount++
        }
        // Reject OTPs, PINs, phone numbers, credit-card fragments, and pure numeric strings.
        if (digitCount >= 4 || (digitCount > 0 && digitCount >= letterCount)) return null
        if (letterCount == 0) return null

        val lowerLang = languageTag.lowercase()
        return if (lowerLang.startsWith("si")) {
            normalizationService.normalize(trimmed)
        } else {
            trimmed.lowercase()
        }
    }

    fun sanitizeSymbol(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.length > 3) return null
        if (trimmed.any { it.isWhitespace() || it.isLetterOrDigit() }) return null
        return trimmed
    }

    companion object {
        const val MAX_TOKEN_LENGTH = 40
    }
}
