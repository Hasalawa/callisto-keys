package com.callisto.keys.data.repository

import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.language.dictionary.PrefixTrieDictionary
import com.callisto.keys.core.language.dictionary.SinhalaSeedDictionary
import com.callisto.keys.core.language.model.SinhalaDictionaryEntry
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.data.local.DictionaryMetadataEntity
import com.callisto.keys.data.local.SinhalaDictionaryDao
import com.callisto.keys.data.local.SinhalaDictionaryEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "SinhalaDictionaryRepo"

/**
 * Offline Room-backed Sinhala dictionary repository with an atomic in-memory [PrefixTrieDictionary]
 * cache so keystroke lookups never perform blocking SQLite I/O on the main thread.
 */
@Singleton
class RoomSinhalaDictionaryRepository @Inject constructor(
    private val dao: SinhalaDictionaryDao,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : SinhalaDictionaryRepository {

    private val writeMutex = Mutex()

    @Volatile
    private var trieSnapshot: PrefixTrieDictionary = PrefixTrieDictionary(SinhalaSeedDictionary.entries)

    override suspend fun ensureSeeded() {
        withContext(dispatchers.io) {
            writeMutex.withLock {
                try {
                    val currentVersion = dao.getDictionaryVersion() ?: 0
                    val count = dao.count()
                    if (count == 0 || currentVersion < SinhalaSeedDictionary.DICTIONARY_VERSION) {
                        dao.upsertAll(
                            SinhalaSeedDictionary.entries.map(SinhalaDictionaryEntity::fromDomainModel),
                        )
                        dao.setMetadata(
                            DictionaryMetadataEntity(version = SinhalaSeedDictionary.DICTIONARY_VERSION),
                        )
                    }
                    val allEntries = dao.getAll().map { it.toDomainModel() }
                    if (allEntries.isNotEmpty()) {
                        trieSnapshot = PrefixTrieDictionary(allEntries)
                    }
                } catch (t: Throwable) {
                    logger.error(TAG, "Failed seeding Room Sinhala dictionary; using seed trie fallback", t)
                }
            }
        }
    }

    override fun lookupExactPhonetic(latinInput: String): List<SinhalaDictionaryEntry> =
        trieSnapshot.lookupExactLatin(latinInput)

    override fun lookupPhoneticPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> =
        trieSnapshot.searchLatinPrefix(prefix, limit)

    override fun lookupSinhalaPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> =
        trieSnapshot.searchSinhalaPrefix(prefix, limit)

    override suspend fun insertOrUpdateEntries(entries: List<SinhalaDictionaryEntry>) {
        if (entries.isEmpty()) return
        withContext(dispatchers.io) {
            writeMutex.withLock {
                dao.upsertAll(entries.map(SinhalaDictionaryEntity::fromDomainModel))
                val allEntries = dao.getAll().map { it.toDomainModel() }
                if (allEntries.isNotEmpty()) {
                    trieSnapshot = PrefixTrieDictionary(allEntries)
                }
            }
        }
    }

    override suspend fun dictionaryVersion(): Int = withContext(dispatchers.io) {
        dao.getDictionaryVersion() ?: SinhalaSeedDictionary.DICTIONARY_VERSION
    }
}
