package com.callisto.keys.feature.dashboard

import com.callisto.keys.core.testing.FakeImeStatusRepository
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `combines ime status and preferences into dashboard state`() = runTest {
        val imeRepo = FakeImeStatusRepository()
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val viewModel = DashboardViewModel(
            getImeActivationState = GetImeActivationStateUseCase(imeRepo),
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
        )

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.activationState.isFullyReady)

        imeRepo.setState(enabled = true, selected = true)
        prefsRepo.setHeightPreset(KeyboardHeightPreset.COMFORTABLE)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.activationState.isFullyReady)
        assertEquals(KeyboardHeightPreset.COMFORTABLE, viewModel.uiState.value.preferences.heightPreset)
    }
}
