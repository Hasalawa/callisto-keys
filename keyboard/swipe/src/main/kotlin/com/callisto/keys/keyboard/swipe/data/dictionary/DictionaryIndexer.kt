package com.callisto.keys.keyboard.swipe.data.dictionary

import javax.inject.Inject
import javax.inject.Singleton

data class EnglishSwipeEntry(
    val word: String,
    val keySequence: String,
    val dedupedKeySequence: String,
    val frequency: Int,
    val normalizedFreq: Float,
    val isPersonal: Boolean = false,
)

data class SinhalaPhoneticSwipeEntry(
    val latinInput: String,
    val sinhalaWord: String,
    val keySequence: String,
    val dedupedKeySequence: String,
    val frequency: Int,
    val normalizedFreq: Float,
)

data class SinhalaDirectSwipeEntry(
    val sinhalaWord: String,
    val keyTokenSequence: List<String>,
    val dedupedKeyTokenSequence: List<String>,
    val frequency: Int,
    val normalizedFreq: Float,
)

/**
 * Inverted `(startKey, endKey)` index over English, Sinhala Phonetic, and Sinhala Direct
 * swipe vocabularies for sub-millisecond candidate lookup off the main thread.
 */
@Singleton
class DictionaryIndexer @Inject constructor() {

    class IndexSnapshot(
        val englishBuckets: Map<String, List<EnglishSwipeEntry>>,
        val englishCount: Int,
        val phoneticBuckets: Map<String, List<SinhalaPhoneticSwipeEntry>>,
        val phoneticCount: Int,
        val directBuckets: Map<String, List<SinhalaDirectSwipeEntry>>,
        val directCount: Int,
    )

    fun buildEnglishKeySequence(word: String): String {
        val sb = StringBuilder(word.length)
        for (ch in word.lowercase()) {
            if (ch in 'a'..'z') sb.append(ch)
        }
        return sb.toString()
    }

    fun collapseConsecutive(sequence: String): String {
        if (sequence.length <= 1) return sequence
        val sb = StringBuilder(sequence.length)
        var prev = '\u0000'
        for (ch in sequence) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    fun collapseConsecutiveTokens(tokens: List<String>): List<String> {
        if (tokens.size <= 1) return tokens
        val result = ArrayList<String>(tokens.size)
        var prev: String? = null
        for (token in tokens) {
            if (token != prev) {
                result.add(token)
                prev = token
            }
        }
        return result
    }

    /**
     * Maps a Sinhala Unicode word onto the physical Page-1 host keys of `SinhalaDirectLayout`,
     * decomposing split vowel signs (`ො`, `ෝ`) and collapsing Page-2 / popup alternatives to
     * their corresponding Page-1 base keys.
     */
    fun toSinhalaDirectKeyTokens(sinhalaWord: String): List<String> {
        val tokens = ArrayList<String>(sinhalaWord.length)
        for (ch in sinhalaWord) {
            when (ch) {
                '\u200D', '\u200C' -> continue // ZWJ / ZWNJ do not have dedicated swipe path stops
                '\u0DDC' -> { // ො = ෙ + ා
                    tokens.add("\u0DD9")
                    tokens.add("\u0DCF")
                }
                '\u0DDD' -> { // ෝ = ෙ + ා + ්
                    tokens.add("\u0DD9")
                    tokens.add("\u0DCF")
                    tokens.add("\u0DCA")
                }
                '\u0DDE' -> { // ෞ = ෙ + ෟ
                    tokens.add("\u0DD9")
                    tokens.add("\u0DD4")
                }
                else -> {
                    val mapped = SINHALA_PAGE1_HOST_MAP[ch] ?: ch.toString()
                    tokens.add(mapped)
                }
            }
        }
        return tokens
    }

    fun buildSnapshot(
        englishEntries: List<EnglishSwipeEntry>,
        phoneticEntries: List<SinhalaPhoneticSwipeEntry>,
        directEntries: List<SinhalaDirectSwipeEntry>,
    ): IndexSnapshot {
        val englishMap = HashMap<String, MutableList<EnglishSwipeEntry>>(512)
        for (entry in englishEntries) {
            val seq = entry.keySequence
            if (seq.length < 2) continue
            val bucketKey = "${seq.first()}|${seq.last()}"
            englishMap.getOrPut(bucketKey) { ArrayList() }.add(entry)
        }
        englishMap.values.forEach { list -> list.sortByDescending { it.frequency } }

        val phoneticMap = HashMap<String, MutableList<SinhalaPhoneticSwipeEntry>>(128)
        for (entry in phoneticEntries) {
            val seq = entry.keySequence
            if (seq.length < 2) continue
            val bucketKey = "${seq.first()}|${seq.last()}"
            phoneticMap.getOrPut(bucketKey) { ArrayList() }.add(entry)
        }
        phoneticMap.values.forEach { list -> list.sortByDescending { it.frequency } }

        val directMap = HashMap<String, MutableList<SinhalaDirectSwipeEntry>>(128)
        for (entry in directEntries) {
            val seq = entry.keyTokenSequence
            if (seq.size < 2) continue
            val bucketKey = "${seq.first()}|${seq.last()}"
            directMap.getOrPut(bucketKey) { ArrayList() }.add(entry)
        }
        directMap.values.forEach { list -> list.sortByDescending { it.frequency } }

        return IndexSnapshot(
            englishBuckets = englishMap,
            englishCount = englishEntries.size,
            phoneticBuckets = phoneticMap,
            phoneticCount = phoneticEntries.size,
            directBuckets = directMap,
            directCount = directEntries.size,
        )
    }

    companion object {
        private val SINHALA_PAGE1_HOST_MAP: Map<Char, String> = mapOf(
            '\u0D82' to "\u0DCA", // ං -> ්
            '\u0D83' to "\u0DCA", // ඃ -> ්
            '\u0DD0' to "\u0DCF", // ැ -> ා
            '\u0DD1' to "\u0DCF", // ෑ -> ා
            '\u0DD3' to "\u0DD2", // ී -> ි
            '\u0DDB' to "\u0DD2", // ෛ -> ි
            '\u0DD6' to "\u0DD4", // ූ -> ු
            '\u0DD8' to "\u0DD4", // ෘ -> ු
            '\u0DDA' to "\u0DD9", // ේ -> ෙ
            '\u0D86' to "\u0D85", // ආ -> අ
            '\u0D87' to "\u0D85", // ඇ -> අ
            '\u0D88' to "\u0D85", // ඈ -> අ
            '\u0D8A' to "\u0D89", // ඊ -> ඉ
            '\u0D8B' to "\u0D89", // උ -> ඉ
            '\u0D8C' to "\u0D89", // ඌ -> ඉ
            '\u0D92' to "\u0D91", // ඒ -> එ
            '\u0D94' to "\u0D91", // ඔ -> එ
            '\u0D95' to "\u0D91", // ඕ -> එ
            '\u0D9B' to "\u0D9A", // ඛ -> ක
            '\u0D9F' to "\u0D9A", // ඟ -> ක
            '\u0D9D' to "\u0D9C", // ඝ -> ග
            '\u0D9E' to "\u0D9C", // ඞ -> ග
            '\u0DAE' to "\u0DAD", // ථ -> ත
            '\u0DB0' to "\u0DAF", // ධ -> ද
            '\u0DB3' to "\u0DAF", // ඳ -> ද
            '\u0DAB' to "\u0DB1", // ණ -> න
            '\u0DB5' to "\u0DB4", // ඵ -> ප
            '\u0DC6' to "\u0DB4", // ෆ -> ප
            '\u0DB7' to "\u0DB6", // භ -> බ
            '\u0DB9' to "\u0DB8", // ඹ -> ම
            '\u0DC5' to "\u0DBD", // ළ -> ල
            '\u0DC1' to "\u0DC3", // ශ -> ස
            '\u0DC2' to "\u0DC3", // ෂ -> ස
            '\u0DA8' to "\u0DA7", // ඨ -> ට
            '\u0DAA' to "\u0DA9", // ඪ -> ඩ
            '\u0DAC' to "\u0DA9", // ඬ -> ඩ
            '\u0DA1' to "\u0DA0", // ඡ -> ච
            '\u0DA3' to "\u0DA2", // ඣ -> ජ
        )
    }
}
