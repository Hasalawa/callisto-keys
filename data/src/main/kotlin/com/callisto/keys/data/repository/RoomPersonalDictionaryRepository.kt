package com.callisto.keys.data.repository

import com.callisto.keys.core.ai.model.PersonalDictionaryEntry
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.data.local.PersonalDictionaryDao
import com.callisto.keys.data.local.PersonalDictionaryEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val TAG = "PersonalDictRepo"

/**
 * Room-backed local personal dictionary maintaining a volatile atomic snapshot so IME
 * keypress lookups never trigger blocking SQLite I/O on the main thread.
 */
@Singleton
class RoomPersonalDictionaryRepository @Inject constructor(
    private val dao: PersonalDictionaryDao,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : PersonalDictionaryRepository {

    @Volatile
    private var snapshot: List<PersonalDictionaryEntry> = emptyList()

    override suspend fun warmSnapshot() {
        withContext(dispatchers.io) {
            runCatching {
                snapshot = dao.getAll().map { it.toDomain() }
            }.onFailure { error ->
                logger.warn(TAG, "Failed warming personal dictionary snapshot", error)
            }
        }
    }

    override fun observeEntries(): Flow<List<PersonalDictionaryEntry>> =
        dao.observeAll()
            .map { entities ->
                val domain = entities.map { it.toDomain() }
                snapshot = domain
                domain
            }
            .catch { error ->
                logger.warn(TAG, "Failed observing personal dictionary", error)
                emit(emptyList())
            }

    override fun getSnapshot(): List<PersonalDictionaryEntry> = snapshot

    override fun containsWord(word: String, language: String?): Boolean {
        val normalized = word.trim().lowercase()
        if (normalized.isEmpty()) return false
        return snapshot.any { entry ->
            entry.normalizedWord == normalized &&
                (language == null || entry.language == language)
        }
    }

    override fun searchPrefix(
        prefix: String,
        language: String?,
        limit: Int,
    ): List<PersonalDictionaryEntry> {
        val clean = prefix.trim().lowercase()
        if (clean.isEmpty() || limit <= 0) return emptyList()
        return snapshot
            .asSequence()
            .filter { language == null || it.language == language }
            .filter { it.normalizedWord.startsWith(clean) }
            .sortedWith(compareByDescending<PersonalDictionaryEntry> { it.usageCount }.thenBy { it.word.length })
            .take(limit)
            .toList()
    }

    override suspend fun addWord(word: String, language: String): AppResult<PersonalDictionaryEntry> =
        withContext(dispatchers.io) {
            val trimmed = word.trim()
            if (trimmed.isEmpty()) {
                return@withContext AppResult.Failure("Word cannot be blank")
            }
            val normalized = trimmed.lowercase()
            val lang = language.trim().lowercase().ifEmpty { "en" }
            try {
                val existing = dao.findByNormalizedAndLanguage(normalized, lang)
                val target = if (existing != null) {
                    existing.copy(usageCount = existing.usageCount + 1)
                } else {
                    PersonalDictionaryEntity(
                        word = trimmed,
                        language = lang,
                        normalizedWord = normalized,
                        createdAt = System.currentTimeMillis(),
                        usageCount = 1,
                        isUserApproved = true,
                    )
                }
                val rowId = dao.upsert(target)
                val resolved = (if (existing != null) target else target.copy(id = rowId)).toDomain()
                refreshSnapshotLocked()
                AppResult.Success(resolved)
            } catch (t: Throwable) {
                logger.error(TAG, "Failed saving personal dictionary word", t)
                AppResult.Failure("Unable to save word locally", t)
            }
        }

    override suspend fun removeWord(id: Long): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                dao.deleteById(id)
                refreshSnapshotLocked()
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.error(TAG, "Failed removing personal dictionary word", t)
                AppResult.Failure("Unable to remove word", t)
            }
        }

    override suspend fun recordUsage(normalizedWord: String, language: String) {
        val normalized = normalizedWord.trim().lowercase()
        if (normalized.isEmpty()) return
        withContext(dispatchers.io) {
            runCatching {
                dao.incrementUsage(normalized, language)
                refreshSnapshotLocked()
            }.onFailure { error ->
                logger.warn(TAG, "Failed recording usage metric", error)
            }
        }
    }

    private suspend fun refreshSnapshotLocked() {
        snapshot = dao.getAll().map { it.toDomain() }
    }
}
