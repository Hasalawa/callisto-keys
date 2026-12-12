package com.callisto.keys.feature.dashboard

import com.callisto.keys.core.testing.FakeImeStatusRepository
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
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
    fun `combines ime status preferences and active theme into dashboard state`() = runTest {
        val imeRepo = FakeImeStatusRepository()
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val themeRepo = InMemoryThemeRepository()
        val viewModel = DashboardViewModel(
            getImeActivationState = GetImeActivationStateUseCase(imeRepo),
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            themeRepository = themeRepo,
        )

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.activationState.isFullyReady)
        assertEquals(BuiltInThemes.DEFAULT_THEME_ID, viewModel.uiState.value.activeTheme.id)

        imeRepo.setState(enabled = true, selected = true)
        prefsRepo.setHeightPreset(KeyboardHeightPreset.COMFORTABLE)
        themeRepo.selectTheme(BuiltInThemes.MinimalLight.id)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.activationState.isFullyReady)
        assertEquals(KeyboardHeightPreset.COMFORTABLE, viewModel.uiState.value.preferences.heightPreset)
        assertEquals(BuiltInThemes.MinimalLight.id, viewModel.uiState.value.activeTheme.id)
    }
}
