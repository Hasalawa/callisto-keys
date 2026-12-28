package com.callisto.keys.feature.settings.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetSwipeAutoInsertEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeCandidateCountUseCase
import com.callisto.keys.domain.usecase.SetSwipeEnglishEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeMinDistanceDpUseCase
import com.callisto.keys.domain.usecase.SetSwipeSensitivityUseCase
import com.callisto.keys.domain.usecase.SetSwipeSinhalaExperimentalEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeSmoothingLevelUseCase
import com.callisto.keys.domain.usecase.SetSwipeTrailEnabledUseCase
import com.callisto.keys.domain.usecase.SetSwipeTypingEnabledUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SwipeSettingsUiState(
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val errorMessage: String? = null,
)

@HiltViewModel
class SwipeSettingsViewModel @Inject constructor(
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    private val setSwipeTypingEnabled: SetSwipeTypingEnabledUseCase,
    private val setSwipeTrailEnabled: SetSwipeTrailEnabledUseCase,
    private val setSwipeSensitivity: SetSwipeSensitivityUseCase,
    private val setSwipeMinDistanceDp: SetSwipeMinDistanceDpUseCase,
    private val setSwipeSmoothingLevel: SetSwipeSmoothingLevelUseCase,
    private val setSwipeCandidateCount: SetSwipeCandidateCountUseCase,
    private val setSwipeAutoInsertEnabled: SetSwipeAutoInsertEnabledUseCase,
    private val setSwipeEnglishEnabled: SetSwipeEnglishEnabledUseCase,
    private val setSwipeSinhalaExperimentalEnabled: SetSwipeSinhalaExperimentalEnabledUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SwipeSettingsUiState())
    val uiState: StateFlow<SwipeSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeKeyboardPreferences()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(errorMessage = throwable.message ?: "Unable to load swipe settings")
                    }
                }
                .collect { prefs ->
                    _uiState.update { it.copy(preferences = prefs) }
                }
        }
    }

    fun onSwipeTypingToggled(enabled: Boolean) = runUpdate { setSwipeTypingEnabled(enabled) }

    fun onSwipeTrailToggled(enabled: Boolean) = runUpdate { setSwipeTrailEnabled(enabled) }

    fun onSensitivitySelected(sensitivity: SwipeSensitivity) = runUpdate { setSwipeSensitivity(sensitivity) }

    fun onMinDistanceChanged(distanceDp: Int) = runUpdate { setSwipeMinDistanceDp(distanceDp.coerceIn(20, 64)) }

    fun onSmoothingLevelSelected(level: SwipeSmoothingLevel) = runUpdate { setSwipeSmoothingLevel(level) }

    fun onCandidateCountChanged(count: Int) = runUpdate { setSwipeCandidateCount(count.coerceIn(1, 5)) }

    fun onAutoInsertToggled(enabled: Boolean) = runUpdate { setSwipeAutoInsertEnabled(enabled) }

    fun onEnglishSwipeToggled(enabled: Boolean) = runUpdate { setSwipeEnglishEnabled(enabled) }

    fun onSinhalaExperimentalToggled(enabled: Boolean) =
        runUpdate { setSwipeSinhalaExperimentalEnabled(enabled) }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun runUpdate(block: suspend () -> AppResult<Unit>) {
        viewModelScope.launch {
            when (val result = block()) {
                is AppResult.Success -> _uiState.update { it.copy(errorMessage = null) }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = result.message) }
            }
        }
    }
}
