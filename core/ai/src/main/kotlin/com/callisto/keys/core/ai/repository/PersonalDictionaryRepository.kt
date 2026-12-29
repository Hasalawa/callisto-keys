package com.callisto.keys.core.ai.repository

import com.callisto.keys.core.ai.model.PersonalDictionaryEntry
import com.callisto.keys.core.common.AppResult
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local-only personal vocabulary repository protecting user names and custom terms
 * from unwanted autocorrection and boosting matching completions.
 */
interface PersonalDictionaryRepository {
    suspend fun warmSnapshot() = Unit
    fun observeEntries(): Flow<List<PersonalDictionaryEntry>>
    fun getSnapshot(): List<PersonalDictionaryEntry>
    fun containsWord(word: String, language: String? = null): Boolean
    fun searchPrefix(prefix: String, language: String? = null, limit: Int = 5): List<PersonalDictionaryEntry>
    suspend fun addWord(word: String, language: String = "en"): AppResult<PersonalDictionaryEntry>
    suspend fun updateWord(id: Long, newWord: String, language: String): AppResult<PersonalDictionaryEntry>
    suspend fun removeWord(id: Long): AppResult<Unit>
    suspend fun clearAll(): AppResult<Unit>
    suspend fun recordUsage(normalizedWord: String, language: String)
}

/**
 * Pure-Kotlin in-memory [PersonalDictionaryRepository] suitable for JVM tests and isolated engine testing.
 */
@Singleton
class InMemoryPersonalDictionaryRepository @Inject constructor(
    initialEntries: List<PersonalDictionaryEntry> = emptyList(),
) : PersonalDictionaryRepository {

    private val idCounter = AtomicLong(1L)
    private val entriesFlow = MutableStateFlow(initialEntries)

    override fun observeEntries(): Flow<List<PersonalDictionaryEntry>> = entriesFlow.asStateFlow()

    override fun getSnapshot(): List<PersonalDictionaryEntry> = entriesFlow.value

    override fun containsWord(word: String, language: String?): Boolean {
        val normalized = word.trim().lowercase()
        if (normalized.isEmpty()) return false
        return entriesFlow.value.any { entry ->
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
        return entriesFlow.value
            .asSequence()
            .filter { language == null || it.language == language }
            .filter { it.normalizedWord.startsWith(clean) }
            .sortedWith(compareByDescending<PersonalDictionaryEntry> { it.usageCount }.thenBy { it.word.length })
            .take(limit)
            .toList()
    }

    override suspend fun addWord(word: String, language: String): AppResult<PersonalDictionaryEntry> {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Failure("Word cannot be blank")
        }
        val normalized = trimmed.lowercase()
        val lang = language.trim().lowercase().ifEmpty { "en" }
        var saved: PersonalDictionaryEntry? = null
        entriesFlow.update { current ->
            val existing = current.firstOrNull { it.normalizedWord == normalized && it.language == lang }
            if (existing != null) {
                val updated = existing.copy(
                    usageCount = existing.usageCount + 1,
                )
                saved = updated
                current.map { if (it.id == existing.id) updated else it }
            } else {
                val created = PersonalDictionaryEntry(
                    id = idCounter.getAndIncrement(),
                    word = trimmed,
                    language = lang,
                    normalizedWord = normalized,
                    createdAt = System.currentTimeMillis(),
                )
                saved = created
                listOf(created) + current
            }
        }
        return AppResult.Success(requireNotNull(saved))
    }

    override suspend fun updateWord(id: Long, newWord: String, language: String): AppResult<PersonalDictionaryEntry> {
        val trimmed = newWord.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Failure("Word cannot be blank")
        }
        val normalized = trimmed.lowercase()
        val lang = language.trim().lowercase().ifEmpty { "en" }
        val existing = entriesFlow.value.firstOrNull { it.id == id }
            ?: return AppResult.Failure("Entry not found")
        val duplicate = entriesFlow.value.firstOrNull {
            it.id != id && it.normalizedWord == normalized && it.language == lang
        }
        if (duplicate != null) {
            return AppResult.Failure("\"$trimmed\" already exists for ${if (lang == "si") "Sinhala" else "English"}")
        }
        val updated = existing.copy(word = trimmed, language = lang, normalizedWord = normalized)
        entriesFlow.update { current -> current.map { if (it.id == id) updated else it } }
        return AppResult.Success(updated)
    }

    override suspend fun removeWord(id: Long): AppResult<Unit> {
        entriesFlow.update { current -> current.filterNot { it.id == id } }
        return AppResult.Success(Unit)
    }

    override suspend fun clearAll(): AppResult<Unit> {
        entriesFlow.value = emptyList()
        return AppResult.Success(Unit)
    }

    override suspend fun recordUsage(normalizedWord: String, language: String) {
        val normalized = normalizedWord.trim().lowercase()
        entriesFlow.update { current ->
            current.map { entry ->
                if (entry.normalizedWord == normalized && entry.language == language) {
                    entry.copy(usageCount = entry.usageCount + 1)
                } else {
                    entry
                }
            }
        }
    }
}
