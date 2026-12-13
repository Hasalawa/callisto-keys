package com.callisto.keys.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.preferences.CallistoPreferencesDataSource
import com.callisto.keys.domain.model.KeyboardHeightPreset
import com.callisto.keys.domain.model.KeyboardThemeMode
import com.callisto.keys.domain.model.VoiceLanguagePreference
import com.callisto.keys.domain.model.VoiceStopBehavior
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class KeyboardPreferencesRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `preferences persist across repository writes`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val dispatchers = object : DispatcherProvider {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
        val scope = TestScope(dispatcher)
        val file = File(tempFolder.root, "test_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file },
        )
        val dataSource = CallistoPreferencesDataSource(dataStore, NoOpCallistoLogger)
        val repository = KeyboardPreferencesRepositoryImpl(dataSource, dispatchers, NoOpCallistoLogger)

        val initial = repository.preferences.first()
        assertEquals(KeyboardHeightPreset.NORMAL, initial.heightPreset)
        assertTrue(initial.hapticEnabled)
        assertTrue(initial.fallingFlowersEnabled)
        assertTrue(initial.fallingHeartsEnabled)
        assertTrue(initial.voiceTypingEnabled)
        assertEquals(VoiceLanguagePreference.DEVICE_DEFAULT, initial.voiceLanguagePreference)

        assertTrue(repository.setSoundEnabled(true) is AppResult.Success)
        assertTrue(repository.setHeightPreset(KeyboardHeightPreset.TALL) is AppResult.Success)
        assertTrue(repository.setThemeMode(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST) is AppResult.Success)
        assertTrue(repository.setOnboardingCompleted(true) is AppResult.Success)
        assertTrue(repository.setFallingFlowersEnabled(false) is AppResult.Success)
        assertTrue(repository.setFallingHeartsEnabled(false) is AppResult.Success)
        assertTrue(repository.setVoiceTypingEnabled(false) is AppResult.Success)
        assertTrue(repository.setVoiceLanguagePreference(VoiceLanguagePreference.SINHALA) is AppResult.Success)
        assertTrue(repository.setVoiceShowPartialResults(false) is AppResult.Success)
        assertTrue(repository.setVoiceAutoInsertFinal(false) is AppResult.Success)
        assertTrue(repository.setVoiceStopBehavior(VoiceStopBehavior.MANUAL_STOP) is AppResult.Success)
        assertTrue(repository.setVoiceAutoCapitalization(false) is AppResult.Success)
        assertTrue(repository.setVoiceAutoPunctuation(false) is AppResult.Success)
        assertTrue(repository.setVoicePreferOffline(true) is AppResult.Success)

        val updated = repository.preferences.first()
        assertEquals(true, updated.soundEnabled)
        assertEquals(KeyboardHeightPreset.TALL, updated.heightPreset)
        assertEquals(KeyboardThemeMode.CALLISTO_OBSIDIAN_HIGH_CONTRAST, updated.themeMode)
        assertEquals(true, updated.onboardingCompleted)
        assertEquals(false, updated.fallingFlowersEnabled)
        assertEquals(false, updated.fallingHeartsEnabled)
        assertEquals(false, updated.voiceTypingEnabled)
        assertEquals(VoiceLanguagePreference.SINHALA, updated.voiceLanguagePreference)
        assertEquals(false, updated.voiceShowPartialResults)
        assertEquals(false, updated.voiceAutoInsertFinal)
        assertEquals(VoiceStopBehavior.MANUAL_STOP, updated.voiceStopBehavior)
        assertEquals(false, updated.voiceAutoCapitalization)
        assertEquals(false, updated.voiceAutoPunctuation)
        assertEquals(true, updated.voicePreferOffline)
    }
}
