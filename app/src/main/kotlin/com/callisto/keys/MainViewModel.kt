package com.callisto.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainAppUiState(
    val isReady: Boolean = false,
    val themeMode: KeyboardThemeMode = KeyboardThemeMode.CALLISTO_GRAPHITE,
    val onboardingCompleted: Boolean = false,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainAppUiState())
    val uiState: StateFlow<MainAppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeKeyboardPreferences().collect { prefs ->
                _uiState.update {
                    it.copy(
                        isReady = true,
                        themeMode = prefs.themeMode,
                        onboardingCompleted = prefs.onboardingCompleted,
                    )
                }
            }
        }
    }
}
