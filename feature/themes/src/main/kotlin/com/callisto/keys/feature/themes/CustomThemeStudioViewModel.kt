package com.callisto.keys.feature.themes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.model.ThemeContrastReport
import com.callisto.keys.keyboard.theme.model.ThemeContrastValidator
import com.callisto.keys.keyboard.theme.repository.BackgroundImageImporter
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomThemeStudioUiState(
    val draft: KeyboardTheme = BuiltInThemes.CallistoMidnight.copy(
        id = "custom_draft",
        name = "My Callisto Theme",
        isCustom = true,
    ),
    val isEditingExisting: Boolean = false,
    val previewLanguage: LanguageMode = LanguageMode.ENGLISH,
    val contrastReport: ThemeContrastReport = ThemeContrastValidator.evaluate(BuiltInThemes.CallistoMidnight),
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
    val deletedSuccessfully: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class CustomThemeStudioViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val themeRepository: ThemeRepository,
    private val themeManager: ThemeManager,
    private val backgroundImageImporter: BackgroundImageImporter,
) : ViewModel() {

    private val editingThemeId: String? = savedStateHandle["themeId"]
    private val sourceThemeId: String? = savedStateHandle["sourceId"]

    private var initialBaseline: KeyboardTheme = themeManager.createDraftFrom(BuiltInThemes.CallistoMidnight)

    private val _uiState = MutableStateFlow(
        CustomThemeStudioUiState(
            draft = initialBaseline,
            contrastReport = themeManager.evaluateContrast(initialBaseline),
        ),
    )
    val uiState: StateFlow<CustomThemeStudioUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = when {
                !editingThemeId.isNullOrBlank() -> {
                    val existing = themeRepository.getThemeById(editingThemeId)
                    if (existing != null && existing.isCustom) {
                        initialBaseline = existing
                        existing to true
                    } else {
                        val draft = themeManager.createDraftFrom(existing ?: BuiltInThemes.CallistoMidnight)
                        initialBaseline = draft
                        draft to false
                    }
                }
                !sourceThemeId.isNullOrBlank() -> {
                    val source = themeRepository.getThemeById(sourceThemeId) ?: BuiltInThemes.CallistoMidnight
                    val draft = themeManager.createDraftFrom(source)
                    initialBaseline = draft
                    draft to false
                }
                else -> {
                    val draft = themeManager.createDraftFrom(BuiltInThemes.CallistoMidnight)
                    initialBaseline = draft
                    draft to false
                }
            }

            _uiState.update {
                it.copy(
                    draft = loaded.first,
                    isEditingExisting = loaded.second,
                    contrastReport = themeManager.evaluateContrast(loaded.first),
                )
            }
        }
    }

    fun onPreviewLanguageSelected(mode: LanguageMode) {
        _uiState.update { it.copy(previewLanguage = mode) }
    }

    fun onNameChanged(name: String) = updateDraft { it.copy(name = name.take(36)) }

    fun onBackgroundStyleChanged(type: BackgroundStyleType) = updateDraft { draft ->
        draft.copy(
            backgroundConfig = draft.backgroundConfig.copy(
                type = type,
                patternType = if (type == BackgroundStyleType.PATTERN &&
                    draft.backgroundConfig.patternType == BackgroundPatternType.NONE
                ) {
                    BackgroundPatternType.DOT_GRID
                } else {
                    draft.backgroundConfig.patternType
                },
            ),
        )
    }

    fun onPatternChanged(pattern: BackgroundPatternType) = updateDraft { draft ->
        draft.copy(backgroundConfig = draft.backgroundConfig.copy(patternType = pattern))
    }

    fun onGradientStartColor(argb: Int) = updateDraft { draft ->
        draft.copy(backgroundConfig = draft.backgroundConfig.copy(gradientStartArgb = argb))
    }

    fun onGradientEndColor(argb: Int) = updateDraft { draft ->
        draft.copy(backgroundConfig = draft.backgroundConfig.copy(gradientEndArgb = argb))
    }

    fun onOverlayAlphaChanged(alpha: Float) = updateDraft { draft ->
        draft.copy(backgroundConfig = draft.backgroundConfig.copy(overlayAlpha = alpha.coerceIn(0.10f, 0.90f)))
    }

    fun onBackgroundPhotoPicked(uriString: String) {
        viewModelScope.launch {
            val previousImagePath = _uiState.value.draft.backgroundConfig.imagePath
            when (val res = backgroundImageImporter.importFromUri(uriString)) {
                is AppResult.Success -> {
                    if (previousImagePath != null && previousImagePath != res.value) {
                        backgroundImageImporter.deleteImportedImage(previousImagePath)
                    }
                    updateDraft { draft ->
                        draft.copy(
                            backgroundConfig = draft.backgroundConfig.copy(
                                type = BackgroundStyleType.IMAGE,
                                imagePath = res.value,
                            ),
                        )
                    }
                    _uiState.update { it.copy(statusMessage = "Background image imported locally", errorMessage = null) }
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun onClearBackgroundPhoto() {
        val oldPath = _uiState.value.draft.backgroundConfig.imagePath
        viewModelScope.launch {
            backgroundImageImporter.deleteImportedImage(oldPath)
        }
        updateDraft { draft ->
            draft.copy(
                backgroundConfig = draft.backgroundConfig.copy(
                    type = BackgroundStyleType.SOLID,
                    imagePath = null,
                ),
            )
        }
    }

    fun onKeyboardBackgroundColor(argb: Int) = updateDraft {
        it.copy(
            keyboardBackground = argb,
            backgroundConfig = it.backgroundConfig.copy(gradientStartArgb = argb),
        )
    }

    fun onKeyBackgroundColor(argb: Int) = updateDraft { it.copy(keyBackground = argb) }
    fun onPressedKeyColor(argb: Int) = updateDraft { it.copy(keyBackgroundPressed = argb) }
    fun onKeyTextColor(argb: Int) = updateDraft { it.copy(keyTextColor = argb) }
    fun onSecondaryTextColor(argb: Int) = updateDraft { it.copy(secondaryTextColor = argb) }
    fun onSpecialKeyBackgroundColor(argb: Int) = updateDraft { it.copy(specialKeyBackground = argb) }
    fun onSpecialKeyTextColor(argb: Int) = updateDraft { it.copy(specialKeyTextColor = argb) }
    fun onAccentColor(argb: Int) = updateDraft { it.copy(accentColor = argb) }
    fun onBorderColor(argb: Int) = updateDraft { it.copy(borderColor = argb) }

    fun onCornerRadiusChanged(radiusDp: Float) = updateDraft {
        it.copy(keyCornerRadius = radiusDp.coerceIn(0f, 20f))
    }

    fun onKeySpacingChanged(spacingDp: Float) = updateDraft {
        it.copy(keySpacing = spacingDp.coerceIn(2f, 12f))
    }

    fun onOpacityChanged(opacity: Float) = updateDraft {
        it.copy(keyboardOpacity = opacity.coerceIn(0.55f, 1.0f))
    }

    fun onElevationChanged(elevationDp: Float) = updateDraft {
        it.copy(keyElevation = elevationDp.coerceIn(0f, 8f))
    }

    fun onFontScaleChanged(scale: Float) = updateDraft {
        it.copy(fontScale = scale.coerceIn(0.80f, 1.35f))
    }

    fun onAutoFixContrast() = updateDraft { draft ->
        draft.copy(
            keyTextColor = ThemeContrastValidator.suggestReadableTextColor(draft.keyBackground),
            specialKeyTextColor = ThemeContrastValidator.suggestReadableTextColor(draft.specialKeyBackground),
            secondaryTextColor = ThemeContrastValidator.suggestReadableSecondaryColor(draft.keyBackground),
        )
    }

    fun onResetDraft() {
        updateDraft { initialBaseline }
        _uiState.update { it.copy(statusMessage = "Draft reset", errorMessage = null) }
    }

    fun onSaveAndApply() {
        val currentDraft = _uiState.value.draft
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            when (val saved = themeManager.saveCustomTheme(currentDraft, requireStrictContrast = true)) {
                is AppResult.Success -> {
                    themeManager.selectTheme(saved.value.id)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            draft = saved.value,
                            isEditingExisting = true,
                            savedSuccessfully = true,
                            statusMessage = "Theme saved and applied",
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSaving = false, errorMessage = saved.message) }
                }
            }
        }
    }

    fun onDeleteTheme() {
        val id = _uiState.value.draft.id
        if (!_uiState.value.isEditingExisting) return
        viewModelScope.launch {
            val imagePath = _uiState.value.draft.backgroundConfig.imagePath
            when (val res = themeManager.deleteCustomTheme(id)) {
                is AppResult.Success -> {
                    backgroundImageImporter.deleteImportedImage(imagePath)
                    _uiState.update { it.copy(deletedSuccessfully = true) }
                }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = res.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private inline fun updateDraft(transform: (KeyboardTheme) -> KeyboardTheme) {
        _uiState.update { state ->
            val updated = transform(state.draft)
            state.copy(
                draft = updated,
                contrastReport = themeManager.evaluateContrast(updated),
                errorMessage = null,
            )
        }
    }
}
