package com.callisto.keys.keyboard.swipe.data.dictionary

import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe bounded in-memory boost store for accepted swipe words.
 * Stores only word acceptance counters (never raw gesture paths or typed sentences).
 */
@Singleton
class WordFrequencyStore @Inject constructor() {

    private val counts = ConcurrentHashMap<String, Int>()

    fun recordAccepted(word: String, languageTag: String) {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return
        if (counts.size >= MAX_ENTRIES && !counts.containsKey(makeKey(clean, languageTag))) {
            val iterator = counts.keys.iterator()
            if (iterator.hasNext()) {
                counts.remove(iterator.next())
            }
        }
        counts.compute(makeKey(clean, languageTag)) { _, prev ->
            ((prev ?: 0) + 1).coerceAtMost(MAX_COUNT_PER_WORD)
        }
    }

    fun getAcceptanceBoost(word: String, languageTag: String): Float {
        val count = counts[makeKey(word.trim().lowercase(), languageTag)] ?: return 0f
        return (count * BOOST_PER_ACCEPTANCE).coerceAtMost(MAX_BOOST)
    }

    fun clear() {
        counts.clear()
    }

    private fun makeKey(normalizedWord: String, languageTag: String): String =
        "${languageTag.lowercase()}:$normalizedWord"

    companion object {
        private const val MAX_ENTRIES = 500
        private const val MAX_COUNT_PER_WORD = 4
        private const val BOOST_PER_ACCEPTANCE = 0.04f
        private const val MAX_BOOST = 0.16f
    }
}
