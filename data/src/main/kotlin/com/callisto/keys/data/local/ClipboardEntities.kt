package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "clipboard_history",
    indices = [
        Index(value = ["contentHash"], unique = true),
        Index(value = ["isPinned", "updatedAt"]),
        Index(value = ["createdAt"]),
    ],
)
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val content: String,
    val contentType: String,
    val category: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean,
    val isFavorite: Boolean,
    val contentHash: String,
    val source: String?,
    val previewText: String,
    val isSensitive: Boolean,
    val characterCount: Int,
) {
    fun toDomain(): ClipboardItem = ClipboardItem(
        id = id,
        content = content,
        contentType = ClipboardItemType.fromName(contentType),
        category = ClipboardCategory.fromName(category),
        createdAt = createdAt,
        updatedAt = updatedAt,
        isPinned = isPinned,
        isFavorite = isFavorite,
        contentHash = contentHash,
        source = source,
        previewText = previewText,
        isSensitive = isSensitive,
        characterCount = characterCount,
    )

    companion object {
        fun fromDomain(item: ClipboardItem): ClipboardItemEntity = ClipboardItemEntity(
            id = item.id,
            content = item.content,
            contentType = item.contentType.name,
            category = item.category.name,
            createdAt = item.createdAt,
            updatedAt = item.updatedAt,
            isPinned = item.isPinned,
            isFavorite = item.isFavorite,
            contentHash = item.contentHash,
            source = item.source,
            previewText = item.previewText,
            isSensitive = item.isSensitive,
            characterCount = item.characterCount,
        )
    }
}

@Entity(
    tableName = "text_snippets",
    indices = [
        Index(value = ["category", "updatedAt"]),
        Index(value = ["title"]),
    ],
)
data class TextSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val category: String,
    val createdAt: Long,
    val updatedAt: Long,
    val usageCount: Int,
    val isFavorite: Boolean,
) {
    fun toDomain(): TextSnippet = TextSnippet(
        id = id,
        title = title,
        content = content,
        category = SnippetCategory.fromName(category),
        createdAt = createdAt,
        updatedAt = updatedAt,
        usageCount = usageCount,
        isFavorite = isFavorite,
    )

    companion object {
        fun fromDomain(snippet: TextSnippet): TextSnippetEntity = TextSnippetEntity(
            id = snippet.id,
            title = snippet.title,
            content = snippet.content,
            category = snippet.category.name,
            createdAt = snippet.createdAt,
            updatedAt = snippet.updatedAt,
            usageCount = snippet.usageCount,
            isFavorite = snippet.isFavorite,
        )
    }
}

@Dao
interface ClipboardHistoryDao {

    @Query(
        """
        SELECT * FROM clipboard_history
        ORDER BY isPinned DESC, updatedAt DESC
        LIMIT :limit
        """,
    )
    fun observeRecentPinnedFirst(limit: Int): Flow<List<ClipboardItemEntity>>

    @Query(
        """
        SELECT * FROM clipboard_history
        ORDER BY updatedAt DESC
        LIMIT :limit
        """,
    )
    fun observeRecentChronological(limit: Int): Flow<List<ClipboardItemEntity>>

    @Query(
        """
        SELECT * FROM clipboard_history
        WHERE isPinned = 1
        ORDER BY updatedAt DESC
        """,
    )
    fun observePinned(): Flow<List<ClipboardItemEntity>>

    @Query(
        """
        SELECT * FROM clipboard_history
        WHERE isFavorite = 1
        ORDER BY updatedAt DESC
        """,
    )
    fun observeFavorites(): Flow<List<ClipboardItemEntity>>

    @Query(
        """
        SELECT * FROM clipboard_history
        WHERE content LIKE '%' || :query || '%' ESCAPE '\'
           OR previewText LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY isPinned DESC, updatedAt DESC
        LIMIT :limit
        """,
    )
    fun search(query: String, limit: Int): Flow<List<ClipboardItemEntity>>

    @Query("SELECT * FROM clipboard_history WHERE contentHash = :contentHash LIMIT 1")
    suspend fun findByHash(contentHash: String): ClipboardItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ClipboardItemEntity): Long

    @Update
    suspend fun update(entity: ClipboardItemEntity)

    @Query("UPDATE clipboard_history SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE clipboard_history SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM clipboard_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_history WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query("DELETE FROM clipboard_history")
    suspend fun clearAll()

    @Query("DELETE FROM clipboard_history WHERE isPinned = 0 AND updatedAt < :cutoffTimestamp")
    suspend fun pruneExpired(cutoffTimestamp: Long)

    @Query(
        """
        DELETE FROM clipboard_history
        WHERE isPinned = 0
          AND id NOT IN (
              SELECT id FROM clipboard_history
              WHERE isPinned = 0
              ORDER BY updatedAt DESC
              LIMIT :maxUnpinnedItems
          )
        """,
    )
    suspend fun trimExcessUnpinned(maxUnpinnedItems: Int)

    @Query("SELECT COUNT(*) FROM clipboard_history WHERE isPinned = 1")
    suspend fun countPinned(): Int
}

@Dao
interface TextSnippetDao {

    @Query(
        """
        SELECT * FROM text_snippets
        ORDER BY isFavorite DESC, usageCount DESC, updatedAt DESC
        """,
    )
    fun observeAll(): Flow<List<TextSnippetEntity>>

    @Query(
        """
        SELECT * FROM text_snippets
        WHERE category = :category
        ORDER BY isFavorite DESC, usageCount DESC, updatedAt DESC
        """,
    )
    fun observeByCategory(category: String): Flow<List<TextSnippetEntity>>

    @Query(
        """
        SELECT * FROM text_snippets
        WHERE title LIKE '%' || :query || '%' ESCAPE '\'
           OR content LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY isFavorite DESC, usageCount DESC, updatedAt DESC
        """,
    )
    fun searchAll(query: String): Flow<List<TextSnippetEntity>>

    @Query(
        """
        SELECT * FROM text_snippets
        WHERE category = :category
          AND (title LIKE '%' || :query || '%' ESCAPE '\' OR content LIKE '%' || :query || '%' ESCAPE '\')
        ORDER BY isFavorite DESC, usageCount DESC, updatedAt DESC
        """,
    )
    fun searchByCategory(query: String, category: String): Flow<List<TextSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TextSnippetEntity): Long

    @Query("DELETE FROM text_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE text_snippets SET usageCount = usageCount + 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun incrementUsage(id: Long, updatedAt: Long)
}
