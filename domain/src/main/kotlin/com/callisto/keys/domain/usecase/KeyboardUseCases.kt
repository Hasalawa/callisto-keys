package com.callisto.keys.domain.usecase

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import com.callisto.keys.domain.repository.ImeStatusRepository
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveKeyboardPreferencesUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    operator fun invoke(): Flow<KeyboardPreferences> = repository.preferences
}

class UpdateSoundFeedbackUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSoundEnabled(enabled)
}

class UpdateHapticFeedbackUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setHapticEnabled(enabled)
}

class UpdateKeyboardHeightUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(preset: KeyboardHeightPreset): AppResult<Unit> =
        repository.setHeightPreset(preset)
}

class UpdateDefaultLayoutUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(layout: DefaultKeyboardLayout): AppResult<Unit> =
        repository.setDefaultLayout(layout)
}

class UpdateThemeModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: KeyboardThemeMode): AppResult<Unit> =
        repository.setThemeMode(mode)
}

class CompleteOnboardingUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(completed: Boolean = true): AppResult<Unit> =
        repository.setOnboardingCompleted(completed)
}

class GetImeActivationStateUseCase @Inject constructor(
    private val imeStatusRepository: ImeStatusRepository,
) {
    operator fun invoke(): ImeActivationState = imeStatusRepository.getActivationState()
    fun observe(): Flow<ImeActivationState> = imeStatusRepository.observeActivationState()
}

class UpdateDefaultLanguageModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: LanguageMode): AppResult<Unit> =
        repository.setDefaultLanguageMode(mode)
}

class UpdateDefaultSinhalaInputMethodUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(method: SinhalaInputMethod): AppResult<Unit> =
        repository.setDefaultSinhalaInputMethod(method)
}

class UpdateSinhalaPhoneticEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSinhalaPhoneticEnabled(enabled)
}

class UpdateSuggestionsEnabledUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setSuggestionsEnabled(enabled)
}

class UpdateRememberLastLanguageUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setRememberLastLanguage(enabled)
}

class UpdateLastUsedLanguageModeUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(mode: LanguageMode): AppResult<Unit> =
        repository.setLastUsedLanguageMode(mode)
}

class UpdatePhoneticCommitTopSuggestionOnSpaceUseCase @Inject constructor(
    private val repository: KeyboardPreferencesRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        repository.setPhoneticCommitTopSuggestionOnSpace(enabled)
}
