package com.callisto.keys.data.repository

import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.clipboard.repository.ClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.TextSnippetRepository
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.data.local.ClipboardHistoryDao
import com.callisto.keys.data.local.ClipboardItemEntity
import com.callisto.keys.data.local.TextSnippetDao
import com.callisto.keys.data.local.TextSnippetEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class RoomClipboardHistoryRepository @Inject constructor(
    private val dao: ClipboardHistoryDao,
    private val dispatchers: DispatcherProvider,
) : ClipboardHistoryRepository {

    override fun observeRecent(limit: Int, showPinnedFirst: Boolean): Flow<List<ClipboardItem>> {
        val source = if (showPinnedFirst) {
            dao.observeRecentPinnedFirst(limit)
        } else {
            dao.observeRecentChronological(limit)
        }
        return source.map { rows -> rows.map { it.toDomain() } }
    }

    override fun observePinned(): Flow<List<ClipboardItem>> =
        dao.observePinned().map { rows -> rows.map { it.toDomain() } }

    override fun observeFavorites(): Flow<List<ClipboardItem>> =
        dao.observeFavorites().map { rows -> rows.map { it.toDomain() } }

    override fun search(query: String, limit: Int): Flow<List<ClipboardItem>> =
        dao.search(escapeLike(query.trim()), limit).map { rows -> rows.map { it.toDomain() } }

    override suspend fun findByHash(contentHash: String): ClipboardItem? =
        withContext(dispatchers.io) {
            dao.findByHash(contentHash)?.toDomain()
        }

    override suspend fun insert(item: ClipboardItem): Long = withContext(dispatchers.io) {
        dao.insert(ClipboardItemEntity.fromDomain(item))
    }

    override suspend fun update(item: ClipboardItem) = withContext(dispatchers.io) {
        dao.update(ClipboardItemEntity.fromDomain(item))
    }

    override suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long) =
        withContext(dispatchers.io) {
            dao.setPinned(id = id, pinned = pinned, updatedAt = updatedAt)
        }

    override suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long) =
        withContext(dispatchers.io) {
            dao.setFavorite(id = id, favorite = favorite, updatedAt = updatedAt)
        }

    override suspend fun deleteById(id: Long) = withContext(dispatchers.io) {
        dao.deleteById(id)
    }

    override suspend fun clearUnpinned() = withContext(dispatchers.io) {
        dao.clearUnpinned()
    }

    override suspend fun clearAll() = withContext(dispatchers.io) {
        dao.clearAll()
    }

    override suspend fun pruneExpired(cutoffTimestamp: Long) = withContext(dispatchers.io) {
        dao.pruneExpired(cutoffTimestamp)
    }

    override suspend fun trimExcessUnpinned(maxUnpinnedItems: Int) = withContext(dispatchers.io) {
        dao.trimExcessUnpinned(maxUnpinnedItems.coerceAtLeast(0))
    }

    override suspend fun countPinned(): Int = withContext(dispatchers.io) {
        dao.countPinned()
    }
}

@Singleton
class RoomTextSnippetRepository @Inject constructor(
    private val dao: TextSnippetDao,
    private val dispatchers: DispatcherProvider,
) : TextSnippetRepository {

    override fun observeAll(category: SnippetCategory?): Flow<List<TextSnippet>> {
        val source = if (category == null) dao.observeAll() else dao.observeByCategory(category.name)
        return source.map { rows -> rows.map { it.toDomain() } }
    }

    override fun search(query: String, category: SnippetCategory?): Flow<List<TextSnippet>> {
        val escaped = escapeLike(query.trim())
        val source = if (category == null) {
            dao.searchAll(escaped)
        } else {
            dao.searchByCategory(escaped, category.name)
        }
        return source.map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun upsert(snippet: TextSnippet): Long = withContext(dispatchers.io) {
        dao.upsert(TextSnippetEntity.fromDomain(snippet))
    }

    override suspend fun deleteById(id: Long) = withContext(dispatchers.io) {
        dao.deleteById(id)
    }

    override suspend fun incrementUsage(id: Long, updatedAt: Long) = withContext(dispatchers.io) {
        dao.incrementUsage(id = id, updatedAt = updatedAt)
    }
}

private fun escapeLike(raw: String): String =
    raw.replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
