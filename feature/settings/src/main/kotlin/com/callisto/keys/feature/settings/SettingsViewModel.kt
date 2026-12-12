package com.callisto.keys.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.UpdateDefaultLayoutUseCase
import com.callisto.keys.domain.usecase.UpdateHapticFeedbackUseCase
import com.callisto.keys.domain.usecase.UpdateKeyboardHeightUseCase
import com.callisto.keys.domain.usecase.UpdateSoundFeedbackUseCase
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
