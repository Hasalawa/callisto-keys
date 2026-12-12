package com.callisto.keys.feature.onboarding

import com.callisto.keys.core.testing.FakeImeStatusRepository
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.usecase.CompleteOnboardingUseCase
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `observes activation changes and persists onboarding completion`() = runTest {
        val imeRepo = FakeImeStatusRepository()
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val viewModel = OnboardingViewModel(
            getImeActivationState = GetImeActivationStateUseCase(imeRepo),
            completeOnboarding = CompleteOnboardingUseCase(prefsRepo),
        )

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.activationState.isFullyReady)

        imeRepo.setState(enabled = true, selected = true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.activationState.isFullyReady)

        var navigated = false
        viewModel.markOnboardingComplete { navigated = true }
        advanceUntilIdle()

        assertTrue(navigated)
        assertTrue(prefsRepo.preferences.first().onboardingCompleted)
    }
}
