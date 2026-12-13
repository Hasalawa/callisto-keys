package com.callisto.keys.core.media.repository

import com.callisto.keys.core.media.emoji.UnicodeEmojiCatalog
import com.callisto.keys.core.media.model.EmojiCategory
import com.callisto.keys.core.media.model.EmojiItem
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.model.StickerPack
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

data class EmojiUsageRecord(
    val baseUnicode: String,
    val lastRenderedUnicode: String,
    val usageCount: Int,
    val lastUsedAt: Long,
    val isFavorite: Boolean,
)

interface EmojiRepository {
    fun observeUsage(): Flow<Map<String, EmojiUsageRecord>>
    suspend fun recordUsage(baseUnicode: String, renderedUnicode: String, timestampMs: Long)
    suspend fun toggleFavorite(baseUnicode: String, renderedUnicode: String, timestampMs: Long): Boolean
    suspend fun removeRecent(baseUnicode: String)
    suspend fun clearRecent()
}

interface GifRepository {
    fun observeRecent(): Flow<List<GifItem>>
    fun observeFavorites(): Flow<List<GifItem>>
    suspend fun recordSelection(gif: GifItem, timestampMs: Long)
    suspend fun toggleFavorite(gif: GifItem, timestampMs: Long): Boolean
    suspend fun clearRecent()
}

interface StickerRepository {
    fun observePacks(disabledPackIds: Set<String>): Flow<List<StickerPack>>
    fun observeRecent(): Flow<List<Sticker>>
    fun observeFavorites(): Flow<List<Sticker>>
    suspend fun recordSelection(sticker: Sticker, timestampMs: Long)
    suspend fun toggleFavorite(sticker: Sticker, timestampMs: Long): Boolean
    suspend fun saveImportedSticker(sticker: Sticker)
    suspend fun removeImportedSticker(stickerId: String)
    suspend fun clearRecent()
}

class InMemoryEmojiRepository : EmojiRepository {
    private val usage = MutableStateFlow<Map<String, EmojiUsageRecord>>(emptyMap())

    override fun observeUsage(): Flow<Map<String, EmojiUsageRecord>> = usage

    override suspend fun recordUsage(baseUnicode: String, renderedUnicode: String, timestampMs: Long) {
        val current = usage.value[baseUnicode]
        val updated = EmojiUsageRecord(
            baseUnicode = baseUnicode,
            lastRenderedUnicode = renderedUnicode,
            usageCount = (current?.usageCount ?: 0) + 1,
            lastUsedAt = timestampMs,
            isFavorite = current?.isFavorite ?: false,
        )
        usage.value = usage.value + (baseUnicode to updated)
    }

    override suspend fun toggleFavorite(
        baseUnicode: String,
        renderedUnicode: String,
        timestampMs: Long,
    ): Boolean {
        val current = usage.value[baseUnicode]
        val nextFav = !(current?.isFavorite ?: false)
        val updated = EmojiUsageRecord(
            baseUnicode = baseUnicode,
            lastRenderedUnicode = renderedUnicode,
            usageCount = current?.usageCount ?: 0,
            lastUsedAt = current?.lastUsedAt ?: timestampMs,
            isFavorite = nextFav,
        )
        usage.value = usage.value + (baseUnicode to updated)
        return nextFav
    }

    override suspend fun removeRecent(baseUnicode: String) {
        val current = usage.value[baseUnicode] ?: return
        if (current.isFavorite) {
            usage.value = usage.value + (baseUnicode to current.copy(usageCount = 0, lastUsedAt = 0L))
        } else {
            usage.value = usage.value - baseUnicode
        }
    }

    override suspend fun clearRecent() {
        usage.value = usage.value.mapNotNull { (k, v) ->
            if (v.isFavorite) k to v.copy(usageCount = 0, lastUsedAt = 0L) else null
        }.toMap()
    }
}

class InMemoryGifRepository : GifRepository {
    private val items = MutableStateFlow<Map<String, GifItem>>(emptyMap())

    override fun observeRecent(): Flow<List<GifItem>> =
        items.map { map ->
            map.values.filter { it.usageCount > 0 }.sortedByDescending { it.lastUsedAt }
        }

    override fun observeFavorites(): Flow<List<GifItem>> =
        items.map { map ->
            map.values.filter { it.isFavorite }.sortedByDescending { it.lastUsedAt }
        }

    override suspend fun recordSelection(gif: GifItem, timestampMs: Long) {
        val existing = items.value[gif.id]
        items.value = items.value + (
            gif.id to gif.copy(
                isFavorite = existing?.isFavorite ?: gif.isFavorite,
                usageCount = (existing?.usageCount ?: 0) + 1,
                lastUsedAt = timestampMs,
            )
            )
    }

    override suspend fun toggleFavorite(gif: GifItem, timestampMs: Long): Boolean {
        val existing = items.value[gif.id]
        val nextFav = !(existing?.isFavorite ?: gif.isFavorite)
        items.value = items.value + (
            gif.id to gif.copy(
                isFavorite = nextFav,
                usageCount = existing?.usageCount ?: gif.usageCount,
                lastUsedAt = timestampMs,
            )
            )
        return nextFav
    }

    override suspend fun clearRecent() {
        items.value = items.value.mapNotNull { (k, v) ->
            if (v.isFavorite) k to v.copy(usageCount = 0) else null
        }.toMap()
    }
}

class InMemoryStickerRepository(
    private val importedPathResolver: (Sticker) -> Sticker = { it },
) : StickerRepository {
    private val imported = MutableStateFlow<List<Sticker>>(emptyList())
    private val usage = MutableStateFlow<Map<String, Pair<Int, Long>>>(emptyMap())
    private val favorites = MutableStateFlow<Set<String>>(emptySet())

    override fun observePacks(disabledPackIds: Set<String>): Flow<List<StickerPack>> =
        imported.map { custom ->
            val builtIn = BuiltInStickerCatalog.builtInPacks.map { pack ->
                pack.copy(
                    isEnabled = !disabledPackIds.contains(pack.id),
                    stickers = pack.stickers.map { s ->
                        val resolved = importedPathResolver(s)
                        val stats = usage.value[s.id]
                        resolved.copy(
                            isFavorite = favorites.value.contains(s.id),
                            usageCount = stats?.first ?: 0,
                            lastUsedAt = stats?.second ?: 0L,
                        )
                    },
                )
            }
            val customPack = StickerPack(
                id = BuiltInStickerCatalog.CUSTOM_PACK_ID,
                name = "Custom",
                description = "Your locally imported sticker images",
                author = "User",
                badgeEmoji = "🖼️",
                isBuiltIn = false,
                isEnabled = !disabledPackIds.contains(BuiltInStickerCatalog.CUSTOM_PACK_ID),
                stickers = custom.map { s ->
                    val stats = usage.value[s.id]
                    s.copy(
                        isFavorite = favorites.value.contains(s.id),
                        usageCount = stats?.first ?: 0,
                        lastUsedAt = stats?.second ?: 0L,
                    )
                },
            )
            builtIn + customPack
        }

    override fun observeRecent(): Flow<List<Sticker>> =
        usage.map { map ->
            val all = (BuiltInStickerCatalog.allBuiltInStickers + imported.value).associateBy { it.id }
            map.entries
                .filter { it.value.first > 0 }
                .sortedByDescending { it.value.second }
                .mapNotNull { (id, stats) ->
                    all[id]?.let(importedPathResolver)?.copy(
                        usageCount = stats.first,
                        lastUsedAt = stats.second,
                        isFavorite = favorites.value.contains(id),
                    )
                }
        }

    override fun observeFavorites(): Flow<List<Sticker>> =
        favorites.map { favIds ->
            val all = (BuiltInStickerCatalog.allBuiltInStickers + imported.value).associateBy { it.id }
            favIds.mapNotNull { id ->
                val stats = usage.value[id]
                all[id]?.let(importedPathResolver)?.copy(
                    isFavorite = true,
                    usageCount = stats?.first ?: 0,
                    lastUsedAt = stats?.second ?: 0L,
                )
            }
        }

    override suspend fun recordSelection(sticker: Sticker, timestampMs: Long) {
        val cur = usage.value[sticker.id]
        usage.value = usage.value + (sticker.id to (((cur?.first ?: 0) + 1) to timestampMs))
    }

    override suspend fun toggleFavorite(sticker: Sticker, timestampMs: Long): Boolean {
        val next = !favorites.value.contains(sticker.id)
        favorites.value = if (next) favorites.value + sticker.id else favorites.value - sticker.id
        return next
    }

    override suspend fun saveImportedSticker(sticker: Sticker) {
        imported.value = imported.value.filterNot { it.id == sticker.id } + sticker
    }

    override suspend fun removeImportedSticker(stickerId: String) {
        imported.value = imported.value.filterNot { it.id == stickerId }
    }

    override suspend fun clearRecent() {
        usage.value = emptyMap()
    }
}

object EmojiSortingStrategy {
    /**
     * Sorts recent emojis by combined recency and log-dampened frequency so both newly tapped
     * emojis and long-standing favorites rank predictably.
     */
    fun sortRecent(records: Collection<EmojiUsageRecord>, nowMs: Long): List<EmojiUsageRecord> {
        return records
            .filter { it.usageCount > 0 }
            .sortedByDescending { rec ->
                val ageHours = ((nowMs - rec.lastUsedAt).coerceAtLeast(0L) / 3_600_000.0)
                val recencyScore = 100.0 / (1.0 + ageHours * 0.25)
                val freqBonus = kotlin.math.ln((rec.usageCount + 1).toDouble()) * 12.0
                recencyScore + freqBonus
            }
    }

    fun resolveAllWithUsage(
        usageMap: Map<String, EmojiUsageRecord>,
        category: EmojiCategory? = null,
    ): List<EmojiItem> {
        return UnicodeEmojiCatalog.allEmojis
            .asSequence()
            .filter { category == null || it.category == category }
            .map { base ->
                val rec = usageMap[base.unicode]
                if (rec == null) {
                    base
                } else {
                    base.copy(
                        isFavorite = rec.isFavorite,
                        usageCount = rec.usageCount,
                        lastUsedAt = rec.lastUsedAt,
                    )
                }
            }
            .toList()
    }
}
