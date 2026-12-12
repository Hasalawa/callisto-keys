package com.callisto.keys.core.ai.privacy

import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Captures editor sensitivity flags and user privacy toggles for gating AI and suggestions.
 */
data class AIPrivacyPolicy(
    val isSensitiveField: Boolean = false,
    val noPersonalizedLearning: Boolean = false,
    val noSuggestions: Boolean = false,
    val isPasswordOrPin: Boolean = false,
    val isPaymentField: Boolean = false,
    val isEmailOrUri: Boolean = false,
    val aiSuggestionsEnabled: Boolean = true,
    val allowRemoteAiProcessing: Boolean = false,
    val disableRemoteForSensitiveContexts: Boolean = true,
) {
    companion object {
        fun from(
            preferences: KeyboardPreferences,
            isSensitiveField: Boolean,
            noPersonalizedLearning: Boolean = false,
            noSuggestions: Boolean = false,
            isPasswordOrPin: Boolean = isSensitiveField,
            isPaymentField: Boolean = false,
            isEmailOrUri: Boolean = false,
        ): AIPrivacyPolicy = AIPrivacyPolicy(
            isSensitiveField = isSensitiveField,
            noPersonalizedLearning = noPersonalizedLearning,
            noSuggestions = noSuggestions,
            isPasswordOrPin = isPasswordOrPin,
            isPaymentField = isPaymentField,
            isEmailOrUri = isEmailOrUri,
            aiSuggestionsEnabled = preferences.aiSuggestionsEnabled,
            allowRemoteAiProcessing = preferences.allowRemoteAiProcessing,
            disableRemoteForSensitiveContexts = preferences.disableRemoteForSensitiveContexts,
        )
    }
}

/**
 * Central privacy firewall preventing sensitive input or unconsented context
 * from reaching remote AI services or personalized storage.
 */
@Singleton
class AIPrivacyManager @Inject constructor() {

    private val longDigitPattern = Regex("\\b\\d{6,}\\b")
    private val emailPattern = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")

    fun canGenerateLocalSuggestions(policy: AIPrivacyPolicy): Boolean {
        if (!policy.aiSuggestionsEnabled) return false
        if (policy.isPasswordOrPin || policy.isSensitiveField || policy.noSuggestions) return false
        return true
    }

    fun canAutoCorrect(policy: AIPrivacyPolicy): Boolean {
        if (!canGenerateLocalSuggestions(policy)) return false
        if (policy.isEmailOrUri || policy.isPaymentField) return false
        return true
    }

    fun canSendToRemote(
        policy: AIPrivacyPolicy,
        isExplicitUserAction: Boolean = false,
    ): Boolean {
        if (!policy.allowRemoteAiProcessing) return false
        if (!policy.aiSuggestionsEnabled && !isExplicitUserAction) return false
        if (policy.isPasswordOrPin || policy.isSensitiveField || policy.isPaymentField) return false
        if (policy.noPersonalizedLearning) return false
        if (policy.disableRemoteForSensitiveContexts && (policy.isEmailOrUri || policy.noSuggestions)) {
            return false
        }
        return true
    }

    /**
     * Trims and scrubs digits (PINs/cards) and email literals before an optional HTTPS request.
     * Never logs raw or sanitized content.
     */
    fun sanitizeContextForRemote(text: String, maxChars: Int = 96): String {
        if (text.isEmpty() || maxChars <= 0) return ""
        val tail = if (text.length > maxChars) text.takeLast(maxChars) else text
        val scrubbedEmail = emailPattern.replace(tail, "[EMAIL]")
        return longDigitPattern.replace(scrubbedEmail, "[NUMBER]").trim()
    }
}
