package com.callisto.keys.domain.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SinhalaInputMethod
import kotlinx.coroutines.flow.Flow

/**
 * Local-only persistence contract for keyboard configuration and user preferences.
 */
interface KeyboardPreferencesRepository {
    val preferences: Flow<KeyboardPreferences>

    suspend fun setSoundEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setHapticEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setHeightPreset(preset: KeyboardHeightPreset): AppResult<Unit>
    suspend fun setDefaultLayout(layout: DefaultKeyboardLayout): AppResult<Unit>
    suspend fun setThemeMode(mode: KeyboardThemeMode): AppResult<Unit>
    suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit>
    suspend fun setDefaultLanguageMode(mode: LanguageMode): AppResult<Unit>
    suspend fun setDefaultSinhalaInputMethod(method: SinhalaInputMethod): AppResult<Unit>
    suspend fun setSinhalaPhoneticEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setSuggestionsEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setRememberLastLanguage(enabled: Boolean): AppResult<Unit>
    suspend fun setLastUsedLanguageMode(mode: LanguageMode): AppResult<Unit>
    suspend fun setPhoneticCommitTopSuggestionOnSpace(enabled: Boolean): AppResult<Unit>
}
