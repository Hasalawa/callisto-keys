package com.callisto.keys.feature.personalization.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.media.repository.EmojiRepository
import com.callisto.keys.core.media.repository.GifRepository
import com.callisto.keys.core.media.repository.StickerRepository
import com.callisto.keys.core.personalization.domain.model.MediaPersonalizationSummary
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.usecase.GetPersonalizationProfileUseCase
import com.callisto.keys.core.personalization.domain.usecase.ResetPersonalizationUseCase
import com.callisto.keys.core.personalization.domain.usecase.UpdateKeyboardPreferenceUseCase
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetAdaptiveRecommendationsEnabledUseCase
import com.callisto.keys.domain.usecase.SetLanguagePreferenceAssistanceEnabledUseCase
import com.callisto.keys.domain.usecase.SetLearnAcceptedSuggestionsUseCase
import com.callisto.keys.domain.usecase.SetLearnFromCorrectionsUseCase
import com.callisto.keys.domain.usecase.SetPersonalizationEnabledUseCase
import com.callisto.keys.domain.usecase.SetPersonalizedEmojiOrderingEnabledUseCase
import com.callisto.keys.domain.usecase.SetPersonalizedSuggestionsEnabledUseCase
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class PersonalizationViewModel @Inject constructor(
    getPersonalizationProfile: GetPersonalizationProfileUseCase,
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    private val themeRepository: ThemeRepository,
    emojiRepository: EmojiRepository,
    stickerRepository: StickerRepository,
    gifRepository: GifRepository,
    private val updatePreferenceUseCase: UpdateKeyboardPreferenceUseCase,
    private val resetPersonalizationUseCase: ResetPersonalizationUseCase,
    private val setPersonalizationEnabled: SetPersonalizationEnabledUseCase,
    private val setPersonalizedSuggestionsEnabled: SetPersonalizedSuggestionsEnabledUseCase,
    private val setLearnAcceptedSuggestions: SetLearnAcceptedSuggestionsUseCase,
    private val setLearnFromCorrections: SetLearnFromCorrectionsUseCase,
    private val setLanguagePreferenceAssistanceEnabled: SetLanguagePreferenceAssistanceEnabledUseCase,
    private val setAdaptiveRecommendationsEnabled: SetAdaptiveRecommendationsEnabledUseCase,
    private val setPersonalizedEmojiOrderingEnabled: SetPersonalizedEmojiOrderingEnabledUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PersonalizationState())
    val uiState: StateFlow<PersonalizationState> = _uiState.asStateFlow()

    init {
        val mediaSummaryFlow = combine(
            emojiRepository.observeUsage(),
            stickerRepository.observeFavorites(),
            stickerRepository.observeRecent(),
            gifRepository.observeRecent(),
        ) { emojiUsage, favStickers, recentStickers, recentGifs ->
            MediaPersonalizationSummary(
                favoriteEmojiCount = emojiUsage.values.count { it.isFavorite },
                recentEmojiCount = emojiUsage.values.count { it.usageCount > 0 },
                favoriteStickerCount = favStickers.size,
                recentStickerCount = recentStickers.size,
                recentGifCount = recentGifs.size,
            )
        }

        viewModelScope.launch {
            combine(
                getPersonalizationProfile(mediaSummaryFlow),
                observeKeyboardPreferences(),
                themeRepository.observeActiveTheme(),
            ) { profile, prefs, theme ->
                Triple(profile, prefs, theme.name)
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Unable to load personalization data.")
                    }
                }
                .collect { (profile, prefs, themeName) ->
                    _uiState.update {
                        it.copy(
                            profile = profile,
                            preferences = prefs,
                            activeThemeName = themeName,
                        )
                    }
                }
        }
    }

    fun onEvent(event: PersonalizationEvent) {
        when (event) {
            is PersonalizationEvent.TogglePersonalization ->
                runAction("Personalization updated") { setPersonalizationEnabled(event.enabled) }

            is PersonalizationEvent.TogglePersonalizedSuggestions ->
                runAction("Personalized suggestions updated") { setPersonalizedSuggestionsEnabled(event.enabled) }

            is PersonalizationEvent.ToggleLearnAccepted ->
                runAction("Accepted suggestion learning updated") { setLearnAcceptedSuggestions(event.enabled) }

            is PersonalizationEvent.ToggleLearnCorrections ->
                runAction("Correction learning updated") { setLearnFromCorrections(event.enabled) }

            is PersonalizationEvent.ToggleLanguageAssistance ->
                runAction("Language assistance updated") {
                    setLanguagePreferenceAssistanceEnabled(event.enabled)
                }

            is PersonalizationEvent.ToggleAdaptiveRecommendations ->
                runAction("Adaptive recommendations updated") {
                    setAdaptiveRecommendationsEnabled(event.enabled)
                }

            is PersonalizationEvent.TogglePersonalizedEmojiOrdering ->
                runAction("Emoji ordering preference updated") {
                    setPersonalizedEmojiOrderingEnabled(event.enabled)
                }

            is PersonalizationEvent.ApproveRecommendation ->
                runAction("Applied recommendation") {
                    updatePreferenceUseCase.approveRecommendation(
                        recommendation = event.recommendation,
                        currentPreferences = _uiState.value.preferences,
                    )
                }

            is PersonalizationEvent.DismissRecommendation ->
                runAction("Dismissed recommendation") {
                    updatePreferenceUseCase.dismissRecommendation(event.recommendation)
                }

            is PersonalizationEvent.RevertRecommendation ->
                runAction("Reverted setting to previous value") {
                    updatePreferenceUseCase.revertRecommendation(event.recommendation)
                }

            is PersonalizationEvent.ResetIndividualPreference ->
                runAction("Reset ${event.preference.displayName}") {
                    updatePreferenceUseCase.resetPreference(event.preference)
                }

            is PersonalizationEvent.RequestResetScope ->
                _uiState.update { it.copy(pendingResetScope = event.scope) }

            PersonalizationEvent.DismissResetDialog ->
                _uiState.update { it.copy(pendingResetScope = null) }

            PersonalizationEvent.ConfirmResetScope -> {
                val scope = _uiState.value.pendingResetScope ?: return
                _uiState.update { it.copy(pendingResetScope = null) }
                val message = when (scope) {
                    PersonalizationResetScope.RANKING_ONLY -> "Cleared learned suggestion ranking."
                    PersonalizationResetScope.TYPING_STATS_ONLY -> "Cleared typing statistics."
                    PersonalizationResetScope.RECOMMENDATIONS_ONLY -> "Cleared adaptive recommendation history."
                    PersonalizationResetScope.PERSONAL_DICTIONARY_ONLY -> "Cleared personal dictionary."
                    PersonalizationResetScope.ALL_PERSONALIZATION -> "Reset all personalization data."
                }
                runAction(message) { resetPersonalizationUseCase(scope) }
            }

            PersonalizationEvent.ClearMessages ->
                _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
        }
    }

    private fun runAction(
        successMessage: String,
        block: suspend () -> AppResult<Unit>,
    ) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(statusMessage = successMessage, errorMessage = null)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(errorMessage = result.message, statusMessage = null)
                }
            }
        }
    }
}
