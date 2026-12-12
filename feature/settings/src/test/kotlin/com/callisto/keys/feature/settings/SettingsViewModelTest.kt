package com.callisto.keys.feature.settings

import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLanguageModeUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLayoutUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultSinhalaInputMethodUseCase
import com.callisto.keys.domain.usecase.UpdateHapticFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardHeightUseCase
import com.callisto.keys.domain.usecase.UpdatePhoneticCommitTopSuggestionOnSpaceUseCase
import com.callisto.keys.domain.usecase.UpdateRememberLastLanguageUseCase
import com.callisto.keys.domain.usecase.UpdateSinhalaPhoneticEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateSoundFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateSuggestionsEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateThemeModeUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `updates feedback, layout, theme, and Sinhala language settings cleanly`() = runTest {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val viewModel = SettingsViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            updateSoundFeedback = UpdateSoundFeedbackUseCase(prefsRepo),
            updateHapticFeedback = UpdateHapticFeedbackUseCase(prefsRepo),
            updateKeyboardHeight = UpdateKeyboardHeightUseCase(prefsRepo),
            updateDefaultLayout = UpdateDefaultLayoutUseCase(prefsRepo),
            updateThemeMode = UpdateThemeModeUseCase(prefsRepo),
            updateDefaultLanguageMode = UpdateDefaultLanguageModeUseCase(prefsRepo),
            updateDefaultSinhalaInputMethod = UpdateDefaultSinhalaInputMethodUseCase(prefsRepo),
            updateSinhalaPhoneticEnabled = UpdateSinhalaPhoneticEnabledUseCase(prefsRepo),
            updateSuggestionsEnabled = UpdateSuggestionsEnabledUseCase(prefsRepo),
            updateRememberLastLanguage = UpdateRememberLastLanguageUseCase(prefsRepo),
            updatePhoneticCommitTopSuggestionOnSpace = UpdatePhoneticCommitTopSuggestionOnSpaceUseCase(prefsRepo),
        )

        advanceUntilIdle()

        viewModel.onSoundToggled(true)
        viewModel.onHapticToggled(false)
        viewModel.onHeightSelected(KeyboardHeightPreset.TALL)
        viewModel.onThemeSelected(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST)
        viewModel.onDefaultLanguageSelected(LanguageMode.SINHALA_PHONETIC)
        viewModel.onDefaultSinhalaInputMethodSelected(SinhalaInputMethod.DIRECT)
        viewModel.onSinhalaPhoneticToggled(false)
        viewModel.onSuggestionsToggled(false)
        viewModel.onRememberLastLanguageToggled(false)
        viewModel.onPhoneticCommitTopSuggestionToggled(true)
        advanceUntilIdle()

        val prefs = viewModel.uiState.value.preferences
        assertTrue(prefs.soundEnabled)
        assertFalse(prefs.hapticEnabled)
        assertEquals(KeyboardHeightPreset.TALL, prefs.heightPreset)
        assertEquals(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST, prefs.themeMode)
        assertEquals(LanguageMode.SINHALA_PHONETIC, prefs.defaultLanguageMode)
        assertEquals(SinhalaInputMethod.DIRECT, prefs.defaultSinhalaInputMethod)
        assertFalse(prefs.sinhalaPhoneticEnabled)
        assertFalse(prefs.suggestionsEnabled)
        assertFalse(prefs.rememberLastLanguage)
        assertTrue(prefs.phoneticCommitTopSuggestionOnSpace)
        assertNull(viewModel.uiState.value.errorMessage)

        prefsRepo.failNextWrite = true
        viewModel.onSoundToggled(false)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
    }
}
