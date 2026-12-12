package com.callisto.keys.data.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.preferences.CallistoPreferencesDataSource
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

private const val TAG = "PreferencesRepo"

@Singleton
class KeyboardPreferencesRepositoryImpl @Inject constructor(
    private val dataSource: CallistoPreferencesDataSource,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : KeyboardPreferencesRepository {

    override val preferences: Flow<KeyboardPreferences> = dataSource.preferences

    override suspend fun setSoundEnabled(enabled: Boolean): AppResult<Unit> = runSafe("sound") {
        dataSource.setSoundEnabled(enabled)
    }

    override suspend fun setHapticEnabled(enabled: Boolean): AppResult<Unit> = runSafe("haptic") {
        dataSource.setHapticEnabled(enabled)
    }

    override suspend fun setHeightPreset(preset: KeyboardHeightPreset): AppResult<Unit> =
        runSafe("height") {
            dataSource.setHeightPreset(preset)
        }

    override suspend fun setDefaultLayout(layout: DefaultKeyboardLayout): AppResult<Unit> =
        runSafe("default_layout") {
            dataSource.setDefaultLayout(layout)
        }

    override suspend fun setThemeMode(mode: KeyboardThemeMode): AppResult<Unit> = runSafe("theme") {
        dataSource.setThemeMode(mode)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> =
        runSafe("onboarding") {
            dataSource.setOnboardingCompleted(completed)
        }

    private suspend inline fun runSafe(
        settingName: String,
        crossinline block: suspend () -> Unit,
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            block()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.error(TAG, "Failed updating preference: $settingName", t)
            AppResult.Failure("Unable to save $settingName preference", t)
        }
    }
}
