package com.callisto.keys.core.clipboard.repository

import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Local persistence contract for clipboard history entries.
 */
interface ClipboardHistoryRepository {
    fun observeRecent(limit: Int, showPinnedFirst: Boolean): Flow<List<ClipboardItem>>
    fun observePinned(): Flow<List<ClipboardItem>>
    fun observeFavorites(): Flow<List<ClipboardItem>>
    fun search(query: String, limit: Int): Flow<List<ClipboardItem>>
    suspend fun findByHash(contentHash: String): ClipboardItem?
    suspend fun insert(item: ClipboardItem): Long
    suspend fun update(item: ClipboardItem)
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)
    suspend fun deleteById(id: Long)
    suspend fun clearUnpinned()
    suspend fun clearAll()
    suspend fun pruneExpired(cutoffTimestamp: Long)
    suspend fun trimExcessUnpinned(maxUnpinnedItems: Int)
    suspend fun countPinned(): Int
}

/**
 * Local persistence contract for custom reusable text snippets.
 */
interface TextSnippetRepository {
    fun observeAll(category: SnippetCategory? = null): Flow<List<TextSnippet>>
    fun search(query: String, category: SnippetCategory? = null): Flow<List<TextSnippet>>
    suspend fun upsert(snippet: TextSnippet): Long
    suspend fun deleteById(id: Long)
    suspend fun incrementUsage(id: Long, updatedAt: Long)
}

/**
 * Deterministic in-memory repository for JVM unit tests and previews without Android/Room.
 */
class InMemoryClipboardHistoryRepository : ClipboardHistoryRepository {
    private val nextId = AtomicLong(1L)
    private val items = MutableStateFlow<List<ClipboardItem>>(emptyList())

    override fun observeRecent(limit: Int, showPinnedFirst: Boolean): Flow<List<ClipboardItem>> =
        items.map { list ->
            val sorted = if (showPinnedFirst) {
                list.sortedWith(
                    compareByDescending<ClipboardItem> { it.isPinned }
                        .thenByDescending { it.updatedAt },
                )
            } else {
                list.sortedByDescending { it.updatedAt }
            }
            sorted.take(limit)
        }

    override fun observePinned(): Flow<List<ClipboardItem>> =
        items.map { list -> list.filter { it.isPinned }.sortedByDescending { it.updatedAt } }

    override fun observeFavorites(): Flow<List<ClipboardItem>> =
        items.map { list -> list.filter { it.isFavorite }.sortedByDescending { it.updatedAt } }

    override fun search(query: String, limit: Int): Flow<List<ClipboardItem>> =
        items.map { list ->
            val trimmed = query.trim()
            val filtered = if (trimmed.isEmpty()) {
                list
            } else {
                list.filter {
                    it.content.contains(trimmed, ignoreCase = true) ||
                        it.previewText.contains(trimmed, ignoreCase = true)
                }
            }
            filtered.sortedWith(
                compareByDescending<ClipboardItem> { it.isPinned }
                    .thenByDescending { it.updatedAt },
            ).take(limit)
        }

    override suspend fun findByHash(contentHash: String): ClipboardItem? =
        items.value.firstOrNull { it.contentHash == contentHash }

    override suspend fun insert(item: ClipboardItem): Long {
        val assigned = if (item.id > 0L) item.id else nextId.getAndIncrement()
        val stored = item.copy(id = assigned)
        items.value = items.value.filterNot { it.contentHash == item.contentHash } + stored
        return assigned
    }

    override suspend fun update(item: ClipboardItem) {
        items.value = items.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long) {
        items.value = items.value.map {
            if (it.id == id) it.copy(isPinned = pinned, updatedAt = updatedAt) else it
        }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long) {
        items.value = items.value.map {
            if (it.id == id) it.copy(isFavorite = favorite, updatedAt = updatedAt) else it
        }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clearUnpinned() {
        items.value = items.value.filter { it.isPinned }
    }

    override suspend fun clearAll() {
        items.value = emptyList()
    }

    override suspend fun pruneExpired(cutoffTimestamp: Long) {
        items.value = items.value.filter { it.isPinned || it.updatedAt >= cutoffTimestamp }
    }

    override suspend fun trimExcessUnpinned(maxUnpinnedItems: Int) {
        val pinned = items.value.filter { it.isPinned }
        val keptUnpinned = items.value
            .filterNot { it.isPinned }
            .sortedByDescending { it.updatedAt }
            .take(maxUnpinnedItems.coerceAtLeast(0))
        items.value = pinned + keptUnpinned
    }

    override suspend fun countPinned(): Int = items.value.count { it.isPinned }
}

/**
 * Deterministic in-memory snippet repository for JVM unit tests and previews.
 */
class InMemoryTextSnippetRepository : TextSnippetRepository {
    private val nextId = AtomicLong(1L)
    private val snippets = MutableStateFlow<List<TextSnippet>>(emptyList())

    override fun observeAll(category: SnippetCategory?): Flow<List<TextSnippet>> =
        snippets.map { list ->
            list.filter { category == null || it.category == category }
                .sortedWith(
                    compareByDescending<TextSnippet> { it.isFavorite }
                        .thenByDescending { it.usageCount }
                        .thenByDescending { it.updatedAt },
                )
        }

    override fun search(query: String, category: SnippetCategory?): Flow<List<TextSnippet>> =
        snippets.map { list ->
            val trimmed = query.trim()
            list.filter { snippet ->
                (category == null || snippet.category == category) && (
                    trimmed.isEmpty() ||
                        snippet.title.contains(trimmed, ignoreCase = true) ||
                        snippet.content.contains(trimmed, ignoreCase = true)
                    )
            }.sortedWith(
                compareByDescending<TextSnippet> { it.isFavorite }
                    .thenByDescending { it.usageCount }
                    .thenByDescending { it.updatedAt },
            )
        }

    override suspend fun upsert(snippet: TextSnippet): Long {
        val id = if (snippet.id > 0L) snippet.id else nextId.getAndIncrement()
        val stored = snippet.copy(id = id)
        snippets.value = snippets.value.filterNot { it.id == id } + stored
        return id
    }

    override suspend fun deleteById(id: Long) {
        snippets.value = snippets.value.filterNot { it.id == id }
    }

    override suspend fun incrementUsage(id: Long, updatedAt: Long) {
        snippets.value = snippets.value.map {
            if (it.id == id) it.copy(usageCount = it.usageCount + 1, updatedAt = updatedAt) else it
        }
    }
}
