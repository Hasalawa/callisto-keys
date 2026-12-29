package com.callisto.keys.feature.settings

import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.model.AIResponse
import com.callisto.keys.core.ai.model.AISuggestion
import com.callisto.keys.core.ai.model.SuggestionSource
import com.callisto.keys.core.ai.model.SuggestionType
import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.common.performance.PerformanceMonitor
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.usecase.ResetPersonalizationUseCase
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetAllowRemoteAiProcessingUseCase
import com.callisto.keys.domain.usecase.SetClipboardExcludeSensitiveUseCase
import com.callisto.keys.domain.usecase.SetClipboardHistoryEnabledUseCase
import com.callisto.keys.domain.usecase.SetDisableRemoteForSensitiveContextsUseCase
import com.callisto.keys.domain.usecase.SetMediaGifApiKeyUseCase
import com.callisto.keys.domain.usecase.SetPersonalizationEnabledUseCase
import com.callisto.keys.feature.settings.privacy.PrivacySecurityViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacySecurityViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun toggles_and_wipe_all_local_data_clear_caches_secrets_and_metrics() = runTest(mainRule.testDispatcher) {
        val prefsRepo = FakeKeyboardPreferencesRepository()
        prefsRepo.setMediaGifApiKey("my-secret-key")
        val personalDict = InMemoryPersonalDictionaryRepository()
        personalDict.addWord("ayubowan", "si")
        val clipboardMgr = mockk<CallistoClipboardManager>(relaxed = true)
        val mediaMgr = mockk<CallistoMediaManager>(relaxed = true)
        val voiceMgr = mockk<VoiceInputManager>(relaxed = true) {
            every { getPermissionStatus() } returns VoicePermissionStatus.DENIED
        }
        val resetPersonalization = mockk<ResetPersonalizationUseCase>(relaxed = true)
        val suggestionCache = SuggestionCache().apply {
            put(
                "k1",
                AIResponse(
                    suggestions = listOf(
                        AISuggestion(
                            text = "hello",
                            originalInput = "he",
                            language = "en",
                            suggestionType = SuggestionType.WORD_COMPLETION,
                            confidenceScore = 0.9f,
                            source = SuggestionSource.AI_REMOTE,
                        ),
                    ),
                ),
            )
        }
        val startupMetrics = KeyboardStartupMetrics().apply { recordServiceCreate(10L) }
        val perfMonitor = PerformanceMonitor().apply { recordMillis(MetricKind.KEY_PRESS, 1.5) }

        val vm = PrivacySecurityViewModel(
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
            setAllowRemoteAiProcessing = SetAllowRemoteAiProcessingUseCase(prefsRepo),
            setDisableRemoteForSensitiveContexts = SetDisableRemoteForSensitiveContextsUseCase(prefsRepo),
            setClipboardExcludeSensitive = SetClipboardExcludeSensitiveUseCase(prefsRepo),
            setClipboardHistoryEnabled = SetClipboardHistoryEnabledUseCase(prefsRepo),
            setPersonalizationEnabled = SetPersonalizationEnabledUseCase(prefsRepo),
            setMediaGifApiKey = SetMediaGifApiKeyUseCase(prefsRepo),
            resetPersonalization = resetPersonalization,
            personalDictionaryRepository = personalDict,
            clipboardManager = clipboardMgr,
            mediaManager = mediaMgr,
            voiceInputManager = voiceMgr,
            suggestionCache = suggestionCache,
            startupMetrics = startupMetrics,
            performanceMonitor = perfMonitor,
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasStoredGifApiKey)

        vm.onAllowRemoteAiToggled(true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.preferences.allowRemoteAiProcessing)

        vm.onWipeAllLocalData()
        advanceUntilIdle()

        coVerify(exactly = 1) { clipboardMgr.clearAllHistoryIncludingPinned() }
        coVerify(exactly = 1) { resetPersonalization(PersonalizationResetScope.ALL_PERSONALIZATION) }
        coVerify(exactly = 1) { mediaMgr.clearGifCache() }
        coVerify(exactly = 1) { mediaMgr.clearRecentEmojis() }
        coVerify(exactly = 1) { mediaMgr.clearRecentStickers() }
        assertEquals(0, suggestionCache.size())
        assertTrue(personalDict.searchPrefix("", null, 10).isEmpty())
        assertFalse(vm.uiState.value.hasStoredGifApiKey)
        assertEquals(-1L, startupMetrics.serviceCreateMs)
        assertEquals(0, perfMonitor.snapshot(MetricKind.KEY_PRESS).count)
    }
}
