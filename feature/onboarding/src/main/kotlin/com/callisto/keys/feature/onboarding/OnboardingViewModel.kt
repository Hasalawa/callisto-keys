package com.callisto.keys.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.usecase.CompleteOnboardingUseCase
import com.callisto.keys.domain.usecase.GetImeActivationStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val activationState: ImeActivationState = ImeActivationState(isEnabled = false, isSelected = false),
    val errorMessage: String? = null,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val getImeActivationState: GetImeActivationStateUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        refreshActivationState()
        viewModelScope.launch {
            getImeActivationState.observe().collectLatest { activation ->
                _uiState.update {
                    it.copy(isLoading = false, activationState = activation)
                }
            }
        }
    }

    fun refreshActivationState() {
        val current = getImeActivationState()
        _uiState.update {
            it.copy(isLoading = false, activationState = current)
        }
    }

    fun reportActionError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun markOnboardingComplete(onFinished: () -> Unit) {
        viewModelScope.launch {
            when (val result = completeOnboarding(true)) {
                is AppResult.Success -> onFinished()
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = result.message) }
            }
        }
    }
}
