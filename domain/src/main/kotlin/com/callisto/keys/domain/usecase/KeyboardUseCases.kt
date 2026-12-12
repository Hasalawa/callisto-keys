package com.callisto.keys.domain.usecase

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.ImeActivationState
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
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
