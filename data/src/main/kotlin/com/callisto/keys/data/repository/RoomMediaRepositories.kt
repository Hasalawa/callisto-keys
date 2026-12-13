package com.callisto.keys.data.repository

import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.model.StickerPack
import com.callisto.keys.core.media.repository.EmojiRepository
import com.callisto.keys.core.media.repository.EmojiUsageRecord
import com.callisto.keys.core.media.repository.GifRepository
import com.callisto.keys.core.media.repository.StickerRepository
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import com.callisto.keys.data.local.EmojiUsageDao
import com.callisto.keys.data.local.EmojiUsageEntity
import com.callisto.keys.data.local.GifItemDao
import com.callisto.keys.data.local.GifItemEntity
import com.callisto.keys.data.local.ImportedStickerDao
import com.callisto.keys.data.local.ImportedStickerEntity
import com.callisto.keys.data.local.StickerUsageDao
import com.callisto.keys.data.local.StickerUsageEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomEmojiRepository @Inject constructor(
    private val dao: EmojiUsageDao,
    private val dispatchers: DispatcherProvider,
) : EmojiRepository {

    override fun observeUsage(): Flow<Map<String, EmojiUsageRecord>> =
        dao.observeAll().map { rows ->
            rows.associate { it.baseUnicode to it.toDomain() }
        }

    override suspend fun recordUsage(
        baseUnicode: String,
        renderedUnicode: String,
        timestampMs: Long,
    ) = withContext(dispatchers.io) {
        val current = dao.getByUnicode(baseUnicode)
        dao.upsert(
            EmojiUsageEntity(
                baseUnicode = baseUnicode,
                lastRenderedUnicode = renderedUnicode,
                usageCount = (current?.usageCount ?: 0) + 1,
                lastUsedAt = timestampMs,
                isFavorite = current?.isFavorite ?: false,
            ),
        )
    }

    override suspend fun toggleFavorite(
        baseUnicode: String,
        renderedUnicode: String,
        timestampMs: Long,
    ): Boolean = withContext(dispatchers.io) {
        val current = dao.getByUnicode(baseUnicode)
        val nextFav = !(current?.isFavorite ?: false)
        dao.upsert(
            EmojiUsageEntity(
                baseUnicode = baseUnicode,
                lastRenderedUnicode = current?.lastRenderedUnicode ?: renderedUnicode,
                usageCount = current?.usageCount ?: 0,
                lastUsedAt = current?.lastUsedAt ?: timestampMs,
                isFavorite = nextFav,
            ),
        )
        nextFav
    }

    override suspend fun removeRecent(baseUnicode: String) = withContext(dispatchers.io) {
        val current = dao.getByUnicode(baseUnicode) ?: return@withContext
        if (current.isFavorite) {
            dao.upsert(current.copy(usageCount = 0, lastUsedAt = 0L))
        } else {
            dao.delete(baseUnicode)
        }
    }

    override suspend fun clearRecent() = withContext(dispatchers.io) {
        dao.resetRecentForFavorites()
        dao.deleteNonFavorites()
    }
}

@Singleton
class RoomGifRepository @Inject constructor(
    private val dao: GifItemDao,
    private val dispatchers: DispatcherProvider,
) : GifRepository {

    override fun observeRecent(): Flow<List<GifItem>> =
        dao.observeRecent().map { rows -> rows.map { it.toDomain() } }

    override fun observeFavorites(): Flow<List<GifItem>> =
        dao.observeFavorites().map { rows -> rows.map { it.toDomain() } }

    override suspend fun recordSelection(gif: GifItem, timestampMs: Long) = withContext(dispatchers.io) {
        val existing = dao.getById(gif.id)
        dao.upsert(
            GifItemEntity.fromDomain(
                gif.copy(
                    isFavorite = existing?.isFavorite ?: gif.isFavorite,
                    usageCount = (existing?.usageCount ?: 0) + 1,
                    lastUsedAt = timestampMs,
                ),
            ),
        )
    }

    override suspend fun toggleFavorite(gif: GifItem, timestampMs: Long): Boolean = withContext(dispatchers.io) {
        val existing = dao.getById(gif.id)
        val nextFav = !(existing?.isFavorite ?: gif.isFavorite)
        dao.upsert(
            GifItemEntity.fromDomain(
                gif.copy(
                    isFavorite = nextFav,
                    usageCount = existing?.usageCount ?: gif.usageCount,
                    lastUsedAt = timestampMs,
                ),
            ),
        )
        nextFav
    }

    override suspend fun clearRecent() = withContext(dispatchers.io) {
        dao.resetRecentForFavorites()
        dao.deleteNonFavorites()
    }
}

@Singleton
class RoomStickerRepository @Inject constructor(
    private val usageDao: StickerUsageDao,
    private val importedDao: ImportedStickerDao,
    private val dispatchers: DispatcherProvider,
) : StickerRepository {

    override fun observePacks(disabledPackIds: Set<String>): Flow<List<StickerPack>> =
        combine(
            usageDao.observeAll(),
            importedDao.observeAll(),
        ) { usageRows, importedRows ->
            val usageMap = usageRows.associateBy { it.stickerId }
            val builtIn = BuiltInStickerCatalog.builtInPacks.map { pack ->
                pack.copy(
                    isEnabled = !disabledPackIds.contains(pack.id),
                    stickers = pack.stickers.map { sticker ->
                        val stats = usageMap[sticker.id]
                        sticker.copy(
                            isFavorite = stats?.isFavorite ?: false,
                            usageCount = stats?.usageCount ?: 0,
                            lastUsedAt = stats?.lastUsedAt ?: 0L,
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
                stickers = importedRows.map { row ->
                    val stats = usageMap[row.id]
                    row.toDomain(
                        usageCount = stats?.usageCount ?: 0,
                        lastUsedAt = stats?.lastUsedAt ?: 0L,
                        isFavorite = stats?.isFavorite ?: false,
                    )
                },
            )
            builtIn + customPack
        }

    override fun observeRecent(): Flow<List<Sticker>> =
        combine(
            usageDao.observeAll(),
            importedDao.observeAll(),
        ) { usageRows, importedRows ->
            val catalog = buildStickerLookup(importedRows)
            usageRows
                .filter { it.usageCount > 0 }
                .sortedByDescending { it.lastUsedAt }
                .mapNotNull { stat ->
                    catalog[stat.stickerId]?.copy(
                        usageCount = stat.usageCount,
                        lastUsedAt = stat.lastUsedAt,
                        isFavorite = stat.isFavorite,
                    )
                }
        }

    override fun observeFavorites(): Flow<List<Sticker>> =
        combine(
            usageDao.observeAll(),
            importedDao.observeAll(),
        ) { usageRows, importedRows ->
            val catalog = buildStickerLookup(importedRows)
            usageRows
                .filter { it.isFavorite }
                .sortedByDescending { it.lastUsedAt }
                .mapNotNull { stat ->
                    catalog[stat.stickerId]?.copy(
                        usageCount = stat.usageCount,
                        lastUsedAt = stat.lastUsedAt,
                        isFavorite = true,
                    )
                }
        }

    override suspend fun recordSelection(sticker: Sticker, timestampMs: Long) = withContext(dispatchers.io) {
        val current = usageDao.getById(sticker.id)
        usageDao.upsert(
            StickerUsageEntity(
                stickerId = sticker.id,
                usageCount = (current?.usageCount ?: 0) + 1,
                lastUsedAt = timestampMs,
                isFavorite = current?.isFavorite ?: false,
            ),
        )
    }

    override suspend fun toggleFavorite(sticker: Sticker, timestampMs: Long): Boolean =
        withContext(dispatchers.io) {
            val current = usageDao.getById(sticker.id)
            val nextFav = !(current?.isFavorite ?: false)
            usageDao.upsert(
                StickerUsageEntity(
                    stickerId = sticker.id,
                    usageCount = current?.usageCount ?: 0,
                    lastUsedAt = current?.lastUsedAt ?: timestampMs,
                    isFavorite = nextFav,
                ),
            )
            nextFav
        }

    override suspend fun saveImportedSticker(sticker: Sticker) = withContext(dispatchers.io) {
        importedDao.upsert(
            ImportedStickerEntity(
                id = sticker.id,
                displayName = sticker.displayName,
                localFilePath = sticker.localFilePath,
                mimeType = sticker.mimeType,
                fileSizeBytes = sticker.fileSizeBytes,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun removeImportedSticker(stickerId: String) = withContext(dispatchers.io) {
        importedDao.deleteById(stickerId)
    }

    override suspend fun clearRecent() = withContext(dispatchers.io) {
        usageDao.resetRecentForFavorites()
        usageDao.deleteNonFavorites()
    }

    private fun buildStickerLookup(importedRows: List<ImportedStickerEntity>): Map<String, Sticker> =
        (BuiltInStickerCatalog.allBuiltInStickers + importedRows.map { it.toDomain() })
            .associateBy { it.id }
}
