package com.callisto.keys.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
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
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val errorMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    private val updateSoundFeedback: UpdateSoundFeedbackUseCase,
    private val updateHapticFeedback: UpdateHapticFeedbackUseCase,
    private val updateKeyboardHeight: UpdateKeyboardHeightUseCase,
    private val updateDefaultLayout: UpdateDefaultLayoutUseCase,
    private val updateThemeMode: UpdateThemeModeUseCase,
    private val updateDefaultLanguageMode: UpdateDefaultLanguageModeUseCase,
    private val updateDefaultSinhalaInputMethod: UpdateDefaultSinhalaInputMethodUseCase,
    private val updateSinhalaPhoneticEnabled: UpdateSinhalaPhoneticEnabledUseCase,
    private val updateSuggestionsEnabled: UpdateSuggestionsEnabledUseCase,
    private val updateRememberLastLanguage: UpdateRememberLastLanguageUseCase,
    private val updatePhoneticCommitTopSuggestionOnSpace: UpdatePhoneticCommitTopSuggestionOnSpaceUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeKeyboardPreferences()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to read keyboard preferences.",
                        )
                    }
                }
                .collect { prefs ->
                    _uiState.update {
                        it.copy(isLoading = false, preferences = prefs)
                    }
                }
        }
    }

    fun onSoundToggled(enabled: Boolean) = runMutation {
        updateSoundFeedback(enabled)
    }

    fun onHapticToggled(enabled: Boolean) = runMutation {
        updateHapticFeedback(enabled)
    }

    fun onHeightSelected(preset: KeyboardHeightPreset) = runMutation {
        updateKeyboardHeight(preset)
    }

    fun onDefaultLayoutSelected(layout: DefaultKeyboardLayout) = runMutation {
        updateDefaultLayout(layout)
    }

    fun onThemeSelected(mode: KeyboardThemeMode) = runMutation {
        updateThemeMode(mode)
    }

    fun onDefaultLanguageSelected(mode: LanguageMode) = runMutation {
        updateDefaultLanguageMode(mode)
    }

    fun onDefaultSinhalaInputMethodSelected(method: SinhalaInputMethod) = runMutation {
        updateDefaultSinhalaInputMethod(method)
    }

    fun onSinhalaPhoneticToggled(enabled: Boolean) = runMutation {
        updateSinhalaPhoneticEnabled(enabled)
    }

    fun onSuggestionsToggled(enabled: Boolean) = runMutation {
        updateSuggestionsEnabled(enabled)
    }

    fun onRememberLastLanguageToggled(enabled: Boolean) = runMutation {
        updateRememberLastLanguage(enabled)
    }

    fun onPhoneticCommitTopSuggestionToggled(enabled: Boolean) = runMutation {
        updatePhoneticCommitTopSuggestionOnSpace(enabled)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun runMutation(block: suspend () -> AppResult<Unit>) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> _uiState.update { it.copy(errorMessage = null) }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = result.message) }
            }
        }
    }
}
