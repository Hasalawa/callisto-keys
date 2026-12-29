package com.callisto.keys.core.personalization.domain.model

import com.callisto.keys.domain.model.LanguageMode

/**
 * Aggregate counts pulled directly from existing Emoji/Sticker/GIF repositories (no duplicate storage).
 */
data class MediaPersonalizationSummary(
    val favoriteEmojiCount: Int = 0,
    val recentEmojiCount: Int = 0,
    val favoriteStickerCount: Int = 0,
    val recentStickerCount: Int = 0,
    val recentGifCount: Int = 0,
)

/**
 * Complete privacy-safe profile snapshot rendered by the Personalization Hub.
 */
data class PersonalizationProfile(
    val settings: PersonalizationSettings = PersonalizationSettings(),
    val userPreference: UserKeyboardPreference = UserKeyboardPreference.fromPreferences(
        com.callisto.keys.domain.model.KeyboardPreferences(),
    ),
    val stats: TypingBehaviorStats = TypingBehaviorStats(),
    val mediaSummary: MediaPersonalizationSummary = MediaPersonalizationSummary(),
    val personalDictionaryCount: Int = 0,
    val trackedFeedbackEntryCount: Int = 0,
    val recommendations: List<AdaptiveRecommendation> = emptyList(),
)

/**
 * Privacy-safe behavioral events routed into [com.callisto.keys.core.personalization.domain.engine.PersonalizationEventProcessor].
 */
sealed interface PersonalizationEvent {
    data class SuggestionAccepted(
        val candidateText: String,
        val languageTag: String,
        val isSwipe: Boolean = false,
    ) : PersonalizationEvent

    data class SuggestionRejected(
        val candidateText: String,
        val languageTag: String,
    ) : PersonalizationEvent

    data class AutocorrectReverted(
        val rejectedCorrection: String,
        val languageTag: String = "en",
    ) : PersonalizationEvent

    data class LanguageModeUsed(val languageMode: LanguageMode) : PersonalizationEvent

    data class LayoutModeUsed(val layoutName: String) : PersonalizationEvent

    data class SymbolUsed(val symbol: String) : PersonalizationEvent

    data class EmojiCategoryUsed(val categoryName: String) : PersonalizationEvent
}
