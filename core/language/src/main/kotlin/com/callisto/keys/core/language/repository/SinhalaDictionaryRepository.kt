package com.callisto.keys.core.language.repository

import com.callisto.keys.core.language.dictionary.PrefixTrieDictionary
import com.callisto.keys.core.language.dictionary.SinhalaSeedDictionary
import com.callisto.keys.core.language.model.SinhalaDictionaryEntry
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline dictionary lookup and persistence abstraction for Sinhala phonetic and direct input.
 */
interface SinhalaDictionaryRepository {
    suspend fun ensureSeeded()
    fun lookupExactPhonetic(latinInput: String): List<SinhalaDictionaryEntry>
    fun lookupPhoneticPrefix(prefix: String, limit: Int = 5): List<SinhalaDictionaryEntry>
    fun lookupSinhalaPrefix(prefix: String, limit: Int = 5): List<SinhalaDictionaryEntry>
    suspend fun insertOrUpdateEntries(entries: List<SinhalaDictionaryEntry>)
    suspend fun dictionaryVersion(): Int
}

/**
 * Lightweight pure-Kotlin in-memory implementation backed by [PrefixTrieDictionary],
 * usable in pure JVM unit tests or prior to Room database initialization.
 */
@Singleton
class InMemorySinhalaDictionaryRepository @Inject constructor() : SinhalaDictionaryRepository {

    @Volatile
    private var entries: List<SinhalaDictionaryEntry> = SinhalaSeedDictionary.entries

    @Volatile
    private var trie: PrefixTrieDictionary = PrefixTrieDictionary(entries)

    override suspend fun ensureSeeded() = Unit

    override fun lookupExactPhonetic(latinInput: String): List<SinhalaDictionaryEntry> =
        trie.lookupExactLatin(latinInput)

    override fun lookupPhoneticPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> =
        trie.searchLatinPrefix(prefix, limit)

    override fun lookupSinhalaPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> =
        trie.searchSinhalaPrefix(prefix, limit)

    override suspend fun insertOrUpdateEntries(entries: List<SinhalaDictionaryEntry>) {
        if (entries.isEmpty()) return
        val merged = (this.entries + entries)
            .associateBy { "${it.latinInput.lowercase()}::${it.sinhalaWord}" }
            .values
            .toList()
        this.entries = merged
        this.trie = PrefixTrieDictionary(merged)
    }

    override suspend fun dictionaryVersion(): Int = SinhalaSeedDictionary.DICTIONARY_VERSION
}
