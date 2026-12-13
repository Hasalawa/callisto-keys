package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.callisto.keys.core.media.model.GifItem
import com.callisto.keys.core.media.model.Sticker
import com.callisto.keys.core.media.repository.EmojiUsageRecord
import com.callisto.keys.core.media.sticker.BuiltInStickerCatalog
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "media_emoji_usage",
    indices = [
        Index(value = ["lastUsedAt"]),
        Index(value = ["isFavorite"]),
    ],
)
data class EmojiUsageEntity(
    @PrimaryKey val baseUnicode: String,
    val lastRenderedUnicode: String,
    val usageCount: Int,
    val lastUsedAt: Long,
    val isFavorite: Boolean,
) {
    fun toDomain(): EmojiUsageRecord = EmojiUsageRecord(
        baseUnicode = baseUnicode,
        lastRenderedUnicode = lastRenderedUnicode,
        usageCount = usageCount,
        lastUsedAt = lastUsedAt,
        isFavorite = isFavorite,
    )
}

@Entity(
    tableName = "media_gif_items",
    indices = [
        Index(value = ["lastUsedAt"]),
        Index(value = ["isFavorite"]),
    ],
)
data class GifItemEntity(
    @PrimaryKey val id: String,
    val providerId: String,
    val title: String,
    val contentDescription: String,
    val previewUrl: String,
    val mediaUrl: String,
    val linkUrl: String,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val attributionText: String,
    val isFavorite: Boolean,
    val usageCount: Int,
    val lastUsedAt: Long,
) {
    fun toDomain(): GifItem = GifItem(
        id = id,
        providerId = providerId,
        title = title,
        contentDescription = contentDescription,
        previewUrl = previewUrl,
        mediaUrl = mediaUrl,
        linkUrl = linkUrl,
        width = width,
        height = height,
        mimeType = mimeType,
        attributionText = attributionText,
        isFavorite = isFavorite,
        usageCount = usageCount,
        lastUsedAt = lastUsedAt,
    )

    companion object {
        fun fromDomain(item: GifItem): GifItemEntity = GifItemEntity(
            id = item.id,
            providerId = item.providerId,
            title = item.title,
            contentDescription = item.contentDescription,
            previewUrl = item.previewUrl,
            mediaUrl = item.mediaUrl,
            linkUrl = item.linkUrl,
            width = item.width,
            height = item.height,
            mimeType = item.mimeType,
            attributionText = item.attributionText,
            isFavorite = item.isFavorite,
            usageCount = item.usageCount,
            lastUsedAt = item.lastUsedAt,
        )
    }
}

@Entity(
    tableName = "media_sticker_usage",
    indices = [
        Index(value = ["lastUsedAt"]),
        Index(value = ["isFavorite"]),
    ],
)
data class StickerUsageEntity(
    @PrimaryKey val stickerId: String,
    val usageCount: Int,
    val lastUsedAt: Long,
    val isFavorite: Boolean,
)

@Entity(
    tableName = "media_imported_stickers",
    indices = [
        Index(value = ["createdAt"]),
    ],
)
data class ImportedStickerEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val localFilePath: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val createdAt: Long,
) {
    fun toDomain(
        usageCount: Int = 0,
        lastUsedAt: Long = 0L,
        isFavorite: Boolean = false,
    ): Sticker = Sticker(
        id = id,
        packId = BuiltInStickerCatalog.CUSTOM_PACK_ID,
        displayName = displayName,
        subtitle = "Custom sticker",
        accentHex = 0xFF4C8DFFL,
        badgeEmoji = "🖼️",
        mimeType = mimeType,
        localFilePath = localFilePath,
        thumbnailPath = localFilePath,
        fileSizeBytes = fileSizeBytes,
        isFavorite = isFavorite,
        usageCount = usageCount,
        lastUsedAt = lastUsedAt,
    )
}

@Dao
interface EmojiUsageDao {
    @Query("SELECT * FROM media_emoji_usage")
    fun observeAll(): Flow<List<EmojiUsageEntity>>

    @Query("SELECT * FROM media_emoji_usage WHERE baseUnicode = :baseUnicode LIMIT 1")
    suspend fun getByUnicode(baseUnicode: String): EmojiUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmojiUsageEntity)

    @Query("DELETE FROM media_emoji_usage WHERE baseUnicode = :baseUnicode")
    suspend fun delete(baseUnicode: String)

    @Query("UPDATE media_emoji_usage SET usageCount = 0, lastUsedAt = 0 WHERE isFavorite = 1")
    suspend fun resetRecentForFavorites()

    @Query("DELETE FROM media_emoji_usage WHERE isFavorite = 0")
    suspend fun deleteNonFavorites()
}

@Dao
interface GifItemDao {
    @Query("SELECT * FROM media_gif_items WHERE usageCount > 0 ORDER BY lastUsedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<GifItemEntity>>

    @Query("SELECT * FROM media_gif_items WHERE isFavorite = 1 ORDER BY lastUsedAt DESC")
    fun observeFavorites(): Flow<List<GifItemEntity>>

    @Query("SELECT * FROM media_gif_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GifItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GifItemEntity)

    @Query("UPDATE media_gif_items SET usageCount = 0 WHERE isFavorite = 1")
    suspend fun resetRecentForFavorites()

    @Query("DELETE FROM media_gif_items WHERE isFavorite = 0")
    suspend fun deleteNonFavorites()
}

@Dao
interface StickerUsageDao {
    @Query("SELECT * FROM media_sticker_usage")
    fun observeAll(): Flow<List<StickerUsageEntity>>

    @Query("SELECT * FROM media_sticker_usage WHERE stickerId = :stickerId LIMIT 1")
    suspend fun getById(stickerId: String): StickerUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StickerUsageEntity)

    @Query("UPDATE media_sticker_usage SET usageCount = 0, lastUsedAt = 0 WHERE isFavorite = 1")
    suspend fun resetRecentForFavorites()

    @Query("DELETE FROM media_sticker_usage WHERE isFavorite = 0")
    suspend fun deleteNonFavorites()
}

@Dao
interface ImportedStickerDao {
    @Query("SELECT * FROM media_imported_stickers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ImportedStickerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ImportedStickerEntity)

    @Query("DELETE FROM media_imported_stickers WHERE id = :id")
    suspend fun deleteById(id: String)
}
