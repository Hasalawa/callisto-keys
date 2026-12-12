package com.callisto.keys.feature.settings

import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.privacy.AIPrivacyManager
import com.callisto.keys.core.ai.provider.DisabledAIProvider
import com.callisto.keys.core.ai.repository.DefaultSuggestionRepository
import com.callisto.keys.core.testing.FakeBackgroundImageImporter
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.FakeTimeProvider
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.AutocorrectionLevel
import com.callisto.keys.domain.model.FontScalePreset
import com.callisto.keys.domain.model.HapticStrength
import com.callisto.keys.domain.model.KeyShapePreset
import com.callisto.keys.domain.model.KeySizePreset
import com.callisto.keys.domain.model.KeySpacingPreset
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.model.SoundLevel
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.ResetCustomizationToDefaultsUseCase
import com.callisto.keys.domain.usecase.SetAiAutocorrectionEnabledUseCase
import com.callisto.keys.domain.usecase.SetAiSuggestionsEnabledUseCase
import com.callisto.keys.domain.usecase.SetAllowRemoteAiProcessingUseCase
import com.callisto.keys.domain.usecase.SetAutocorrectionLevelUseCase
import com.callisto.keys.domain.usecase.SetDisableRemoteForSensitiveContextsUseCase
import com.callisto.keys.domain.usecase.SetGrammarAssistanceEnabledUseCase
import com.callisto.keys.domain.usecase.SetNextWordPredictionEnabledUseCase
import com.callisto.keys.domain.usecase.SetSentenceImprovementEnabledUseCase
import com.callisto.keys.domain.usecase.SetSuggestionCountUseCase
import com.callisto.keys.domain.usecase.UpdateCustomBackgroundImageUseCase
import com.callisto.keys.domain.usecase.UpdateCustomHeightDpUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLanguageModeUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLayoutUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultSinhalaInputMethodUseCase
import com.callisto.keys.domain.usecase.UpdateFallingFlowersEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateFallingHeartsEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateFontScalePresetUseCase
import com.callisto.keys.domain.usecase.UpdateHapticFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateHapticStrengthUseCase
import com.callisto.keys.domain.usecase.UpdateKeyPressPreviewEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateKeyShapePresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeySizePresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeySpacingPresetUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardHeightUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardWidthPercentUseCase
import com.callisto.keys.domain.usecase.UpdatePhoneticCommitTopSuggestionOnSpaceUseCase
import com.callisto.keys.domain.usecase.UpdateRememberLastLanguageUseCase
import com.callisto.keys.domain.usecase.UpdateRememberSelectedThemeUseCase
import com.callisto.keys.domain.usecase.UpdateSinhalaPhoneticEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateSoundFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateSoundLevelUseCase
import com.callisto.keys.domain.usecase.UpdateSuggestionsEnabledUseCase
import com.callisto.keys.domain.usecase.UpdateThemeModeUseCase
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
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
    fun `updates Phase 3 and Phase 4 customization preferences resets cleanly and reports failures`() = runTest {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        val themeRepo = InMemoryThemeRepository()
        val themeManager = ThemeManager(themeRepo, FakeTimeProvider())
        val imageImporter = FakeBackgroundImageImporter()

        val suggestionRepo = DefaultSuggestionRepository(
            aiProvider = DisabledAIProvider(),
            cache = SuggestionCache(),
            privacyManager = AIPrivacyManager(),
        )

        val viewModel = SettingsViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            themeManager = themeManager,
            backgroundImageImporter = imageImporter,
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
            updateRememberSelectedTheme = UpdateRememberSelectedThemeUseCase(prefsRepo),
            updateCustomHeightDp = UpdateCustomHeightDpUseCase(prefsRepo),
            updateKeySizePreset = UpdateKeySizePresetUseCase(prefsRepo),
            updateKeySpacingPreset = UpdateKeySpacingPresetUseCase(prefsRepo),
            updateKeyboardWidthPercent = UpdateKeyboardWidthPercentUseCase(prefsRepo),
            updateKeyShapePreset = UpdateKeyShapePresetUseCase(prefsRepo),
            updateFontScalePreset = UpdateFontScalePresetUseCase(prefsRepo),
            updateKeyPressPreviewEnabled = UpdateKeyPressPreviewEnabledUseCase(prefsRepo),
            updateFallingFlowersEnabled = UpdateFallingFlowersEnabledUseCase(prefsRepo),
            updateFallingHeartsEnabled = UpdateFallingHeartsEnabledUseCase(prefsRepo),
            updateHapticStrength = UpdateHapticStrengthUseCase(prefsRepo),
            updateSoundLevel = UpdateSoundLevelUseCase(prefsRepo),
            updateCustomBackgroundImage = UpdateCustomBackgroundImageUseCase(prefsRepo),
            resetCustomizationToDefaults = ResetCustomizationToDefaultsUseCase(prefsRepo),
            setAiSuggestionsEnabled = SetAiSuggestionsEnabledUseCase(prefsRepo),
            setNextWordPredictionEnabled = SetNextWordPredictionEnabledUseCase(prefsRepo),
            setGrammarAssistanceEnabled = SetGrammarAssistanceEnabledUseCase(prefsRepo),
            setSentenceImprovementEnabled = SetSentenceImprovementEnabledUseCase(prefsRepo),
            setAiAutocorrectionEnabled = SetAiAutocorrectionEnabledUseCase(prefsRepo),
            setAutocorrectionLevel = SetAutocorrectionLevelUseCase(prefsRepo),
            setSuggestionCount = SetSuggestionCountUseCase(prefsRepo),
            setAllowRemoteAiProcessing = SetAllowRemoteAiProcessingUseCase(prefsRepo),
            setDisableRemoteForSensitiveContexts = SetDisableRemoteForSensitiveContextsUseCase(prefsRepo),
            suggestionRepository = suggestionRepo,
        )

        advanceUntilIdle()

        viewModel.onSoundLevelSelected(SoundLevel.HIGH)
        viewModel.onHapticStrengthSelected(HapticStrength.STRONG)
        viewModel.onCustomHeightChanged(270)
        viewModel.onKeySizeSelected(KeySizePreset.LARGE)
        viewModel.onKeySpacingSelected(KeySpacingPreset.WIDE)
        viewModel.onKeyboardWidthChanged(92)
        viewModel.onKeyShapeSelected(KeyShapePreset.SQUARED)
        viewModel.onFontScaleSelected(FontScalePreset.LARGE)
        viewModel.onKeyPressPreviewToggled(false)
        viewModel.onFallingFlowersToggled(false)
        viewModel.onFallingHeartsToggled(false)
        viewModel.onThemeSelected(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST)
        viewModel.onDefaultLanguageSelected(LanguageMode.SINHALA_PHONETIC)
        viewModel.onDefaultSinhalaInputMethodSelected(SinhalaInputMethod.DIRECT)
        viewModel.onSinhalaPhoneticToggled(false)
        viewModel.onSuggestionsToggled(false)
        viewModel.onRememberLastLanguageToggled(false)
        viewModel.onPhoneticCommitTopSuggestionToggled(true)
        viewModel.onRememberSelectedThemeToggled(false)
        viewModel.onGlobalBackgroundImagePicked("content://picker/bg")
        viewModel.onAiSuggestionsToggled(false)
        viewModel.onNextWordPredictionToggled(false)
        viewModel.onGrammarAssistanceToggled(false)
        viewModel.onSentenceImprovementToggled(false)
        viewModel.onAiAutocorrectionToggled(true)
        viewModel.onAutocorrectionLevelSelected(AutocorrectionLevel.BALANCED)
        viewModel.onSuggestionCountChanged(5)
        viewModel.onAllowRemoteAiProcessingToggled(true)
        viewModel.onDisableRemoteForSensitiveContextsToggled(false)
        advanceUntilIdle()

        val prefs = viewModel.uiState.value.preferences
        assertFalse(prefs.aiSuggestionsEnabled)
        assertFalse(prefs.nextWordPredictionEnabled)
        assertFalse(prefs.grammarAssistanceEnabled)
        assertFalse(prefs.sentenceImprovementEnabled)
        assertTrue(prefs.aiAutocorrectionEnabled)
        assertEquals(AutocorrectionLevel.BALANCED, prefs.autocorrectionLevel)
        assertEquals(5, prefs.suggestionCount)
        assertTrue(prefs.allowRemoteAiProcessing)
        assertFalse(prefs.disableRemoteForSensitiveContexts)
        viewModel.onClearSuggestionCache()
        assertEquals("Suggestion cache cleared", viewModel.uiState.value.statusMessage)
        assertTrue(prefs.soundEnabled)
        assertEquals(SoundLevel.HIGH, prefs.soundLevel)
        assertEquals(HapticStrength.STRONG, prefs.hapticStrength)
        assertEquals(270, prefs.effectiveHeightDp)
        assertEquals(KeySizePreset.LARGE, prefs.keySizePreset)
        assertEquals(KeySpacingPreset.WIDE, prefs.keySpacingPreset)
        assertEquals(92, prefs.keyboardWidthPercent)
        assertEquals(KeyShapePreset.SQUARED, prefs.keyShapePreset)
        assertEquals(FontScalePreset.LARGE, prefs.fontScalePreset)
        assertFalse(prefs.keyPressPreviewEnabled)
        assertFalse(prefs.fallingFlowersEnabled)
        assertFalse(prefs.fallingHeartsEnabled)
        assertFalse(prefs.rememberSelectedTheme)
        assertNotNull(prefs.customBackgroundImagePath)
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.onRestoreAllDefaults()
        advanceUntilIdle()
        val resetPrefs = viewModel.uiState.value.preferences
        assertEquals(KeyboardHeightPreset.NORMAL, resetPrefs.heightPreset)
        assertTrue(resetPrefs.fallingFlowersEnabled)
        assertTrue(resetPrefs.fallingHeartsEnabled)
        assertNull(resetPrefs.customBackgroundImagePath)
        assertEquals(100, resetPrefs.keyboardWidthPercent)

        prefsRepo.failNextWrite = true
        viewModel.onSoundToggled(true)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
    }
}
