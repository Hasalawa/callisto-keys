package com.callisto.keys.feature.personalization

import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.media.repository.InMemoryEmojiRepository
import com.callisto.keys.core.media.repository.InMemoryGifRepository
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.personalization.domain.engine.AdaptiveSettingsManager
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEngine
import com.callisto.keys.core.personalization.domain.engine.PersonalizationEventProcessor
import com.callisto.keys.core.personalization.domain.engine.PersonalizationPolicy
import com.callisto.keys.core.personalization.domain.engine.SuggestionRankingPersonalizer
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.repository.InMemoryTypingBehaviorRepository
import com.callisto.keys.core.personalization.domain.usecase.GetPersonalizationProfileUseCase
import com.callisto.keys.core.personalization.domain.usecase.ResetPersonalizationUseCase
import com.callisto.keys.core.personalization.domain.usecase.UpdateKeyboardPreferenceUseCase
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetAdaptiveRecommendationsEnabledUseCase
import com.callisto.keys.domain.usecase.SetLanguagePreferenceAssistanceEnabledUseCase
import com.callisto.keys.domain.usecase.SetLearnAcceptedSuggestionsUseCase
import com.callisto.keys.domain.usecase.SetLearnFromCorrectionsUseCase
import com.callisto.keys.domain.usecase.SetPersonalizationEnabledUseCase
import com.callisto.keys.domain.usecase.SetPersonalizedEmojiOrderingEnabledUseCase
import com.callisto.keys.domain.usecase.SetPersonalizedSuggestionsEnabledUseCase
import com.callisto.keys.feature.personalization.presentation.PersonalizationEvent
import com.callisto.keys.feature.personalization.presentation.PersonalizationViewModel
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PersonalizationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun reflectsAccurateInsightsTogglesLearningControlsAndResetsSafely() = runTest {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val behaviorRepo = InMemoryTypingBehaviorRepository()
        val dictRepo = InMemoryPersonalDictionaryRepository()
        val emojiRepo = InMemoryEmojiRepository()
        val stickerRepo = InMemoryStickerRepository()
        val gifRepo = InMemoryGifRepository()
        val themeRepo = mockk<ThemeRepository> {
            every { observeActiveTheme() } returns flowOf(BuiltInThemes.CallistoMidnight)
        }
        val time = object : TimeProvider {
            override fun currentTimeMillis(): Long = 1_700_000_000_000L
            override fun elapsedRealtimeMillis(): Long = 1000L
        }
        val norm = SinhalaNormalizationService()
        val engine = PersonalizationEngine(
            eventProcessor = PersonalizationEventProcessor(behaviorRepo, PersonalizationPolicy(norm), time),
            rankingPersonalizer = SuggestionRankingPersonalizer(behaviorRepo, norm, time),
            adaptiveSettingsManager = AdaptiveSettingsManager(time),
            behaviorRepository = behaviorRepo,
            preferencesRepository = prefsRepo,
            personalDictionaryRepository = dictRepo,
            timeProvider = time,
        )

        dictRepo.addWord("Callisto", "en")
        emojiRepo.toggleFavorite("😊", "😊", 1000L)
        behaviorRepo.recordFeedbackIncrement("hello", "en", acceptedDelta = 4, timestampMs = 1000L)

        val vm = PersonalizationViewModel(
            getPersonalizationProfile = GetPersonalizationProfileUseCase(engine),
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            themeRepository = themeRepo,
            emojiRepository = emojiRepo,
            stickerRepository = stickerRepo,
            gifRepository = gifRepo,
            updatePreferenceUseCase = UpdateKeyboardPreferenceUseCase(engine),
            resetPersonalizationUseCase = ResetPersonalizationUseCase(engine),
            setPersonalizationEnabled = SetPersonalizationEnabledUseCase(prefsRepo),
            setPersonalizedSuggestionsEnabled = SetPersonalizedSuggestionsEnabledUseCase(prefsRepo),
            setLearnAcceptedSuggestions = SetLearnAcceptedSuggestionsUseCase(prefsRepo),
            setLearnFromCorrections = SetLearnFromCorrectionsUseCase(prefsRepo),
            setLanguagePreferenceAssistanceEnabled = SetLanguagePreferenceAssistanceEnabledUseCase(prefsRepo),
            setAdaptiveRecommendationsEnabled = SetAdaptiveRecommendationsEnabledUseCase(prefsRepo),
            setPersonalizedEmojiOrderingEnabled = SetPersonalizedEmojiOrderingEnabledUseCase(prefsRepo),
        )
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.profile.personalDictionaryCount)
        assertEquals(1, vm.uiState.value.profile.mediaSummary.favoriteEmojiCount)
        assertEquals(4, vm.uiState.value.profile.stats.totalAcceptedSuggestions)

        vm.onEvent(PersonalizationEvent.TogglePersonalizedSuggestions(false))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.preferences.personalizedSuggestionsEnabled)

        vm.onEvent(PersonalizationEvent.RequestResetScope(PersonalizationResetScope.RANKING_ONLY))
        vm.onEvent(PersonalizationEvent.ConfirmResetScope)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.profile.trackedFeedbackEntryCount)
        assertEquals(1, vm.uiState.value.profile.personalDictionaryCount)
    }
}
