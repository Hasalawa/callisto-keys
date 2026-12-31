package com.callisto.keys.feature.onboarding

import com.callisto.keys.core.testing.FakeImeStatusRepository
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.usecase.CompleteOnboardingUseCase
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLanguageModeUseCase
import com.callisto.keys.domain.usecase.UpdateSelectedThemeIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `observes activation changes and persists onboarding completion language and theme`() = runTest {
        val imeRepo = FakeImeStatusRepository()
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val viewModel = OnboardingViewModel(
            getImeActivationState = GetImeActivationStateUseCase(imeRepo),
            completeOnboarding = CompleteOnboardingUseCase(prefsRepo),
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            updateDefaultLanguageMode = UpdateDefaultLanguageModeUseCase(prefsRepo),
            updateSelectedThemeId = UpdateSelectedThemeIdUseCase(prefsRepo),
        )

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.activationState.isFullyReady)

        imeRepo.setState(enabled = true, selected = true)
        viewModel.selectDefaultLanguage(LanguageMode.SINHALA_PHONETIC)
        viewModel.selectStarterTheme("arctic_blue")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.activationState.isFullyReady)
        assertEquals(LanguageMode.SINHALA_PHONETIC, viewModel.uiState.value.selectedLanguageMode)
        assertEquals("arctic_blue", viewModel.uiState.value.selectedThemeId)

        var navigated = false
        viewModel.markOnboardingComplete { navigated = true }
        advanceUntilIdle()

        val persisted = prefsRepo.preferences.first()
        assertTrue(navigated)
        assertTrue(persisted.onboardingCompleted)
        assertEquals(LanguageMode.SINHALA_PHONETIC, persisted.defaultLanguageMode)
        assertEquals("arctic_blue", persisted.selectedThemeId)
    }
}
