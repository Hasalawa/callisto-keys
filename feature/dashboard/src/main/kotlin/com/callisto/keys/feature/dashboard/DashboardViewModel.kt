package com.callisto.keys.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = true,
    val activationState: ImeActivationState = ImeActivationState(isEnabled = false, isSelected = false),
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val errorMessage: String? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getImeActivationState: GetImeActivationStateUseCase,
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(activationState = getImeActivationState()),
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                observeKeyboardPreferences(),
                getImeActivationState.observe(),
            ) { prefs, activation ->
                prefs to activation
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load keyboard dashboard state.",
                        )
                    }
                }
                .collect { (prefs, activation) ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            preferences = prefs,
                            activationState = activation,
                        )
                    }
                }
        }
    }

    fun refreshStatus() {
        val activation = getImeActivationState()
        _uiState.update { it.copy(activationState = activation) }
    }

    fun reportActionError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
