package com.callisto.keys.feature.themes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.model.ThemeCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ThemeFilterCategory(val displayName: String, val mapped: ThemeCategory?) {
    ALL("All", null),
    DARK("Dark", ThemeCategory.DARK),
    LIGHT("Light", ThemeCategory.LIGHT),
    MINIMAL("Minimal", ThemeCategory.MINIMAL),
    COLORFUL("Colorful", ThemeCategory.COLORFUL),
    CUSTOM("Custom", ThemeCategory.CUSTOM),
}

data class ThemeStoreUiState(
    val isLoading: Boolean = true,
    val allThemes: List<KeyboardTheme> = BuiltInThemes.all,
    val activeThemeId: String = BuiltInThemes.DEFAULT_THEME_ID,
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val searchQuery: String = "",
    val selectedCategory: ThemeFilterCategory = ThemeFilterCategory.ALL,
    val previewedTheme: KeyboardTheme? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
) {
    val filteredBuiltInThemes: List<KeyboardTheme>
        get() = allThemes.filter { !it.isCustom && matchesFilter(it) }

    val filteredCustomThemes: List<KeyboardTheme>
        get() = allThemes.filter { it.isCustom && matchesFilter(it) }

    private fun matchesFilter(theme: KeyboardTheme): Boolean {
        val catOk = selectedCategory.mapped == null || theme.category == selectedCategory.mapped
        val q = searchQuery.trim()
        val queryOk = q.isEmpty() ||
            theme.name.contains(q, ignoreCase = true) ||
            theme.description.contains(q, ignoreCase = true)
        return catOk && queryOk
    }
}

@HiltViewModel
class ThemeStoreViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ThemeStoreUiState())
    val uiState: StateFlow<ThemeStoreUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                themeManager.allThemes,
                themeManager.activeTheme,
                observeKeyboardPreferences(),
            ) { all, active, prefs ->
                Triple(all, active, prefs)
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to load keyboard themes.",
                        )
                    }
                }
                .collect { (all, active, prefs) ->
                    _uiState.update { state ->
                        val refreshedPreview = state.previewedTheme?.let { preview ->
                            all.firstOrNull { it.id == preview.id }
                        }
                        state.copy(
                            isLoading = false,
                            allThemes = all,
                            activeThemeId = active.id,
                            preferences = prefs,
                            previewedTheme = refreshedPreview,
                        )
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(category: ThemeFilterCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onOpenPreview(theme: KeyboardTheme) {
        _uiState.update { it.copy(previewedTheme = theme) }
    }

    fun onDismissPreview() {
        _uiState.update { it.copy(previewedTheme = null) }
    }

    fun onApplyTheme(themeId: String) {
        viewModelScope.launch {
            when (val res = themeManager.selectTheme(themeId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        previewedTheme = null,
                        statusMessage = "Theme applied immediately",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onDuplicateTheme(theme: KeyboardTheme) {
        viewModelScope.launch {
            when (val res = themeManager.duplicateTheme(theme)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        statusMessage = "Created '${res.value.name}'",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onDeleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            when (val res = themeManager.deleteCustomTheme(themeId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        previewedTheme = null,
                        statusMessage = "Custom theme deleted",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onRestoreBuiltInDefault() {
        viewModelScope.launch {
            when (val res = themeManager.restoreDefaults()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        previewedTheme = null,
                        statusMessage = "Restored Callisto Midnight default",
                        errorMessage = null,
                    )
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
