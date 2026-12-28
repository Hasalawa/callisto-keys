package com.callisto.keys.keyboard.swipe.data.dictionary

import com.callisto.keys.core.ai.dictionary.EnglishSeedDictionary
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

data class SwipeLexiconEntry(
    val word: String,
    val frequency: Int,
)

/**
 * Offline English lexicon loader backing the swipe decoder.
 *
 * Loads the versioned Callisto Keys curated resource `dictionaries/en_swipe_v1.tsv`
 * and merges entries from [EnglishSeedDictionary] so tap suggestions and swipe
 * decoding always share consistent vocabulary.
 */
@Singleton
class LocalDictionaryDataSource @Inject constructor(
    private val englishSeedDictionary: EnglishSeedDictionary,
) {
    @Volatile
    private var cachedEntries: List<SwipeLexiconEntry>? = null

    fun loadEnglishLexicon(): List<SwipeLexiconEntry> {
        cachedEntries?.let { return it }
        synchronized(this) {
            cachedEntries?.let { return it }
            val merged = LinkedHashMap<String, SwipeLexiconEntry>(1600)

            // 1. Load versioned curated TSV resource if available on the classpath.
            val stream = LocalDictionaryDataSource::class.java.classLoader
                ?.getResourceAsStream(RESOURCE_PATH)
            if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    reader.forEachLine { rawLine ->
                        val line = rawLine.trim()
                        if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                        val tabIdx = line.indexOf('\t')
                        if (tabIdx <= 0) return@forEachLine
                        val word = line.substring(0, tabIdx).trim()
                        val freq = line.substring(tabIdx + 1).trim().toIntOrNull() ?: return@forEachLine
                        if (word.length in 1..28) {
                            val key = word.lowercase()
                            val prev = merged[key]
                            if (prev == null || freq > prev.frequency) {
                                merged[key] = SwipeLexiconEntry(word = word, frequency = freq.coerceIn(1, 1000))
                            }
                        }
                    }
                }
            }

            // 2. Merge EnglishSeedDictionary so every tap-suggestion word is also swipeable.
            for (len in 1..24) {
                val words = englishSeedDictionary.candidatesAroundLength(len, maxDelta = 0)
                for (entry in words) {
                    val key = entry.word.lowercase()
                    val prev = merged[key]
                    val scaledFreq = entry.frequency.coerceIn(1, 1000)
                    if (prev == null || scaledFreq > prev.frequency) {
                        merged[key] = SwipeLexiconEntry(word = entry.word, frequency = scaledFreq)
                    }
                }
            }

            val result = merged.values.toList()
            cachedEntries = result
            return result
        }
    }

    companion object {
        const val DICTIONARY_VERSION: Int = 1
        const val RESOURCE_PATH: String = "dictionaries/en_swipe_v1.tsv"
        const val LICENSE_ATTRIBUTION: String =
            "Callisto Keys original curated offline English swipe lexicon v1 (no external third-party dumps)."
    }
}
