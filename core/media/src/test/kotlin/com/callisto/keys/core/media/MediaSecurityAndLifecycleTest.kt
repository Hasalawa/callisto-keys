package com.callisto.keys.core.media

import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.gif.GifProviderConfig
import com.callisto.keys.core.media.gif.GifUrlValidator
import com.callisto.keys.core.media.gif.HttpGifRemoteDataSource
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.insertion.ContentUriValidator
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.manager.MediaClock
import com.callisto.keys.core.media.model.EmojiItem
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.core.media.repository.InMemoryEmojiRepository
import com.callisto.keys.core.media.repository.InMemoryGifRepository
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MediaSecurityAndLifecycleTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun content_uri_validator_enforces_mime_sticker_id_and_root_confinement() {
        val tempRoot = createTempDir(prefix = "callisto_media_test_")
        try {
            val cacheDir = File(tempRoot, "media_share").apply { mkdirs() }
            val validFile = File(cacheDir, "sticker.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            val outsideFile = File(tempRoot, "outside.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }

            val cacheManager = mockk<MediaCacheManager>()
            every { cacheManager.isPathInsideApprovedRoots(validFile) } returns true
            every { cacheManager.isPathInsideApprovedRoots(outsideFile) } returns false

            val validator = ContentUriValidator(cacheManager)
            assertTrue(validator.isValidLocalMediaFile(validFile, "image/png"))
            assertFalse(validator.isValidLocalMediaFile(validFile, "application/octet-stream"))
            assertFalse(validator.isValidLocalMediaFile(outsideFile, "image/png"))
            assertTrue(validator.isValidStickerId("greetings_ayubowan"))
            assertFalse(validator.isValidStickerId("../secret"))
            assertFalse(validator.isValidStickerId("bad/path"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun gif_url_validator_blocks_link_local_cgnat_and_ipv6_private_addresses() {
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://169.254.169.254/metadata"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://100.64.1.1/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://[fe80::1]/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://[fd00::1]/gif"))
        assertFalse(GifUrlValidator.isSafeHttpsUrl("https://user@tenor.googleapis.com/v2"))
    }

    @Test
    fun onServiceDestroyed_keeps_singleton_scope_alive_and_incognito_blocks_emoji_usage() =
        runTest(mainRule.testDispatcher) {
            val emojiRepo = InMemoryEmojiRepository()
            val cacheManager = mockk<MediaCacheManager>(relaxed = true)
            val gifProvider = object : GifProvider {
                override val providerId = "test"
                override val providerName = "Test"
                override val attributionLabel = "Test"
                override fun isConfigured(config: GifProviderConfig) = true
                override suspend fun search(query: String, cursor: String?, limit: Int, config: GifProviderConfig) =
                    MediaResult.Success(GifPage(emptyList()))
                override suspend fun trending(cursor: String?, limit: Int, config: GifProviderConfig) =
                    MediaResult.Success(GifPage(emptyList()))
                override suspend fun suggestions(query: String, config: GifProviderConfig) = emptyList<String>()
            }
            val manager = CallistoMediaManager(
                emojiRepository = emojiRepo,
                gifRepository = InMemoryGifRepository(),
                stickerRepository = InMemoryStickerRepository(),
                gifProvider = gifProvider,
                gifRemoteDataSource = mockk<HttpGifRemoteDataSource>(relaxed = true),
                originalGifRenderer = mockk<OriginalGifRenderer>(relaxed = true),
                stickerRenderer = mockk<OriginalStickerRenderer>(relaxed = true),
                cacheManager = cacheManager,
                clock = MediaClock { 1_000L },
                dispatchers = mainRule.dispatchers,
                logger = NoOpCallistoLogger,
            )

            // Simulate IME service destroy/recreate cycle
            manager.onServiceDestroyed()
            verify(exactly = 1) { cacheManager.releaseMemoryCache() }

            // In incognito mode (noPersonalizedLearning = true), usage must NOT be recorded.
            manager.onPreferencesChanged(KeyboardPreferences())
            manager.onInputSessionUpdated(
                inputSessionToken = 2L,
                isSensitiveField = false,
                noPersonalizedLearning = true,
            )
            manager.onEmojiSelected(
                EmojiItem(
                    unicode = "😊",
                    name = "smile",
                    category = com.callisto.keys.core.media.model.EmojiCategory.SMILEYS_EMOTION,
                    keywords = listOf("smile", "happy"),
                ),
            )
            advanceUntilIdle()
            assertTrue(manager.state.value.recentEmojis.isEmpty())

            // After switching to normal mode, the singleton coroutine scope must STILL work.
            manager.onInputSessionUpdated(
                inputSessionToken = 3L,
                isSensitiveField = false,
                noPersonalizedLearning = false,
            )
            manager.onEmojiSelected(
                EmojiItem(
                    unicode = "😊",
                    name = "smile",
                    category = com.callisto.keys.core.media.model.EmojiCategory.SMILEYS_EMOTION,
                    keywords = listOf("smile", "happy"),
                ),
            )
            advanceUntilIdle()
            assertEquals(1, manager.state.value.recentEmojis.size)

            manager.release()
        }
}
