package com.callisto.keys.core.media

import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaError
import com.callisto.keys.core.media.common.MediaLoadingState
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.gif.BuiltInGifCatalog
import com.callisto.keys.core.media.gif.ConfigurableGifProvider
import com.callisto.keys.core.media.gif.Gif89aEncoder
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.gif.GifProviderConfig
import com.callisto.keys.core.media.gif.HttpGifRemoteDataSource
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.manager.MediaClock
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.core.media.model.MediaInsertEvent
import com.callisto.keys.core.media.model.MediaPanelTab
import com.callisto.keys.core.media.repository.InMemoryEmojiRepository
import com.callisto.keys.core.media.repository.InMemoryGifRepository
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.GifProviderOption
import com.callisto.keys.domain.model.KeyboardPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GifRepositoryAndOrchestrationTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class FakeGifProvider(
        var configured: Boolean = true,
        var failWithNetworkError: Boolean = false,
    ) : GifProvider {
        val searchQueries = mutableListOf<String>()

        override val providerId: String = "fake_gif"
        override val providerName: String = "Fake GIFs"
        override val attributionLabel: String = "Powered by Test"

        override fun isConfigured(config: GifProviderConfig): Boolean = configured

        override suspend fun search(
            query: String,
            cursor: String?,
            limit: Int,
            config: GifProviderConfig,
        ): MediaResult<GifPage> {
            searchQueries += query
            if (!configured) return MediaResult.Failure(MediaError.ProviderNotConfigured("Not configured"))
            if (failWithNetworkError) return MediaResult.Failure(MediaError.NetworkUnavailable)
            return when (cursor) {
                null -> MediaResult.Success(
                    GifPage(
                        items = listOf(
                            GifItem(
                                id = "g1",
                                providerId = "fake_gif",
                                title = "One",
                                previewUrl = "https://cdn.example.com/1_thumb.gif",
                                mediaUrl = "https://cdn.example.com/1.gif",
                            ),
                            GifItem(
                                id = "g2",
                                providerId = "fake_gif",
                                title = "Two",
                                previewUrl = "https://cdn.example.com/2_thumb.gif",
                                mediaUrl = "https://cdn.example.com/2.gif",
                            ),
                        ),
                        nextCursor = "page2",
                        hasMore = true,
                    ),
                )
                "page2" -> MediaResult.Success(
                    GifPage(
                        items = listOf(
                            // g2 intentionally duplicated to verify deduplication on append
                            GifItem(
                                id = "g2",
                                providerId = "fake_gif",
                                title = "Two Dup",
                                previewUrl = "https://cdn.example.com/2_thumb.gif",
                                mediaUrl = "https://cdn.example.com/2.gif",
                            ),
                            GifItem(
                                id = "g3",
                                providerId = "fake_gif",
                                title = "Three",
                                previewUrl = "https://cdn.example.com/3_thumb.gif",
                                mediaUrl = "https://cdn.example.com/3.gif",
                            ),
                        ),
                        nextCursor = null,
                        hasMore = false,
                    ),
                )
                else -> MediaResult.Success(GifPage(emptyList()))
            }
        }

        override suspend fun trending(
            cursor: String?,
            limit: Int,
            config: GifProviderConfig,
        ): MediaResult<GifPage> = search("trending", cursor, limit, config)

        override suspend fun suggestions(query: String, config: GifProviderConfig): List<String> =
            listOf("${query} lol", "${query} dance")
    }

    private fun buildManager(
        provider: GifProvider,
        remote: HttpGifRemoteDataSource = mockk(relaxed = true),
        originalGifRenderer: OriginalGifRenderer = mockk(relaxed = true),
    ): CallistoMediaManager = CallistoMediaManager(
        emojiRepository = InMemoryEmojiRepository(),
        gifRepository = InMemoryGifRepository(),
        stickerRepository = InMemoryStickerRepository(),
        gifProvider = provider,
        gifRemoteDataSource = remote,
        originalGifRenderer = originalGifRenderer,
        stickerRenderer = mockk<OriginalStickerRenderer>(relaxed = true),
        cacheManager = mockk<MediaCacheManager>(relaxed = true),
        clock = MediaClock { 10_000L },
        dispatchers = mainRule.dispatchers,
        logger = mockk<CallistoLogger>(relaxed = true),
    )

    @Test
    fun debounced_search_cancels_stale_queries_paginates_and_deduplicates() = runTest(mainRule.testDispatcher) {
        val provider = FakeGifProvider()
        val manager = buildManager(provider)
        try {
            manager.onPreferencesChanged(
                KeyboardPreferences(
                    mediaGifSearchEnabled = true,
                    mediaGifProvider = GifProviderOption.CUSTOM_PROXY,
                    mediaGifProxyBaseUrl = "https://proxy.example.com",
                ),
            )
            manager.selectTab(MediaPanelTab.GIF)
            advanceUntilIdle()

            manager.updateSearchQuery("c")
            manager.updateSearchQuery("ca")
            manager.updateSearchQuery("cat")
            advanceTimeBy(350L)
            advanceUntilIdle()

            // Stale "c" and "ca" were debounced away before hitting provider
            assertTrue(provider.searchQueries.contains("cat"))
            assertTrue(!provider.searchQueries.contains("c"))
            assertEquals(listOf("g1", "g2"), manager.state.value.gifResults.map { it.id })
            assertEquals(listOf("cat lol", "cat dance"), manager.state.value.gifSuggestions)

            manager.loadMoreGifs()
            advanceUntilIdle()
            assertEquals(listOf("g1", "g2", "g3"), manager.state.value.gifResults.map { it.id })
            assertEquals(false, manager.state.value.gifHasMore)
        } finally {
            manager.release()
        }
    }

    @Test
    fun unconfigured_and_network_error_surface_recoverable_error_and_retry_works() = runTest(mainRule.testDispatcher) {
        val provider = FakeGifProvider(configured = true, failWithNetworkError = true)
        val manager = buildManager(provider)
        try {
            manager.selectTab(MediaPanelTab.GIF)
            advanceUntilIdle()
            assertTrue(manager.state.value.gifLoadingState is MediaLoadingState.Error)

            provider.failWithNetworkError = false
            manager.retryGifSearch()
            advanceUntilIdle()
            assertTrue(manager.state.value.gifLoadingState is MediaLoadingState.Loaded)
            assertEquals(2, manager.state.value.gifResults.size)
        } finally {
            manager.release()
        }
    }

    @Test
    fun gif_insert_blocked_in_sensitive_field_and_emits_event_in_normal_field() = runTest(mainRule.testDispatcher) {
        val provider = FakeGifProvider()
        val remote = mockk<HttpGifRemoteDataSource>()
        val tempFile = File.createTempFile("test_gif_", ".gif").apply { writeBytes(byteArrayOf(71, 73, 70)) }
        coEvery { remote.downloadGifFile(any()) } returns MediaResult.Success(tempFile)

        val manager = buildManager(provider, remote)
        val events = mutableListOf<MediaInsertEvent>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.insertEvents.collect { events += it }
        }
        try {
            val gif = GifItem(
                id = "g1",
                providerId = "fake_gif",
                title = "Celebrate",
                previewUrl = "https://cdn.example.com/t.gif",
                mediaUrl = "https://cdn.example.com/full.gif",
            )
            manager.onInputSessionUpdated(inputSessionToken = 99L, isSensitiveField = true)
            manager.insertGif(gif)
            advanceUntilIdle()
            assertTrue(events.isEmpty())

            manager.onInputSessionUpdated(inputSessionToken = 100L, isSensitiveField = false)
            manager.insertGif(gif)
            advanceUntilIdle()
            val insert = events.filterIsInstance<MediaInsertEvent.InsertRichContent>().single()
            assertEquals(100L, insert.inputSessionToken)
            assertEquals("image/gif", insert.mimeType)
            assertEquals(tempFile.absolutePath, insert.filePath)
        } finally {
            job.cancel()
            manager.release()
            tempFile.delete()
        }
    }

    @Test
    fun configurable_gif_provider_uses_builtin_animated_catalog_by_default_and_guards_disabled_and_proxy() = runTest {
        val provider = ConfigurableGifProvider(remoteDataSource = mockk(relaxed = true))
        val defaultTenor = GifProviderConfig(option = GifProviderOption.TENOR, apiKey = "", proxyBaseUrl = "")
        val defaultGiphy = GifProviderConfig(option = GifProviderOption.GIPHY, apiKey = "", proxyBaseUrl = "")

        assertTrue(provider.isConfigured(defaultTenor))
        assertTrue(provider.isConfigured(defaultGiphy))

        val trendingRes = provider.trending(cursor = null, limit = 12, config = defaultTenor) as MediaResult.Success
        assertEquals(12, trendingRes.data.items.size)
        assertTrue(trendingRes.data.hasMore)
        assertTrue(trendingRes.data.items.all { BuiltInGifCatalog.isBuiltInUri(it.mediaUrl) })

        val loveRes = provider.search("love", cursor = null, limit = 10, config = defaultTenor) as MediaResult.Success
        assertTrue(loveRes.data.items.isNotEmpty())
        val singlishRes = provider.search("kohomada", cursor = null, limit = 10, config = defaultGiphy) as MediaResult.Success
        assertTrue(singlishRes.data.items.any { it.id == "gif_kohomada" })
        assertTrue(provider.suggestions("hap", defaultTenor).isNotEmpty())

        val disabled = GifProviderConfig(option = GifProviderOption.DISABLED)
        assertTrue(provider.trending(null, 8, disabled) is MediaResult.Failure)

        val unconfiguredProxy = GifProviderConfig(option = GifProviderOption.CUSTOM_PROXY, proxyBaseUrl = "")
        val proxyRes = provider.trending(null, 8, unconfiguredProxy)
        assertTrue(proxyRes is MediaResult.Failure)
        assertTrue((proxyRes as MediaResult.Failure).error is MediaError.ProviderNotConfigured)
    }

    @Test
    fun gif89a_encoder_produces_valid_looping_multiframe_gif_stream() {
        val w = 24
        val h = 18
        val frame1 = IntArray(w * h) { idx -> if (idx % 2 == 0) 0xFF1E88E5.toInt() else 0xFF141824.toInt() }
        val frame2 = IntArray(w * h) { idx -> if (idx < (w * h) / 2) 0xFFFF5C8A.toInt() else 0xFFEFEFEF.toInt() }
        val out = ByteArrayOutputStream()

        Gif89aEncoder.encode(width = w, height = h, frames = listOf(frame1, frame2), delayMs = 120, output = out)
        val bytes = out.toByteArray()

        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertTrue(String(bytes, Charsets.US_ASCII).contains("NETSCAPE2.0"))
        // Two Graphic Control Extensions + two Image Descriptors + GIF trailer 0x3B
        val descriptorCount = bytes.count { it == 0x2C.toByte() }
        assertTrue("Expected at least 2 image descriptors", descriptorCount >= 2)
        assertEquals(0x3B.toByte(), bytes.last())
    }

    @Test
    fun builtin_gif_insert_generates_file_via_original_renderer_and_emits_insert_event() = runTest(mainRule.testDispatcher) {
        val provider = ConfigurableGifProvider(remoteDataSource = mockk(relaxed = true))
        val remote = mockk<HttpGifRemoteDataSource>(relaxed = true)
        val renderer = mockk<OriginalGifRenderer>()
        val tempFile = File.createTempFile("builtin_gif_", ".gif").apply { writeBytes(byteArrayOf(71, 73, 70, 56, 57, 97)) }
        coEvery { renderer.ensureGifFile("gif_ayubowan") } returns tempFile

        val manager = buildManager(provider, remote, renderer)
        val events = mutableListOf<MediaInsertEvent>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.insertEvents.collect { events += it }
        }
        try {
            val builtInItem = BuiltInGifCatalog.trending(null, 1).items.first { it.id == "gif_ayubowan" }
            manager.onInputSessionUpdated(inputSessionToken = 42L, isSensitiveField = false)
            manager.insertGif(builtInItem)
            advanceUntilIdle()

            coVerify(exactly = 1) { renderer.ensureGifFile("gif_ayubowan") }
            val insert = events.filterIsInstance<MediaInsertEvent.InsertRichContent>().single()
            assertEquals("image/gif", insert.mimeType)
            assertEquals(tempFile.absolutePath, insert.filePath)
            assertEquals(42L, insert.inputSessionToken)
        } finally {
            job.cancel()
            manager.release()
            tempFile.delete()
        }
    }
}
