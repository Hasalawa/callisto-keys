package com.callisto.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainAppUiState(
    val isReady: Boolean = false,
    val themeMode: KeyboardThemeMode = KeyboardThemeMode.CALLISTO_GRAPHITE,
    val activeTheme: KeyboardTheme = BuiltInThemes.CallistoMidnight,
    val onboardingCompleted: Boolean = false,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    themeRepository: ThemeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainAppUiState())
    val uiState: StateFlow<MainAppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                observeKeyboardPreferences(),
                themeRepository.observeActiveTheme(),
            ) { prefs, activeTheme ->
                prefs to activeTheme
            }.collect { (prefs, activeTheme) ->
                _uiState.update {
                    it.copy(
                        isReady = true,
                        themeMode = prefs.themeMode,
                        activeTheme = activeTheme,
                        onboardingCompleted = prefs.onboardingCompleted,
                    )
                }
            }
        }
    }
}
