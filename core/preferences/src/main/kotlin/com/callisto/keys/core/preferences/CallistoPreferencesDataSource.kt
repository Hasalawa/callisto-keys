package com.callisto.keys.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.domain.model.DefaultKeyboardLayout
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.model.KeyboardThemeMode
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DATASTORE_FILE_NAME = "callisto_keys_preferences.preferences_pb"
private const val TAG = "CallistoPreferences"

object CallistoPreferenceKeys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val HEIGHT_PRESET = stringPreferencesKey("height_preset")
    val DEFAULT_LAYOUT = stringPreferencesKey("default_layout")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
}

/**
 * Local-only DataStore wrapper for Callisto Keys settings.
 * Never stores typed content, input history, or clipboard values.
 */
@Singleton
class CallistoPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: CallistoLogger,
) {
    val preferences: Flow<KeyboardPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                logger.warn(TAG, "Preferences read error; emitting defaults", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            KeyboardPreferences(
                soundEnabled = prefs[CallistoPreferenceKeys.SOUND_ENABLED] ?: false,
                hapticEnabled = prefs[CallistoPreferenceKeys.HAPTIC_ENABLED] ?: true,
                heightPreset = KeyboardHeightPreset.fromName(prefs[CallistoPreferenceKeys.HEIGHT_PRESET]),
                defaultLayout = DefaultKeyboardLayout.fromName(prefs[CallistoPreferenceKeys.DEFAULT_LAYOUT]),
                themeMode = KeyboardThemeMode.fromName(prefs[CallistoPreferenceKeys.THEME_MODE]),
                onboardingCompleted = prefs[CallistoPreferenceKeys.ONBOARDING_COMPLETED] ?: false,
            )
        }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setHeightPreset(preset: KeyboardHeightPreset) {
        dataStore.edit { it[CallistoPreferenceKeys.HEIGHT_PRESET] = preset.name }
    }

    suspend fun setDefaultLayout(layout: DefaultKeyboardLayout) {
        dataStore.edit { it[CallistoPreferenceKeys.DEFAULT_LAYOUT] = layout.name }
    }

    suspend fun setThemeMode(mode: KeyboardThemeMode) {
        dataStore.edit { it[CallistoPreferenceKeys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[CallistoPreferenceKeys.ONBOARDING_COMPLETED] = completed }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesDataStoreModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
        logger: CallistoLogger,
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { throwable ->
                logger.warn(TAG, "Corrupted preferences file reset to defaults", throwable)
                emptyPreferences()
            },
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            produceFile = { context.preferencesDataStoreFile(DATASTORE_FILE_NAME) },
        )
    }
}
