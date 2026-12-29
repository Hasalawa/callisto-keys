package com.callisto.keys.core.personalization.domain.engine

import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.MediaPersonalizationSummary
import com.callisto.keys.core.personalization.domain.model.PersonalizationEvent
import com.callisto.keys.core.personalization.domain.model.PersonalizationProfile
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.model.PersonalizationSettings
import com.callisto.keys.core.personalization.domain.model.RecommendationRecord
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus
import com.callisto.keys.core.personalization.domain.model.RecommendationType
import com.callisto.keys.core.personalization.domain.model.ResettablePreference
import com.callisto.keys.core.personalization.domain.model.UserKeyboardPreference
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Central orchestrator for Phase 10 on-device personalization:
 * privacy-safe event ingestion, personalized suggestion ranking, recommendation-first
 * adaptive setting approval/revert, individual preference resets, and scoped deletion.
 */
@Singleton
class PersonalizationEngine @Inject constructor(
    private val eventProcessor: PersonalizationEventProcessor,
    private val rankingPersonalizer: SuggestionRankingPersonalizer,
    private val adaptiveSettingsManager: AdaptiveSettingsManager,
    private val behaviorRepository: TypingBehaviorRepository,
    private val preferencesRepository: KeyboardPreferencesRepository,
    private val personalDictionaryRepository: PersonalDictionaryRepository,
    private val timeProvider: TimeProvider,
) {
    suspend fun warmSnapshots() {
        behaviorRepository.warmSnapshot()
        personalDictionaryRepository.warmSnapshot()
    }

    suspend fun processEvent(
        event: PersonalizationEvent,
        preferences: KeyboardPreferences,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean = false,
    ): Boolean = eventProcessor.process(
        event = event,
        settings = PersonalizationSettings.fromPreferences(preferences),
        isSensitiveField = isSensitiveField,
        noPersonalizedLearning = noPersonalizedLearning,
    )

    fun personalizeSuggestions(
        candidates: List<AISuggestion>,
        preferences: KeyboardPreferences,
        languageMode: LanguageMode,
        isSensitiveField: Boolean,
    ): List<AISuggestion> = rankingPersonalizer.personalize(
        candidates = candidates,
        preferences = preferences,
        languageMode = languageMode,
        isSensitiveField = isSensitiveField,
    )

    fun observeProfile(
        mediaSummaryFlow: Flow<MediaPersonalizationSummary>,
    ): Flow<PersonalizationProfile> = combine(
        preferencesRepository.preferences,
        behaviorRepository.observeBehaviorStats(),
        behaviorRepository.observeFeedback(),
        behaviorRepository.observeRecommendations(),
        combine(personalDictionaryRepository.observeEntries(), mediaSummaryFlow) { dict, media -> dict to media },
    ) { prefs, stats, feedback, recs, (dict, media) ->
        PersonalizationProfile(
            settings = PersonalizationSettings.fromPreferences(prefs),
            userPreference = UserKeyboardPreference.fromPreferences(prefs),
            stats = stats,
            mediaSummary = media,
            personalDictionaryCount = dict.size,
            trackedFeedbackEntryCount = feedback.size,
            recommendations = adaptiveSettingsManager.evaluateRecommendations(
                preferences = prefs,
                stats = stats,
                storedRecords = recs,
            ),
        )
    }

    suspend fun approveRecommendation(
        recommendation: AdaptiveRecommendation,
        currentPreferences: KeyboardPreferences,
    ): AppResult<Unit> {
        val previousValue = when (recommendation.type) {
            RecommendationType.DEFAULT_LANGUAGE -> currentPreferences.defaultLanguageMode.name
            RecommendationType.KEYBOARD_HEIGHT -> currentPreferences.heightPreset.name
            RecommendationType.AUTOCORRECTION_LEVEL -> currentPreferences.autocorrectionLevel.name
            RecommendationType.SWIPE_AUTO_INSERT -> currentPreferences.swipeAutoInsertEnabled.toString()
            RecommendationType.HAPTIC_FEEDBACK -> currentPreferences.hapticEnabled.toString()
        }

        val applyResult = applyRecommendationValue(recommendation.type, recommendation.suggestedValueRaw)
        if (applyResult is AppResult.Failure) return applyResult

        behaviorRepository.upsertRecommendation(
            RecommendationRecord(
                id = recommendation.id,
                type = recommendation.type,
                status = RecommendationStatus.APPROVED,
                previousValue = previousValue,
                suggestedValue = recommendation.suggestedValueRaw,
                updatedAt = timeProvider.currentTimeMillis(),
            ),
        )
        return AppResult.Success(Unit)
    }

    suspend fun dismissRecommendation(recommendation: AdaptiveRecommendation): AppResult<Unit> {
        behaviorRepository.upsertRecommendation(
            RecommendationRecord(
                id = recommendation.id,
                type = recommendation.type,
                status = RecommendationStatus.DISMISSED,
                previousValue = recommendation.previousValueRaw,
                suggestedValue = recommendation.suggestedValueRaw,
                updatedAt = timeProvider.currentTimeMillis(),
            ),
        )
        return AppResult.Success(Unit)
    }

    suspend fun revertRecommendation(recommendation: AdaptiveRecommendation): AppResult<Unit> {
        val prev = recommendation.previousValueRaw ?: return AppResult.Failure("No previous setting recorded.")
        val revertResult = applyRecommendationValue(recommendation.type, prev)
        if (revertResult is AppResult.Failure) return revertResult

        behaviorRepository.upsertRecommendation(
            RecommendationRecord(
                id = recommendation.id,
                type = recommendation.type,
                status = RecommendationStatus.REVERTED,
                previousValue = null,
                suggestedValue = recommendation.suggestedValueRaw,
                updatedAt = timeProvider.currentTimeMillis(),
            ),
        )
        return AppResult.Success(Unit)
    }

    suspend fun resetPreference(preference: ResettablePreference): AppResult<Unit> = when (preference) {
        ResettablePreference.DEFAULT_LANGUAGE -> preferencesRepository.setDefaultLanguageMode(LanguageMode.ENGLISH)
        ResettablePreference.KEYBOARD_HEIGHT -> {
            preferencesRepository.setCustomHeightDp(null)
            preferencesRepository.setHeightPreset(KeyboardHeightPreset.NORMAL)
        }
        ResettablePreference.KEY_SIZE -> preferencesRepository.setKeySizePreset(KeySizePreset.MEDIUM)
        ResettablePreference.KEY_SPACING -> preferencesRepository.setKeySpacingPreset(KeySpacingPreset.NORMAL)
        ResettablePreference.FONT_SCALE -> preferencesRepository.setFontScalePreset(FontScalePreset.MEDIUM)
        ResettablePreference.HAPTIC -> preferencesRepository.setHapticEnabled(true)
        ResettablePreference.SOUND -> preferencesRepository.setSoundEnabled(false)
        ResettablePreference.AUTOCORRECTION ->
            preferencesRepository.setAutocorrectionLevel(AutocorrectionLevel.CONSERVATIVE)
        ResettablePreference.SWIPE_TYPING -> preferencesRepository.setSwipeTypingEnabled(true)
        ResettablePreference.SUGGESTION_BAR -> preferencesRepository.setSuggestionsEnabled(true)
    }

    suspend fun reset(scope: PersonalizationResetScope): AppResult<Unit> = when (scope) {
        PersonalizationResetScope.RANKING_ONLY -> {
            behaviorRepository.clearFeedback()
            AppResult.Success(Unit)
        }
        PersonalizationResetScope.TYPING_STATS_ONLY -> {
            behaviorRepository.clearBehaviorStats()
            AppResult.Success(Unit)
        }
        PersonalizationResetScope.RECOMMENDATIONS_ONLY -> {
            behaviorRepository.clearRecommendations()
            AppResult.Success(Unit)
        }
        PersonalizationResetScope.PERSONAL_DICTIONARY_ONLY -> {
            personalDictionaryRepository.clearAll()
        }
        PersonalizationResetScope.ALL_PERSONALIZATION -> {
            behaviorRepository.clearFeedback()
            behaviorRepository.clearBehaviorStats()
            behaviorRepository.clearRecommendations()
            preferencesRepository.setPersonalizationEnabled(true)
            preferencesRepository.setPersonalizedSuggestionsEnabled(true)
            preferencesRepository.setLearnAcceptedSuggestions(true)
            preferencesRepository.setLearnFromCorrections(true)
            preferencesRepository.setLanguagePreferenceAssistanceEnabled(true)
            preferencesRepository.setAdaptiveRecommendationsEnabled(true)
            preferencesRepository.setPersonalizedEmojiOrderingEnabled(true)
            preferencesRepository.setPreferredEmojiCategory("SMILEYS_EMOTION")
            AppResult.Success(Unit)
        }
    }

    private suspend fun applyRecommendationValue(
        type: RecommendationType,
        rawValue: String,
    ): AppResult<Unit> = when (type) {
        RecommendationType.DEFAULT_LANGUAGE ->
            preferencesRepository.setDefaultLanguageMode(LanguageMode.fromName(rawValue))
        RecommendationType.KEYBOARD_HEIGHT -> {
            preferencesRepository.setCustomHeightDp(null)
            preferencesRepository.setHeightPreset(KeyboardHeightPreset.fromName(rawValue))
        }
        RecommendationType.AUTOCORRECTION_LEVEL ->
            preferencesRepository.setAutocorrectionLevel(AutocorrectionLevel.fromName(rawValue))
        RecommendationType.SWIPE_AUTO_INSERT ->
            preferencesRepository.setSwipeAutoInsertEnabled(rawValue.toBooleanStrictOrNull() ?: true)
        RecommendationType.HAPTIC_FEEDBACK ->
            preferencesRepository.setHapticEnabled(rawValue.toBooleanStrictOrNull() ?: true)
    }
}
