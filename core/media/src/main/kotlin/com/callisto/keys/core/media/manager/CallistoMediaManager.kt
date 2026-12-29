package com.callisto.keys.core.media.manager

import android.graphics.Bitmap
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.performance.CachePolicy
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaError
import com.callisto.keys.core.media.common.MediaLoadingState
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.emoji.EmojiSkinToneMapper
import com.callisto.keys.core.media.emoji.UnicodeEmojiCatalog
import com.callisto.keys.core.media.gif.BuiltInGifCatalog
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.gif.GifProviderConfig
import com.callisto.keys.core.media.gif.HttpGifRemoteDataSource
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.insertion.RichContentSupportChecker
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.core.media.model.EmojiItem
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.MediaFallbackPrompt
import com.callisto.keys.core.media.model.MediaInsertEvent
import com.callisto.keys.core.media.model.MediaPanelState
import com.callisto.keys.core.media.model.MediaPanelTab
import com.callisto.keys.core.media.model.RichContentInsertResult
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.repository.EmojiRepository
import com.callisto.keys.core.media.repository.EmojiSortingStrategy
import com.callisto.keys.core.media.repository.GifRepository
import com.callisto.keys.core.media.repository.StickerRepository
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.KeyboardPreferences
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun interface MediaClock {
    fun currentTimeMillis(): Long
}

private const val TAG = "CallistoMediaMgr"
private const val GIF_PAGE_LIMIT = 16

/**
 * Application-wide orchestrator for Phase 8 Emoji, GIF, and Sticker experiences inside the IME.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@Singleton
class CallistoMediaManager @Inject constructor(
    private val emojiRepository: EmojiRepository,
    private val gifRepository: GifRepository,
    private val stickerRepository: StickerRepository,
    private val gifProvider: GifProvider,
    private val gifRemoteDataSource: HttpGifRemoteDataSource,
    private val originalGifRenderer: OriginalGifRenderer,
    private val stickerRenderer: OriginalStickerRenderer,
    private val cacheManager: MediaCacheManager,
    private val clock: MediaClock,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val preferencesFlow = MutableStateFlow(KeyboardPreferences())
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedEmojiCategoryFlow = MutableStateFlow(EmojiCategory.SMILEYS_EMOTION)
    private val selectedSkinToneFlow = MutableStateFlow(EmojiSkinTonePreference.DEFAULT)
    private val gifRequestFlow = MutableStateFlow<Pair<String, Int>?>(null)

    private val _state = MutableStateFlow(
        MediaPanelState(
            gifCategories = gifProvider.popularCategories(),
        ),
    )
    val state: StateFlow<MediaPanelState> = _state.asStateFlow()

    private val _insertEvents = MutableSharedFlow<MediaInsertEvent>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val insertEvents: SharedFlow<MediaInsertEvent> = _insertEvents.asSharedFlow()

    @Volatile
    private var currentInputSessionToken: Long = 1L

    @Volatile
    private var currentSensitiveField: Boolean = false

    @Volatile
    private var currentNoPersonalizedLearning: Boolean = false

    @Volatile
    private var currentSupportedMimeTypes: Set<String> = emptySet()

    @Volatile
    private var currentTargetPackageName: String? = null

    @Volatile
    private var runtimeGifApiKey: String = ""

    private var nextGifCursor: String? = null
    private var activeGifJob: Job? = null
    private var gifRetryCounter: Int = 0

    init {
        observeEmojiState()
        observeGifAndStickerPersistence()
        observeDebouncedGifSearch()
    }

    private fun observeEmojiState() {
        val emojiInputs = combine(
            emojiRepository.observeUsage(),
            selectedEmojiCategoryFlow,
            selectedSkinToneFlow,
            searchQueryFlow.map { it.trim() }.distinctUntilChanged(),
            preferencesFlow.map {
                it.mediaShowRecentEmojis to (it.personalizationEnabled && it.personalizedEmojiOrderingEnabled)
            }.distinctUntilChanged(),
        ) { usageMap, category, skinTone, query, (showRecent, personalizedOrdering) ->
            EmojiInputBundle(usageMap, category, skinTone, query, showRecent, personalizedOrdering)
        }.map { bundle ->
            val now = clock.currentTimeMillis()
            val allWithUsage = EmojiSortingStrategy.resolveAllWithUsage(bundle.usageMap)
            val recent = if (bundle.showRecent) {
                val sortedRecords = if (bundle.personalizedOrdering) {
                    EmojiSortingStrategy.sortRecent(bundle.usageMap.values, now)
                } else {
                    bundle.usageMap.values
                        .filter { it.usageCount > 0 }
                        .sortedByDescending { it.lastUsedAt }
                }
                sortedRecords.mapNotNull { rec ->
                    val base = allWithUsage.firstOrNull { it.unicode == rec.baseUnicode } ?: return@mapNotNull null
                    base.copy(
                        unicode = EmojiSkinToneMapper.applySkinTone(
                            base.unicode,
                            base.supportsSkinTone,
                            bundle.skinTone,
                        ),
                        usageCount = rec.usageCount,
                        lastUsedAt = rec.lastUsedAt,
                        isFavorite = rec.isFavorite,
                    )
                }
            } else {
                emptyList()
            }
            val favorites = allWithUsage
                .filter { it.isFavorite }
                .map { applySkinToneToItem(it, bundle.skinTone) }

            val displayed = when {
                bundle.query.isNotEmpty() -> UnicodeEmojiCatalog.search(allWithUsage, bundle.query)
                    .map { applySkinToneToItem(it, bundle.skinTone) }
                bundle.category == EmojiCategory.FREQUENTLY_USED -> recent
                bundle.category == EmojiCategory.FAVORITES -> favorites
                else -> allWithUsage
                    .filter { it.category == bundle.category }
                    .map { applySkinToneToItem(it, bundle.skinTone) }
            }
            EmojiOutputBundle(displayed, recent, favorites)
        }.flowOn(dispatchers.default)

        scope.launch {
            emojiInputs.collect { out ->
                _state.update {
                    it.copy(
                        emojis = out.displayed,
                        recentEmojis = out.recent,
                        favoriteEmojis = out.favorites,
                    )
                }
            }
        }
    }

    private fun observeGifAndStickerPersistence() {
        scope.launch {
            combine(
                gifRepository.observeRecent(),
                gifRepository.observeFavorites(),
                preferencesFlow.flatMapLatest { prefs ->
                    stickerRepository.observePacks(prefs.mediaDisabledStickerPackIds)
                },
                stickerRepository.observeRecent(),
                stickerRepository.observeFavorites(),
            ) { recentGifs, favGifs, packs, recentStickers, favStickers ->
                StickerGifPersistenceBundle(recentGifs, favGifs, packs, recentStickers, favStickers)
            }.collect { bundle ->
                val enabledPacks = bundle.packs.filter { it.isEnabled }
                val validPackId = enabledPacks.firstOrNull { it.id == _state.value.selectedStickerPackId }?.id
                    ?: enabledPacks.firstOrNull()?.id
                    ?: _state.value.selectedStickerPackId
                _state.update {
                    it.copy(
                        recentGifs = bundle.recentGifs,
                        favoriteGifs = bundle.favGifs,
                        stickerPacks = enabledPacks,
                        selectedStickerPackId = validPackId,
                        recentStickers = bundle.recentStickers,
                        favoriteStickers = bundle.favStickers,
                    )
                }
            }
        }
    }

    private fun observeDebouncedGifSearch() {
        scope.launch {
            gifRequestFlow
                .debounce(300L)
                .collect { request ->
                    if (request != null) {
                        val (query, _) = request
                        executeGifSearch(query = query, appendCursor = null)
                    }
                }
        }
    }

    fun setRuntimeGifApiKey(apiKey: String) {
        runtimeGifApiKey = apiKey.trim()
    }

    fun onPreferencesChanged(preferences: KeyboardPreferences) {
        val prev = preferencesFlow.value
        val gifConfigChanged =
            prev.mediaGifSearchEnabled != preferences.mediaGifSearchEnabled ||
                prev.mediaGifProvider != preferences.mediaGifProvider ||
                prev.mediaGifProxyBaseUrl != preferences.mediaGifProxyBaseUrl ||
                prev.mediaGifApiKey != preferences.mediaGifApiKey
        preferencesFlow.value = preferences
        if (prev.mediaGifApiKey != preferences.mediaGifApiKey) {
            runtimeGifApiKey = preferences.mediaGifApiKey.trim()
        }
        selectedSkinToneFlow.value = preferences.defaultEmojiSkinTone
        val searchEnabled = preferences.mediaGifSearchEnabled &&
            preferences.mediaGifProvider != GifProviderOption.DISABLED
        _state.update {
            it.copy(
                skinTone = preferences.defaultEmojiSkinTone,
                showRecentEmojis = preferences.mediaShowRecentEmojis,
                gifSearchEnabled = searchEnabled,
                gifResults = if (gifConfigChanged) emptyList() else it.gifResults,
                gifHasMore = if (gifConfigChanged) false else it.gifHasMore,
                gifLoadingState = if (gifConfigChanged) MediaLoadingState.Idle else it.gifLoadingState,
            )
        }
        if (gifConfigChanged) {
            nextGifCursor = null
            if (_state.value.isPanelOpen &&
                _state.value.activeTab == MediaPanelTab.GIF &&
                !currentSensitiveField &&
                searchEnabled
            ) {
                triggerGifFetch(_state.value.gifQuery)
            }
        }
    }

    fun onInputSessionUpdated(
        inputSessionToken: Long,
        isSensitiveField: Boolean,
        supportedContentMimeTypes: Set<String> = emptySet(),
        targetPackageName: String? = null,
        noPersonalizedLearning: Boolean = false,
    ) {
        currentInputSessionToken = inputSessionToken
        currentSensitiveField = isSensitiveField
        currentNoPersonalizedLearning = noPersonalizedLearning
        currentSupportedMimeTypes = supportedContentMimeTypes
        currentTargetPackageName = targetPackageName
        _state.update {
            it.copy(
                isSensitiveField = isSensitiveField,
                isPanelOpen = if (isSensitiveField) false else it.isPanelOpen,
                isSearchActive = if (isSensitiveField) false else it.isSearchActive,
                previewGif = if (isSensitiveField) null else it.previewGif,
                previewSticker = if (isSensitiveField) null else it.previewSticker,
                fallbackPrompt = if (isSensitiveField) null else it.fallbackPrompt,
            )
        }
    }

    fun onInputViewFinished() {
        activeGifJob?.cancel()
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                previewGif = null,
                previewSticker = null,
                fallbackPrompt = null,
                statusMessage = null,
            )
        }
    }

    fun togglePanel() {
        if (currentSensitiveField) {
            _state.update {
                it.copy(
                    isPanelOpen = false,
                    statusMessage = "Media disabled in password fields",
                )
            }
            return
        }
        val nextOpen = !_state.value.isPanelOpen
        if (!nextOpen) {
            searchQueryFlow.value = ""
        } else {
            val prefs = preferencesFlow.value
            if (prefs.personalizationEnabled && prefs.personalizedEmojiOrderingEnabled) {
                val preferredCat = runCatching {
                    EmojiCategory.valueOf(prefs.preferredEmojiCategory)
                }.getOrNull()
                if (preferredCat != null && searchQueryFlow.value.isEmpty()) {
                    selectedEmojiCategoryFlow.value = preferredCat
                }
            }
            if (_state.value.activeTab == MediaPanelTab.GIF &&
                _state.value.gifResults.isEmpty() &&
                _state.value.gifSearchEnabled
            ) {
                triggerGifFetch(_state.value.gifQuery)
            }
        }
        _state.update {
            it.copy(
                isPanelOpen = nextOpen,
                isSearchActive = if (nextOpen) it.isSearchActive else false,
                searchQuery = if (nextOpen) it.searchQuery else "",
                previewGif = null,
                previewSticker = null,
                fallbackPrompt = null,
                statusMessage = null,
            )
        }
    }

    fun closePanel() {
        activeGifJob?.cancel()
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                previewGif = null,
                previewSticker = null,
                fallbackPrompt = null,
                statusMessage = null,
            )
        }
    }

    fun selectTab(tab: MediaPanelTab) {
        _state.update {
            it.copy(
                activeTab = tab,
                previewGif = null,
                previewSticker = null,
                fallbackPrompt = null,
                statusMessage = null,
            )
        }
        if (tab == MediaPanelTab.GIF &&
            _state.value.gifResults.isEmpty() &&
            _state.value.gifSearchEnabled &&
            !currentSensitiveField
        ) {
            triggerGifFetch(_state.value.gifQuery)
        }
    }

    fun selectEmojiCategory(category: EmojiCategory) {
        selectedEmojiCategoryFlow.value = category
        _state.update {
            it.copy(
                selectedEmojiCategory = category,
                statusMessage = null,
            )
        }
    }

    fun selectSkinTone(skinTone: EmojiSkinTonePreference) {
        selectedSkinToneFlow.value = skinTone
        _state.update { it.copy(skinTone = skinTone) }
    }

    fun toggleSearchMode() {
        val nextSearch = !_state.value.isSearchActive
        if (!nextSearch) {
            updateSearchQuery("")
        }
        _state.update {
            it.copy(
                isSearchActive = nextSearch,
                searchQuery = if (nextSearch) it.searchQuery else "",
                fallbackPrompt = null,
            )
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
        _state.update { it.copy(searchQuery = query, statusMessage = null) }
        if (_state.value.activeTab == MediaPanelTab.GIF &&
            _state.value.gifSearchEnabled &&
            !currentSensitiveField
        ) {
            _state.update { it.copy(gifQuery = query) }
            triggerGifFetch(query)
        }
    }

    fun clearSearch() {
        searchQueryFlow.value = ""
        _state.update {
            it.copy(
                isSearchActive = false,
                searchQuery = "",
                gifQuery = "",
            )
        }
        if (_state.value.activeTab == MediaPanelTab.GIF &&
            _state.value.gifSearchEnabled &&
            !currentSensitiveField
        ) {
            triggerGifFetch("")
        }
    }

    fun searchGifCategory(query: String) {
        val clean = if (query.equals("trending", ignoreCase = true)) "" else query
        _state.update {
            it.copy(
                activeTab = MediaPanelTab.GIF,
                gifQuery = clean,
                searchQuery = clean,
                previewGif = null,
            )
        }
        searchQueryFlow.value = clean
        triggerGifFetch(clean)
    }

    fun retryGifSearch() {
        if (currentSensitiveField || !_state.value.gifSearchEnabled) return
        triggerGifFetch(_state.value.gifQuery)
    }

    fun loadMoreGifs() {
        val cursor = nextGifCursor ?: return
        if (_state.value.gifLoadingState is MediaLoadingState.Loading || currentSensitiveField) return
        val query = _state.value.gifQuery
        scope.launch {
            executeGifSearch(query = query, appendCursor = cursor)
        }
    }

    fun onEmojiSelected(item: EmojiItem) {
        val baseUnicode = EmojiSkinToneMapper.stripSkinTone(item.unicode).let { stripped ->
            UnicodeEmojiCatalog.allEmojis.firstOrNull {
                EmojiSkinToneMapper.stripSkinTone(it.unicode) == stripped
            }?.unicode ?: item.unicode
        }
        val rendered = item.unicode
        _insertEvents.tryEmit(MediaInsertEvent.CommitEmoji(rendered))
        if (!currentSensitiveField && !currentNoPersonalizedLearning) {
            scope.launch {
                emojiRepository.recordUsage(
                    baseUnicode = baseUnicode,
                    renderedUnicode = rendered,
                    timestampMs = clock.currentTimeMillis(),
                )
            }
        }
    }

    fun toggleEmojiFavorite(item: EmojiItem) {
        val baseUnicode = UnicodeEmojiCatalog.allEmojis.firstOrNull {
            EmojiSkinToneMapper.stripSkinTone(it.unicode) == EmojiSkinToneMapper.stripSkinTone(item.unicode)
        }?.unicode ?: item.unicode
        scope.launch {
            val fav = emojiRepository.toggleFavorite(
                baseUnicode = baseUnicode,
                renderedUnicode = item.unicode,
                timestampMs = clock.currentTimeMillis(),
            )
            _state.update {
                it.copy(
                    statusMessage = if (fav) "${item.unicode} added to favorites" else "${item.unicode} removed from favorites",
                )
            }
        }
    }

    fun removeRecentEmoji(item: EmojiItem) {
        val baseUnicode = UnicodeEmojiCatalog.allEmojis.firstOrNull {
            EmojiSkinToneMapper.stripSkinTone(it.unicode) == EmojiSkinToneMapper.stripSkinTone(item.unicode)
        }?.unicode ?: item.unicode
        scope.launch {
            emojiRepository.removeRecent(baseUnicode)
            _state.update { it.copy(statusMessage = "${item.unicode} removed from recent") }
        }
    }

    fun clearRecentEmojis() {
        scope.launch {
            emojiRepository.clearRecent()
            _state.update { it.copy(statusMessage = "Recent emojis cleared") }
        }
    }

    fun selectGifForPreview(gif: GifItem) {
        _state.update { it.copy(previewGif = gif, fallbackPrompt = null, statusMessage = null) }
    }

    fun dismissGifPreview() {
        _state.update { it.copy(previewGif = null) }
    }

    fun insertGif(gif: GifItem) {
        if (currentSensitiveField) {
            _state.update { it.copy(statusMessage = MediaError.SensitiveFieldBlocked.userMessage) }
            return
        }
        val sessionSnapshot = currentInputSessionToken
        scope.launch {
            _state.update { it.copy(statusMessage = "Preparing GIF...") }
            val fileRes = if (BuiltInGifCatalog.isBuiltInUri(gif.mediaUrl)) {
                val builtInFile = BuiltInGifCatalog.extractId(gif.mediaUrl)
                    ?.let { originalGifRenderer.ensureGifFile(it) }
                if (builtInFile != null) {
                    MediaResult.Success(builtInFile)
                } else {
                    MediaResult.Failure(MediaError.StorageFailure("Unable to generate GIF file"))
                }
            } else {
                gifRemoteDataSource.downloadGifFile(gif.mediaUrl)
            }
            when (fileRes) {
                is MediaResult.Success -> {
                    gifRepository.recordSelection(gif, clock.currentTimeMillis())
                    _state.update { it.copy(previewGif = null, statusMessage = null) }
                    _insertEvents.tryEmit(
                        MediaInsertEvent.InsertRichContent(
                            filePath = fileRes.data.absolutePath,
                            mimeType = gif.mimeType,
                            description = gif.contentDescription,
                            linkUrl = gif.linkUrl.takeIf { it.isNotBlank() },
                            inputSessionToken = sessionSnapshot,
                            gifId = gif.id,
                        ),
                    )
                }
                is MediaResult.Failure -> {
                    _state.update { it.copy(statusMessage = fileRes.error.userMessage) }
                }
            }
        }
    }

    fun toggleGifFavorite(gif: GifItem) {
        scope.launch {
            val next = gifRepository.toggleFavorite(gif, clock.currentTimeMillis())
            _state.update {
                it.copy(
                    previewGif = it.previewGif?.takeIf { p -> p.id == gif.id }?.copy(isFavorite = next),
                    statusMessage = if (next) "GIF saved to favorites" else "Removed GIF from favorites",
                )
            }
        }
    }

    fun selectStickerPack(packId: String) {
        _state.update {
            it.copy(
                selectedStickerPackId = packId,
                previewSticker = null,
                fallbackPrompt = null,
            )
        }
    }

    fun selectStickerForPreview(sticker: Sticker) {
        _state.update { it.copy(previewSticker = sticker, fallbackPrompt = null, statusMessage = null) }
    }

    fun dismissStickerPreview() {
        _state.update { it.copy(previewSticker = null) }
    }

    fun insertSticker(sticker: Sticker) {
        if (currentSensitiveField) {
            _state.update { it.copy(statusMessage = MediaError.SensitiveFieldBlocked.userMessage) }
            return
        }
        val sessionSnapshot = currentInputSessionToken
        val supportedMimes = currentSupportedMimeTypes
        val targetPackage = currentTargetPackageName
        scope.launch {
            val preferredMime = RichContentSupportChecker.selectBestStickerMimeType(
                supportedMimeTypes = supportedMimes,
                targetPackageName = targetPackage,
            )
            val file = stickerRenderer.ensureStickerFileForMimeType(sticker, preferredMime)
                ?: stickerRenderer.ensureStickerFile(sticker)
            if (file == null) {
                _state.update { it.copy(statusMessage = "Unable to prepare sticker file") }
                return@launch
            }
            val actualMime = when (file.extension.lowercase()) {
                "webp" -> "image/webp"
                "jpg", "jpeg" -> "image/jpeg"
                else -> sticker.mimeType
            }
            stickerRepository.recordSelection(sticker, clock.currentTimeMillis())
            _state.update { it.copy(previewSticker = null, statusMessage = null) }
            _insertEvents.tryEmit(
                MediaInsertEvent.InsertRichContent(
                    filePath = file.absolutePath,
                    mimeType = actualMime,
                    description = sticker.displayName,
                    linkUrl = null,
                    inputSessionToken = sessionSnapshot,
                    stickerId = sticker.id,
                ),
            )
        }
    }

    fun toggleStickerFavorite(sticker: Sticker) {
        scope.launch {
            val next = stickerRepository.toggleFavorite(sticker, clock.currentTimeMillis())
            _state.update {
                it.copy(
                    previewSticker = it.previewSticker?.takeIf { p -> p.id == sticker.id }?.copy(isFavorite = next),
                    statusMessage = if (next) "Sticker added to favorites" else "Sticker removed from favorites",
                )
            }
        }
    }

    fun clearRecentStickers() {
        scope.launch {
            stickerRepository.clearRecent()
            _state.update { it.copy(statusMessage = "Recent stickers cleared") }
        }
    }

    fun onRichContentResult(result: RichContentInsertResult) {
        when (result) {
            RichContentInsertResult.Inserted -> {
                _state.update { it.copy(fallbackPrompt = null, statusMessage = null) }
            }
            RichContentInsertResult.BlockedSensitiveField -> {
                _state.update { it.copy(statusMessage = MediaError.SensitiveFieldBlocked.userMessage) }
            }
            is RichContentInsertResult.Failed -> {
                _state.update { it.copy(statusMessage = result.reason) }
            }
            is RichContentInsertResult.UnsupportedByEditor -> {
                _state.update {
                    it.copy(
                        fallbackPrompt = MediaFallbackPrompt(
                            displayTitle = result.displayTitle,
                            mimeType = result.mimeType,
                            shareUriString = result.shareUriString,
                            linkUrl = result.linkUrl,
                        ),
                        statusMessage = "This field doesn't accept direct ${result.mimeType} insertion",
                    )
                }
            }
        }
    }

    fun triggerShareFallback() {
        val prompt = _state.value.fallbackPrompt ?: return
        val uri = prompt.shareUriString ?: return
        _insertEvents.tryEmit(
            MediaInsertEvent.ShareExternalUri(
                uriString = uri,
                mimeType = prompt.mimeType,
                title = prompt.displayTitle,
            ),
        )
        _state.update { it.copy(fallbackPrompt = null, statusMessage = null) }
    }

    fun triggerCopyLinkFallback() {
        val prompt = _state.value.fallbackPrompt ?: return
        val url = prompt.linkUrl ?: return
        _insertEvents.tryEmit(MediaInsertEvent.CopyLinkFallback(label = prompt.displayTitle, url = url))
        _state.update { it.copy(fallbackPrompt = null, statusMessage = "GIF link copied to clipboard") }
    }

    fun dismissFallbackPrompt() {
        _state.update { it.copy(fallbackPrompt = null, statusMessage = null) }
    }

    suspend fun loadGifThumbnail(url: String): Bitmap? =
        if (BuiltInGifCatalog.isBuiltInUri(url)) {
            BuiltInGifCatalog.extractId(url)?.let { originalGifRenderer.loadPreviewBitmap(it) }
        } else {
            gifRemoteDataSource.loadThumbnailBitmap(url)
        }

    suspend fun loadGifPreviewFile(gif: GifItem): File? =
        if (BuiltInGifCatalog.isBuiltInUri(gif.mediaUrl)) {
            BuiltInGifCatalog.extractId(gif.mediaUrl)?.let { originalGifRenderer.ensureGifFile(it) }
        } else {
            withContext(dispatchers.io) {
                cacheManager.getCachedGifFile(gif.mediaUrl)
                    .takeIf { it.exists() && it.length() > 0L }
            }
        }

    suspend fun loadStickerThumbnail(sticker: Sticker): Bitmap? = stickerRenderer.loadPreviewBitmap(sticker)

    suspend fun clearGifCache() {
        cacheManager.clearGifCache()
    }

    private fun triggerGifFetch(query: String) {
        gifRetryCounter++
        _state.update { it.copy(gifLoadingState = MediaLoadingState.Loading, statusMessage = null) }
        gifRequestFlow.value = query to gifRetryCounter
    }

    private suspend fun executeGifSearch(
        query: String,
        appendCursor: String?,
    ) {
        if (currentSensitiveField) {
            _state.update { it.copy(gifLoadingState = MediaLoadingState.Error(MediaError.SensitiveFieldBlocked)) }
            return
        }
        val prefs = preferencesFlow.value
        val config = GifProviderConfig(
            option = prefs.mediaGifProvider,
            apiKey = prefs.mediaGifApiKey.trim().ifEmpty { runtimeGifApiKey },
            proxyBaseUrl = prefs.mediaGifProxyBaseUrl,
        )
        if (!prefs.mediaGifSearchEnabled || prefs.mediaGifProvider == GifProviderOption.DISABLED) {
            _state.update {
                it.copy(
                    gifResults = emptyList(),
                    gifHasMore = false,
                    gifLoadingState = MediaLoadingState.Error(
                        MediaError.ProviderNotConfigured("GIF search is turned off"),
                    ),
                )
            }
            return
        }

        activeGifJob?.cancel()
        val job = scope.launch {
            _state.update { it.copy(gifLoadingState = MediaLoadingState.Loading) }
            try {
                val result = if (query.isBlank()) {
                    gifProvider.trending(cursor = appendCursor, limit = GIF_PAGE_LIMIT, config = config)
                } else {
                    gifProvider.search(query = query, cursor = appendCursor, limit = GIF_PAGE_LIMIT, config = config)
                }
                val suggestions = if (query.isNotBlank() && appendCursor == null) {
                    gifProvider.suggestions(query, config)
                } else {
                    _state.value.gifSuggestions
                }
                when (result) {
                    is MediaResult.Success -> {
                        val page = result.data
                        val merged = if (appendCursor == null) {
                            page.items
                        } else {
                            (_state.value.gifResults + page.items).distinctBy { it.id }
                        }
                        nextGifCursor = page.nextCursor
                        _state.update {
                            it.copy(
                                gifResults = merged,
                                gifHasMore = page.hasMore,
                                gifSuggestions = suggestions,
                                gifLoadingState = if (merged.isEmpty()) {
                                    MediaLoadingState.Empty
                                } else {
                                    MediaLoadingState.Loaded
                                },
                            )
                        }
                    }
                    is MediaResult.Failure -> {
                        _state.update {
                            it.copy(
                                gifLoadingState = MediaLoadingState.Error(result.error),
                                gifHasMore = false,
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                logger.warn(TAG, "GIF search failed", t)
                _state.update {
                    it.copy(gifLoadingState = MediaLoadingState.Error(MediaError.NetworkUnavailable))
                }
            }
        }
        activeGifJob = job
        job.join()
    }

    private fun applySkinToneToItem(
        item: EmojiItem,
        skinTone: EmojiSkinTonePreference,
    ): EmojiItem {
        val rendered = EmojiSkinToneMapper.applySkinTone(
            baseUnicode = item.unicode,
            supportsSkinTone = item.supportsSkinTone,
            skinTone = skinTone,
        )
        return if (rendered == item.unicode) item else item.copy(unicode = rendered)
    }

    fun onTrimMemory(level: Int) {
        if (CachePolicy.shouldTrimMemoryCache(level)) {
            cacheManager.releaseMemoryCache()
        }
    }

    /**
     * Cleans up ephemeral IME state and memory caches when `InputMethodService.onDestroy()` runs
     * WITHOUT cancelling the singleton [CoroutineScope], so recreating the IME service in the
     * same process keeps Emoji/GIF/Sticker panels fully functional.
     */
    fun onServiceDestroyed() {
        activeGifJob?.cancel()
        activeGifJob = null
        searchQueryFlow.value = ""
        currentSensitiveField = false
        currentNoPersonalizedLearning = false
        cacheManager.releaseMemoryCache()
        _state.update {
            it.copy(
                isPanelOpen = false,
                isSearchActive = false,
                searchQuery = "",
                previewGif = null,
                previewSticker = null,
                fallbackPrompt = null,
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

    private data class EmojiInputBundle(
        val usageMap: Map<String, com.callisto.keys.core.media.repository.EmojiUsageRecord>,
        val category: EmojiCategory,
        val skinTone: EmojiSkinTonePreference,
        val query: String,
        val showRecent: Boolean,
        val personalizedOrdering: Boolean = true,
    )

    private data class EmojiOutputBundle(
        val displayed: List<EmojiItem>,
        val recent: List<EmojiItem>,
        val favorites: List<EmojiItem>,
    )

    private data class StickerGifPersistenceBundle(
        val recentGifs: List<GifItem>,
        val favGifs: List<GifItem>,
        val packs: List<com.callisto.keys.core.media.model.StickerPack>,
        val recentStickers: List<Sticker>,
        val favStickers: List<Sticker>,
    )
}
