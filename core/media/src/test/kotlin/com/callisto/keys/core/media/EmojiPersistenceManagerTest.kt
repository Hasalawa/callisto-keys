package com.callisto.keys.core.media

import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.common.MediaResult
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.gif.GifProviderConfig
import com.callisto.keys.core.media.gif.HttpGifRemoteDataSource
import com.callisto.keys.core.media.gif.OriginalGifRenderer
import com.callisto.keys.core.media.manager.CallistoMediaManager
import com.callisto.keys.core.media.manager.MediaClock
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.core.media.model.GifPage
import com.callisto.keys.core.media.model.MediaInsertEvent
import com.callisto.keys.core.media.repository.InMemoryEmojiRepository
import com.callisto.keys.core.media.repository.InMemoryGifRepository
import com.callisto.keys.core.media.repository.InMemoryStickerRepository
import com.callisto.keys.core.media.sticker.OriginalStickerRenderer
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.EmojiSkinTonePreference
import io.mockk.mockk
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmojiPersistenceManagerTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun createManager(
        clockNow: () -> Long,
        emojiRepo: InMemoryEmojiRepository = InMemoryEmojiRepository(),
    ): CallistoMediaManager {
        val fakeProvider = object : GifProvider {
            override val providerId: String = "fake"
            override val providerName: String = "Fake"
            override val attributionLabel: String = ""
            override fun isConfigured(config: GifProviderConfig): Boolean = false
            override suspend fun search(query: String, cursor: String?, limit: Int, config: GifProviderConfig) =
                MediaResult.Success(GifPage(emptyList()))
            override suspend fun trending(cursor: String?, limit: Int, config: GifProviderConfig) =
                MediaResult.Success(GifPage(emptyList()))
            override suspend fun suggestions(query: String, config: GifProviderConfig): List<String> = emptyList()
        }
        return CallistoMediaManager(
            emojiRepository = emojiRepo,
            gifRepository = InMemoryGifRepository(),
            stickerRepository = InMemoryStickerRepository(),
            gifProvider = fakeProvider,
            gifRemoteDataSource = mockk<HttpGifRemoteDataSource>(relaxed = true),
            originalGifRenderer = mockk<OriginalGifRenderer>(relaxed = true),
            stickerRenderer = mockk<OriginalStickerRenderer>(relaxed = true),
            cacheManager = mockk<MediaCacheManager>(relaxed = true),
            clock = MediaClock { clockNow() },
            dispatchers = mainRule.dispatchers,
            logger = mockk<CallistoLogger>(relaxed = true),
        )
    }

    @Test
    fun recent_emojis_deduplicate_sort_by_frequency_and_recency_and_clear() = runTest(mainRule.testDispatcher) {
        var now = 1_000L
        val emojiRepo = InMemoryEmojiRepository()
        val manager = createManager(clockNow = { now }, emojiRepo = emojiRepo)
        val emitted = mutableListOf<MediaInsertEvent>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.insertEvents.collect { emitted += it }
        }
        try {
            manager.selectEmojiCategory(EmojiCategory.SMILEYS_EMOTION)
            advanceUntilIdle()
            val laughing = manager.state.value.emojis.first { it.unicode == "😂" }
            val heart = manager.state.value.emojis.first { it.unicode == "😍" }

            manager.onEmojiSelected(laughing)
            now = 2_000L
            manager.onEmojiSelected(laughing) // count = 2
            now = 3_000L
            manager.onEmojiSelected(heart) // count = 1, newer timestamp
            advanceUntilIdle()

            assertEquals(listOf("😂", "😂", "😍"), emitted.filterIsInstance<MediaInsertEvent.CommitEmoji>().map { it.text })

            manager.selectEmojiCategory(EmojiCategory.FREQUENTLY_USED)
            advanceUntilIdle()
            assertEquals(listOf("😂", "😍"), manager.state.value.recentEmojis.map { it.unicode })
            assertEquals(listOf("😂", "😍"), manager.state.value.emojis.map { it.unicode })

            // Remove individual recent
            manager.removeRecentEmoji(laughing)
            advanceUntilIdle()
            assertEquals(listOf("😍"), manager.state.value.recentEmojis.map { it.unicode })

            // Toggle favorite & clear all recent (favorite preserved)
            manager.toggleEmojiFavorite(heart)
            advanceUntilIdle()
            manager.clearRecentEmojis()
            advanceUntilIdle()
            assertTrue(manager.state.value.recentEmojis.isEmpty())
            assertEquals(listOf("😍"), manager.state.value.favoriteEmojis.map { it.unicode })
        } finally {
            collectJob.cancel()
            manager.release()
        }
    }

    @Test
    fun search_filters_by_english_and_sinhala_with_skin_tone_applied() = runTest(mainRule.testDispatcher) {
        val manager = createManager(clockNow = { 5_000L })
        try {
            manager.selectSkinTone(EmojiSkinTonePreference.DARK)
            manager.updateSearchQuery("හරි")
            advanceUntilIdle()
            val unicodeResults = manager.state.value.emojis.map { it.unicode }
            assertTrue("Expected dark-toned thumbs up in results: $unicodeResults", unicodeResults.contains("👍🏿"))
        } finally {
            manager.release()
        }
    }
}
