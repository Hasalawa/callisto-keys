package com.callisto.keys.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.preferences.CallistoPreferencesDataSource
import com.callisto.keys.domain.model.ClipboardViewDensity
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.GifProviderOption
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
        assertTrue(repository.setClipboardHistoryEnabled(false) is AppResult.Success)
        assertTrue(repository.setClipboardCapturePaused(true) is AppResult.Success)
        assertTrue(repository.setClipboardMaxHistoryItems(999) is AppResult.Success) // clamped to 200
        assertTrue(repository.setClipboardAutoCleanupDays(14) is AppResult.Success)
        assertTrue(repository.setClipboardExcludeSensitive(false) is AppResult.Success)
        assertTrue(repository.setClipboardClearOnDisable(true) is AppResult.Success)
        assertTrue(repository.setClipboardViewDensity(ClipboardViewDensity.COMPACT) is AppResult.Success)
        assertTrue(repository.setClipboardShowTimestamps(false) is AppResult.Success)
        assertTrue(repository.setClipboardShowPinnedFirst(false) is AppResult.Success)
        assertTrue(repository.setDefaultEmojiSkinTone(EmojiSkinTonePreference.MEDIUM_DARK) is AppResult.Success)
        assertTrue(repository.setMediaGifSearchEnabled(false) is AppResult.Success)
        assertTrue(repository.setMediaGifProvider(GifProviderOption.CUSTOM_PROXY) is AppResult.Success)
        assertTrue(repository.setMediaGifProxyBaseUrl("https://proxy.example.com") is AppResult.Success)
        assertTrue(repository.setMediaShowRecentEmojis(false) is AppResult.Success)
        assertTrue(repository.setMediaDisabledStickerPackIds(setOf("callisto_lanka")) is AppResult.Success)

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
        assertEquals(false, updated.clipboardHistoryEnabled)
        assertEquals(true, updated.clipboardCapturePaused)
        assertEquals(200, updated.clipboardMaxHistoryItems)
        assertEquals(14, updated.clipboardAutoCleanupDays)
        assertEquals(false, updated.clipboardExcludeSensitive)
        assertEquals(true, updated.clipboardClearOnDisable)
        assertEquals(ClipboardViewDensity.COMPACT, updated.clipboardViewDensity)
        assertEquals(false, updated.clipboardShowTimestamps)
        assertEquals(false, updated.clipboardShowPinnedFirst)
        assertEquals(EmojiSkinTonePreference.MEDIUM_DARK, updated.defaultEmojiSkinTone)
        assertEquals(false, updated.mediaGifSearchEnabled)
        assertEquals(GifProviderOption.CUSTOM_PROXY, updated.mediaGifProvider)
        assertEquals("https://proxy.example.com", updated.mediaGifProxyBaseUrl)
        assertEquals(false, updated.mediaShowRecentEmojis)
        assertEquals(setOf("callisto_lanka"), updated.mediaDisabledStickerPackIds)
    }
}
