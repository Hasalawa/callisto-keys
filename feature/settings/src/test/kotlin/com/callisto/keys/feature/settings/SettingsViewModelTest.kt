package com.callisto.keys.feature.settings

import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLayoutUseCase
import com.callisto.keys.domain.usecase.UpdateHapticFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardHeightUseCase
import com.callisto.keys.domain.usecase.UpdateSoundFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateThemeModeUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `updates sound haptic height theme and surfaces write failures`() = runTest {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val viewModel = SettingsViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            updateSoundFeedback = UpdateSoundFeedbackUseCase(prefsRepo),
            updateHapticFeedback = UpdateHapticFeedbackUseCase(prefsRepo),
            updateKeyboardHeight = UpdateKeyboardHeightUseCase(prefsRepo),
            updateDefaultLayout = UpdateDefaultLayoutUseCase(prefsRepo),
            updateThemeMode = UpdateThemeModeUseCase(prefsRepo),
        )

        advanceUntilIdle()

        viewModel.onSoundToggled(true)
        viewModel.onHapticToggled(false)
        viewModel.onHeightSelected(KeyboardHeightPreset.TALL)
        viewModel.onThemeSelected(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST)
        advanceUntilIdle()

        val prefs = viewModel.uiState.value.preferences
        assertTrue(prefs.soundEnabled)
        assertEquals(false, prefs.hapticEnabled)
        assertEquals(KeyboardHeightPreset.TALL, prefs.heightPreset)
        assertEquals(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST, prefs.themeMode)
        assertNull(viewModel.uiState.value.errorMessage)

        prefsRepo.failNextWrite = true
        viewModel.onSoundToggled(false)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
    }
}
