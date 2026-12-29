package com.callisto.keys.core.personalization.domain.model

import com.callisto.keys.domain.model.KeyboardPreferences

/**
 * Toggle snapshot controlling every user-facing aspect of local personalization.
 */
data class PersonalizationSettings(
    val enabled: Boolean = true,
    val personalizedSuggestionsEnabled: Boolean = true,
    val learnAcceptedSuggestions: Boolean = true,
    val learnFromCorrections: Boolean = true,
    val languagePreferenceAssistanceEnabled: Boolean = true,
    val adaptiveRecommendationsEnabled: Boolean = true,
    val personalizedEmojiOrderingEnabled: Boolean = true,
    val preferredEmojiCategory: String = "SMILEYS_EMOTION",
) {
    companion object {
        fun fromPreferences(preferences: KeyboardPreferences): PersonalizationSettings =
            PersonalizationSettings(
                enabled = preferences.personalizationEnabled,
                personalizedSuggestionsEnabled = preferences.personalizedSuggestionsEnabled,
                learnAcceptedSuggestions = preferences.learnAcceptedSuggestions,
                learnFromCorrections = preferences.learnFromCorrections,
                languagePreferenceAssistanceEnabled = preferences.languagePreferenceAssistanceEnabled,
                adaptiveRecommendationsEnabled = preferences.adaptiveRecommendationsEnabled,
                personalizedEmojiOrderingEnabled = preferences.personalizedEmojiOrderingEnabled,
                preferredEmojiCategory = preferences.preferredEmojiCategory,
            )
    }
}
