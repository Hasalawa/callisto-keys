package com.callisto.keys.keyboard.swipe.data.repository

import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.language.dictionary.SinhalaSeedDictionary
import com.callisto.keys.core.language.normalization.SinhalaNormalizationService
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.keyboard.swipe.data.dictionary.DictionaryIndexer
import com.callisto.keys.keyboard.swipe.data.dictionary.EnglishSwipeEntry
import com.callisto.keys.keyboard.swipe.data.dictionary.LocalDictionaryDataSource
import com.callisto.keys.keyboard.swipe.data.dictionary.SinhalaDirectSwipeEntry
import com.callisto.keys.keyboard.swipe.data.dictionary.SinhalaPhoneticSwipeEntry
import com.callisto.keys.keyboard.swipe.data.dictionary.WordFrequencyStore
import com.callisto.keys.keyboard.swipe.domain.repository.SwipeDictionaryRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline implementation combining the curated English swipe lexicon, user personal dictionary,
 * verified Sinhala seed/Room dictionary, and local acceptance boost store.
 */
@Singleton
class SwipeDictionaryRepositoryImpl @Inject constructor(
    private val localDictionaryDataSource: LocalDictionaryDataSource,
    private val personalDictionaryRepository: PersonalDictionaryRepository,
    private val sinhalaDictionaryRepository: SinhalaDictionaryRepository,
    private val normalizationService: SinhalaNormalizationService,
    private val indexer: DictionaryIndexer,
    private val frequencyStore: WordFrequencyStore,
) : SwipeDictionaryRepository {

    @Volatile
    private var snapshot: DictionaryIndexer.IndexSnapshot? = null

    override suspend fun ensureIndexed() {
        sinhalaDictionaryRepository.ensureSeeded()
        personalDictionaryRepository.warmSnapshot()
        buildOrRefreshSnapshot()
    }

    private fun getSnapshot(): DictionaryIndexer.IndexSnapshot {
        snapshot?.let { return it }
        return buildOrRefreshSnapshot()
    }

    private fun buildOrRefreshSnapshot(): DictionaryIndexer.IndexSnapshot {
        synchronized(this) {
            val englishMap = LinkedHashMap<String, EnglishSwipeEntry>(1600)
            for (raw in localDictionaryDataSource.loadEnglishLexicon()) {
                val keySeq = indexer.buildEnglishKeySequence(raw.word)
                if (keySeq.length < 2) continue
                val normFreq = (raw.frequency / 1000f).coerceIn(0.05f, 1.0f)
                englishMap[raw.word.lowercase()] = EnglishSwipeEntry(
                    word = raw.word,
                    keySequence = keySeq,
                    dedupedKeySequence = indexer.collapseConsecutive(keySeq),
                    frequency = raw.frequency,
                    normalizedFreq = normFreq,
                    isPersonal = false,
                )
            }

            // Include user-approved English personal dictionary words.
            val personalMatches = personalDictionaryRepository.searchPrefix("", language = "en", limit = 200)
            for (entry in personalMatches) {
                val keySeq = indexer.buildEnglishKeySequence(entry.word)
                if (keySeq.length < 2) continue
                englishMap[entry.word.lowercase()] = EnglishSwipeEntry(
                    word = entry.word,
                    keySequence = keySeq,
                    dedupedKeySequence = indexer.collapseConsecutive(keySeq),
                    frequency = (900 + entry.usageCount * 10).coerceAtMost(1000),
                    normalizedFreq = 0.96f,
                    isPersonal = true,
                )
            }

            // Sinhala Phonetic and Direct indices sourced from verified Sinhala dictionary entries.
            val seedEntries = SinhalaSeedDictionary.entries
            val phoneticList = ArrayList<SinhalaPhoneticSwipeEntry>(seedEntries.size)
            val directMap = LinkedHashMap<String, SinhalaDirectSwipeEntry>(seedEntries.size)

            for (entry in seedEntries) {
                val cleanLatin = entry.latinInput.trim().lowercase()
                val normalizedWord = normalizationService.normalize(entry.sinhalaWord)
                val latinSeq = indexer.buildEnglishKeySequence(cleanLatin)
                val normFreq = (entry.frequency / 1000f).coerceIn(0.1f, 1.0f)
                if (latinSeq.length >= 2) {
                    phoneticList.add(
                        SinhalaPhoneticSwipeEntry(
                            latinInput = cleanLatin,
                            sinhalaWord = normalizedWord,
                            keySequence = latinSeq,
                            dedupedKeySequence = indexer.collapseConsecutive(latinSeq),
                            frequency = entry.frequency,
                            normalizedFreq = normFreq,
                        ),
                    )
                }

                val existingDirect = directMap[normalizedWord]
                if (existingDirect == null || entry.frequency > existingDirect.frequency) {
                    val tokens = indexer.toSinhalaDirectKeyTokens(normalizedWord)
                    if (tokens.size >= 2) {
                        directMap[normalizedWord] = SinhalaDirectSwipeEntry(
                            sinhalaWord = normalizedWord,
                            keyTokenSequence = tokens,
                            dedupedKeyTokenSequence = indexer.collapseConsecutiveTokens(tokens),
                            frequency = entry.frequency,
                            normalizedFreq = normFreq,
                        )
                    }
                }
            }

            val built = indexer.buildSnapshot(
                englishEntries = englishMap.values.toList(),
                phoneticEntries = phoneticList,
                directEntries = directMap.values.toList(),
            )
            snapshot = built
            return built
        }
    }

    override fun queryEnglishCandidates(startChars: Set<Char>, endChars: Set<Char>): List<EnglishSwipeEntry> {
        val current = getSnapshot()
        val result = ArrayList<EnglishSwipeEntry>(64)
        val seen = HashSet<String>(64)
        for (s in startChars) {
            for (e in endChars) {
                val bucket = current.englishBuckets["$s|$e"] ?: continue
                for (entry in bucket) {
                    if (seen.add(entry.word)) {
                        result.add(entry)
                    }
                }
            }
        }
        return result
    }

    override fun querySinhalaPhoneticCandidates(
        startChars: Set<Char>,
        endChars: Set<Char>,
    ): List<SinhalaPhoneticSwipeEntry> {
        val current = getSnapshot()
        val result = ArrayList<SinhalaPhoneticSwipeEntry>(32)
        val seen = HashSet<String>(32)
        for (s in startChars) {
            for (e in endChars) {
                val bucket = current.phoneticBuckets["$s|$e"] ?: continue
                for (entry in bucket) {
                    if (seen.add("${entry.latinInput}|${entry.sinhalaWord}")) {
                        result.add(entry)
                    }
                }
            }
        }
        return result
    }

    override fun querySinhalaDirectCandidates(
        startTokens: Set<String>,
        endTokens: Set<String>,
    ): List<SinhalaDirectSwipeEntry> {
        val current = getSnapshot()
        val result = ArrayList<SinhalaDirectSwipeEntry>(32)
        val seen = HashSet<String>(32)
        for (s in startTokens) {
            for (e in endTokens) {
                val bucket = current.directBuckets["$s|$e"] ?: continue
                for (entry in bucket) {
                    if (seen.add(entry.sinhalaWord)) {
                        result.add(entry)
                    }
                }
            }
        }
        return result
    }

    override fun recordAcceptedWord(word: String, languageTag: String) {
        frequencyStore.recordAccepted(word, languageTag)
    }

    override fun getAcceptanceBoost(word: String, languageTag: String): Float =
        frequencyStore.getAcceptanceBoost(word, languageTag)

    override fun englishWordCount(): Int = getSnapshot().englishCount
    override fun sinhalaPhoneticWordCount(): Int = getSnapshot().phoneticCount
    override fun sinhalaDirectWordCount(): Int = getSnapshot().directCount
}
