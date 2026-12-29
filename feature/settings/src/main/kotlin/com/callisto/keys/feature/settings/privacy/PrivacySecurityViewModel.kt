package com.callisto.keys.feature.settings.privacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callisto.keys.core.ai.cache.SuggestionCache
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.common.performance.LatencySnapshot
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.common.performance.PerformanceMonitor
import com.callisto.keys.core.common.performance.StartupMetricsSnapshot
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.personalization.domain.model.PersonalizationResetScope
import com.callisto.keys.core.personalization.domain.usecase.ResetPersonalizationUseCase
import com.callisto.keys.core.voice.VoiceInputManager
import com.callisto.keys.core.voice.permission.VoicePermissionStatus
import com.callisto.keys.domain.model.KeyboardPreferences
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.domain.usecase.SetAllowRemoteAiProcessingUseCase
import com.callisto.keys.domain.usecase.SetClipboardExcludeSensitiveUseCase
import com.callisto.keys.domain.usecase.SetClipboardHistoryEnabledUseCase
import com.callisto.keys.domain.usecase.SetDisableRemoteForSensitiveContextsUseCase
import com.callisto.keys.domain.usecase.SetMediaGifApiKeyUseCase
import com.callisto.keys.domain.usecase.SetPersonalizationEnabledUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrivacySecurityUiState(
    val preferences: KeyboardPreferences = KeyboardPreferences(),
    val voicePermissionStatus: VoicePermissionStatus = VoicePermissionStatus.DENIED,
    val hasStoredGifApiKey: Boolean = false,
    val startupMetrics: StartupMetricsSnapshot = StartupMetricsSnapshot(),
    val latencies: Map<MetricKind, LatencySnapshot> = emptyMap(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false,
)

@HiltViewModel
class PrivacySecurityViewModel @Inject constructor(
    private val observeKeyboardPreferences: ObserveKeyboardPreferencesUseCase,
    private val setAllowRemoteAiProcessing: SetAllowRemoteAiProcessingUseCase,
    private val setDisableRemoteForSensitiveContexts: SetDisableRemoteForSensitiveContextsUseCase,
    private val setClipboardExcludeSensitive: SetClipboardExcludeSensitiveUseCase,
    private val setClipboardHistoryEnabled: SetClipboardHistoryEnabledUseCase,
    private val setPersonalizationEnabled: SetPersonalizationEnabledUseCase,
    private val setMediaGifApiKey: SetMediaGifApiKeyUseCase,
    private val resetPersonalization: ResetPersonalizationUseCase,
    private val personalDictionaryRepository: PersonalDictionaryRepository,
    private val clipboardManager: CallistoClipboardManager,
    private val mediaManager: CallistoMediaManager,
    private val voiceInputManager: VoiceInputManager,
    private val suggestionCache: SuggestionCache,
    private val startupMetrics: KeyboardStartupMetrics,
    private val performanceMonitor: PerformanceMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrivacySecurityUiState())
    val uiState: StateFlow<PrivacySecurityUiState> = _uiState.asStateFlow()

    init {
        refreshDiagnostics()
        viewModelScope.launch {
            observeKeyboardPreferences().collect { prefs ->
                _uiState.update {
                    it.copy(
                        preferences = prefs,
                        hasStoredGifApiKey = prefs.mediaGifApiKey.isNotBlank(),
                    )
                }
            }
        }
    }

    fun refreshDiagnostics() {
        _uiState.update {
            it.copy(
                voicePermissionStatus = voiceInputManager.getPermissionStatus(),
                startupMetrics = startupMetrics.snapshot(),
                latencies = performanceMonitor.allSnapshots(),
            )
        }
    }

    fun onAllowRemoteAiToggled(enabled: Boolean) {
        viewModelScope.launch { setAllowRemoteAiProcessing(enabled) }
    }

    fun onDisableRemoteForSensitiveToggled(enabled: Boolean) {
        viewModelScope.launch { setDisableRemoteForSensitiveContexts(enabled) }
    }

    fun onClipboardExcludeSensitiveToggled(enabled: Boolean) {
        viewModelScope.launch { setClipboardExcludeSensitive(enabled) }
    }

    fun onClipboardHistoryToggled(enabled: Boolean) {
        viewModelScope.launch { setClipboardHistoryEnabled(enabled) }
    }

    fun onPersonalizationToggled(enabled: Boolean) {
        viewModelScope.launch { setPersonalizationEnabled(enabled) }
    }

    fun onClearClipboardHistory() {
        viewModelScope.launch {
            clipboardManager.clearAllHistoryIncludingPinned()
            _uiState.update { it.copy(statusMessage = "Clipboard history cleared.") }
        }
    }

    fun onClearPersonalizationData() {
        viewModelScope.launch {
            resetPersonalization(PersonalizationResetScope.ALL_PERSONALIZATION)
            _uiState.update { it.copy(statusMessage = "Learned personalization data reset.") }
        }
    }

    fun onClearGifCacheAndKey() {
        viewModelScope.launch {
            mediaManager.clearGifCache()
            setMediaGifApiKey("")
            suggestionCache.clear()
            _uiState.update { it.copy(statusMessage = "GIF cache, suggestion cache, and stored API key cleared.") }
        }
    }

    fun onWipeAllLocalData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            clipboardManager.clearAllHistoryIncludingPinned()
            resetPersonalization(PersonalizationResetScope.ALL_PERSONALIZATION)
            personalDictionaryRepository.clearAll()
            mediaManager.clearGifCache()
            mediaManager.clearRecentEmojis()
            mediaManager.clearRecentStickers()
            setMediaGifApiKey("")
            suggestionCache.clear()
            performanceMonitor.reset()
            startupMetrics.reset()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    startupMetrics = startupMetrics.snapshot(),
                    latencies = performanceMonitor.allSnapshots(),
                    statusMessage = "All local user data, caches, and stored API keys wiped.",
                )
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
