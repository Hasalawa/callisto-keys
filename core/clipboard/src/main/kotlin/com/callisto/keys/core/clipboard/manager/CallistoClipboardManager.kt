package com.callisto.keys.core.clipboard.manager

import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.model.ClipboardCaptureOutcome
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardPasteRequest
import com.callisto.keys.core.clipboard.model.ClipboardPasteSource
import com.callisto.keys.core.clipboard.model.ClipboardState
import com.callisto.keys.core.clipboard.model.ClipboardTab
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.clipboard.repository.ClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.TextSnippetRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CallistoClipboardMgr"

/**
 * Application-wide coordinator for Phase 7 clipboard capture, history, search,
 * custom text snippets, and guarded IME paste execution.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Singleton
class CallistoClipboardManager @Inject constructor(
    private val systemClipboard: SystemClipboardDataSource,
    private val historyRepository: ClipboardHistoryRepository,
    private val snippetRepository: TextSnippetRepository,
    private val historyManager: ClipboardHistoryManager,
    val securityManager: ClipboardSecurityManager,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val preferencesFlow = MutableStateFlow(KeyboardPreferences())
    private val searchQueryFlow = MutableStateFlow("")

    private val _state = MutableStateFlow(ClipboardState())
    val state: StateFlow<ClipboardState> = _state.asStateFlow()

    private val _pasteEvents = MutableSharedFlow<ClipboardPasteRequest>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val pasteEvents: SharedFlow<ClipboardPasteRequest> = _pasteEvents.asSharedFlow()

    @Volatile
    private var currentInputSessionToken: Long = 1L

    @Volatile
    private var currentSensitiveField: Boolean = false

    @Volatile
    private var currentNoPersonalizedLearning: Boolean = false

    @Volatile
    private var previousHistoryEnabled: Boolean = true

    init {
        val recentFlow = combine(
            searchQueryFlow.debounce(120L).distinctUntilChanged(),
            preferencesFlow.map { it.clipboardMaxHistoryItems to it.clipboardShowPinnedFirst }
                .distinctUntilChanged(),
        ) { query, (limit, showPinnedFirst) -> Triple(query, limit, showPinnedFirst) }
            .flatMapLatest { (query, limit, showPinnedFirst) ->
                if (query.isBlank()) {
                    historyRepository.observeRecent(limit = limit, showPinnedFirst = showPinnedFirst)
                } else {
                    historyRepository.search(query = query, limit = limit)
                }
            }

        val snippetsFlow = searchQueryFlow.debounce(120L).distinctUntilChanged()
            .flatMapLatest { query ->
                if (query.isBlank()) {
                    snippetRepository.observeAll()
                } else {
                    snippetRepository.search(query)
                }
            }

        scope.launch {
            combine(
                recentFlow,
                historyRepository.observePinned(),
                historyRepository.observeFavorites(),
                snippetsFlow,
            ) { recent, pinned, favorites, snippets ->
                Quad(recent, pinned, favorites, snippets)
            }.collect { (recent, pinned, favorites, snippets) ->
                _state.update {
                    it.copy(
                        recentItems = recent,
                        pinnedItems = pinned,
                        favoriteItems = favorites,
                        snippets = snippets,
                    )
                }
            }
        }
    }

    fun onPreferencesChanged(preferences: KeyboardPreferences) {
        val wasEnabled = previousHistoryEnabled
        previousHistoryEnabled = preferences.clipboardHistoryEnabled
        preferencesFlow.value = preferences
        _state.update {
            it.copy(
                isHistoryEnabled = preferences.clipboardHistoryEnabled,
                isCapturePaused = preferences.clipboardCapturePaused,
                excludeSensitive = preferences.clipboardExcludeSensitive,
                viewDensity = preferences.clipboardViewDensity,
                showTimestamps = preferences.clipboardShowTimestamps,
                showPinnedFirst = preferences.clipboardShowPinnedFirst,
            )
        }
        if (wasEnabled && !preferences.clipboardHistoryEnabled && preferences.clipboardClearOnDisable) {
            scope.launch {
                historyManager.clearHistory(preservePinned = false)
            }
        }
    }

    fun onInputSessionUpdated(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        noPersonalizedLearning: Boolean = false,
    ) {
        currentInputSessionToken = inputSessionToken
        currentSensitiveField = isSensitiveField
        currentNoPersonalizedLearning = noPersonalizedLearning
        _state.update {
            it.copy(
                isSensitiveField = isSensitiveField,
                isPanelOpen = if (isSensitiveField) false else it.isPanelOpen,
                isSearchActive = if (isSensitiveField) false else it.isSearchActive,
                clearConfirmationPending = false,
            )
        }
    }

    fun onInputViewStarted(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        preferences: KeyboardPreferences,
        noPersonalizedLearning: Boolean = false,
    ) {
        onPreferencesChanged(preferences)
        onInputSessionUpdated(inputSessionToken, isSensitiveField, noPersonalizedLearning)
        if (!isSensitiveField && !noPersonalizedLearning && preferences.clipboardHistoryEnabled) {
            systemClipboard.startObserving {
                captureCurrentClipboard(manualTrigger = false)
            }
            captureCurrentClipboard(manualTrigger = false)
        } else {
            systemClipboard.stopObserving()
        }
        scope.launch {
            historyManager.runMaintenance(preferences)
        }
    }

    fun onInputViewFinished() {
        systemClipboard.stopObserving()
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                clearConfirmationPending = false,
                statusMessage = null,
            )
        }
    }

    fun togglePanel() {
        if (currentSensitiveField) {
            _state.update {
                it.copy(
                    isPanelOpen = false,
                    statusMessage = "Clipboard disabled in password fields",
                )
            }
            return
        }
        val nextOpen = !_state.value.isPanelOpen
        if (nextOpen) {
            captureCurrentClipboard(manualTrigger = false)
        } else {
            searchQueryFlow.value = ""
        }
        _state.update {
            it.copy(
                isPanelOpen = nextOpen,
                isSearchActive = if (nextOpen) it.isSearchActive else false,
                searchQuery = if (nextOpen) it.searchQuery else "",
                clearConfirmationPending = false,
                statusMessage = null,
            )
        }
    }

    fun closePanel() {
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                clearConfirmationPending = false,
            )
        }
    }

    fun selectTab(tab: ClipboardTab) {
        _state.update {
            it.copy(
                activeTab = tab,
                clearConfirmationPending = false,
                statusMessage = null,
            )
        }
    }

    fun toggleSearchMode() {
        val nextSearch = !_state.value.isSearchActive
        if (!nextSearch) {
            searchQueryFlow.value = ""
        }
        _state.update {
            it.copy(
                isSearchActive = nextSearch,
                searchQuery = if (nextSearch) it.searchQuery else "",
                clearConfirmationPending = false,
            )
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
        _state.update { it.copy(searchQuery = query) }
    }

    fun clearSearch() {
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isSearchActive = false,
                searchQuery = "",
            )
        }
    }

    fun captureCurrentClipboard(manualTrigger: Boolean) {
        if (!manualTrigger && (currentSensitiveField || currentNoPersonalizedLearning)) {
            return
        }
        val prefs = preferencesFlow.value
        scope.launch {
            val outcome = when (val read = systemClipboard.readPrimaryClip()) {
                is ClipboardReadResult.Available -> historyManager.captureClip(
                    rawClip = read.clip,
                    preferences = prefs,
                    bypassPauseCheck = manualTrigger,
                )
                ClipboardReadResult.Empty -> ClipboardCaptureOutcome.SkippedEmpty
                ClipboardReadResult.Unsupported -> ClipboardCaptureOutcome.SkippedUnsupported
                ClipboardReadResult.Restricted -> ClipboardCaptureOutcome.UnavailableRestricted
            }
            logger.debug(TAG, securityManager.safeLogSummary(outcome))
            if (manualTrigger) {
                val msg = when (outcome) {
                    is ClipboardCaptureOutcome.Saved -> "Saved current clip"
                    is ClipboardCaptureOutcome.DuplicateUpdated -> "Clip refreshed at top"
                    ClipboardCaptureOutcome.SkippedDisabled -> "Clipboard history is off"
                    ClipboardCaptureOutcome.SkippedPaused -> "Capture is paused"
                    ClipboardCaptureOutcome.SkippedEmpty -> "System clipboard is empty"
                    ClipboardCaptureOutcome.SkippedUnsupported -> "Only plain text clips are saved"
                    ClipboardCaptureOutcome.SkippedTooLarge -> "Clip exceeds 20 KB limit"
                    ClipboardCaptureOutcome.SkippedSensitiveMetadata,
                    ClipboardCaptureOutcome.SkippedSensitiveHeuristic,
                    -> "Sensitive clip excluded for privacy"
                    ClipboardCaptureOutcome.UnavailableRestricted -> "Android blocked background read; copy inside active window"
                }
                _state.update { it.copy(statusMessage = msg) }
            }
        }
    }

    fun pasteItem(item: ClipboardItem) {
        val sensitive = currentSensitiveField
        if (sensitive) {
            _state.update { it.copy(statusMessage = "Auto-paste blocked in password fields") }
            return
        }
        _pasteEvents.tryEmit(
            ClipboardPasteRequest(
                text = item.content,
                inputSessionToken = currentInputSessionToken,
                sourceType = ClipboardPasteSource.HISTORY_ITEM,
            ),
        )
        closePanel()
    }

    fun pasteSnippet(snippet: TextSnippet) {
        val sensitive = currentSensitiveField
        if (sensitive) {
            _state.update { it.copy(statusMessage = "Snippet paste blocked in password fields") }
            return
        }
        scope.launch {
            snippetRepository.incrementUsage(snippet.id, System.currentTimeMillis())
        }
        _pasteEvents.tryEmit(
            ClipboardPasteRequest(
                text = snippet.content,
                inputSessionToken = currentInputSessionToken,
                sourceType = ClipboardPasteSource.SNIPPET,
                snippetId = snippet.id,
            ),
        )
        closePanel()
    }

    fun togglePin(item: ClipboardItem) {
        scope.launch {
            val ok = historyManager.togglePin(item)
            if (!ok) {
                _state.update {
                    it.copy(statusMessage = "Pinned limit reached (${ClipboardHistoryManager.MAX_PINNED_ITEMS})")
                }
            }
        }
    }

    fun toggleFavorite(item: ClipboardItem) {
        scope.launch {
            historyManager.toggleFavorite(item)
        }
    }

    fun deleteItem(item: ClipboardItem) {
        scope.launch {
            historyManager.deleteItem(item.id)
            _state.update {
                it.copy(
                    lastDeletedItem = item,
                    statusMessage = null,
                )
            }
        }
    }

    fun undoDelete() {
        val deleted = _state.value.lastDeletedItem ?: return
        scope.launch {
            historyManager.restoreItem(deleted)
            _state.update {
                it.copy(
                    lastDeletedItem = null,
                    statusMessage = "Item restored",
                )
            }
        }
    }

    fun requestClearConfirmation() {
        _state.update { it.copy(clearConfirmationPending = true) }
    }

    fun cancelClearConfirmation() {
        _state.update { it.copy(clearConfirmationPending = false) }
    }

    fun confirmClearHistory(preservePinned: Boolean = true) {
        scope.launch {
            historyManager.clearHistory(preservePinned = preservePinned)
            _state.update {
                it.copy(
                    clearConfirmationPending = false,
                    lastDeletedItem = null,
                    statusMessage = if (preservePinned) "Recent history cleared (pinned kept)" else "All clipboard history cleared",
                )
            }
        }
    }

    fun clearAllHistoryIncludingPinned() {
        confirmClearHistory(preservePinned = false)
    }

    fun copyToSystemClipboard(label: String, text: String): Boolean =
        systemClipboard.writePlainText(label, text)

    /**
     * Cleans up ephemeral IME session state when `InputMethodService.onDestroy()` runs
     * WITHOUT cancelling the singleton [CoroutineScope], so recreating the IME service
     * in the same process keeps clipboard history fully functional.
     */
    fun onServiceDestroyed() {
        systemClipboard.stopObserving()
        searchQueryFlow.value = ""
        currentSensitiveField = false
        currentNoPersonalizedLearning = false
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                clearConfirmationPending = false,
                statusMessage = null,
            )
        }
    }

    /**
     * Permanently cancels this manager's scope. Intended strictly for test teardown.
     */
    fun release() {
        onServiceDestroyed()
        scope.cancel()
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
