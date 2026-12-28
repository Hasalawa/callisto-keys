package com.callisto.keys.keyboard.swipe.domain.repository

import com.callisto.keys.keyboard.swipe.data.dictionary.EnglishSwipeEntry
import com.callisto.keys.keyboard.swipe.data.dictionary.SinhalaDirectSwipeEntry
import com.callisto.keys.keyboard.swipe.data.dictionary.SinhalaPhoneticSwipeEntry

/**
 * Offline local dictionary contract backing the Callisto Keys swipe typing engine.
 */
interface SwipeDictionaryRepository {
    suspend fun ensureIndexed()
    fun queryEnglishCandidates(startChars: Set<Char>, endChars: Set<Char>): List<EnglishSwipeEntry>
    fun querySinhalaPhoneticCandidates(startChars: Set<Char>, endChars: Set<Char>): List<SinhalaPhoneticSwipeEntry>
    fun querySinhalaDirectCandidates(startTokens: Set<String>, endTokens: Set<String>): List<SinhalaDirectSwipeEntry>
    fun recordAcceptedWord(word: String, languageTag: String)
    fun getAcceptanceBoost(word: String, languageTag: String): Float
    fun englishWordCount(): Int
    fun sinhalaPhoneticWordCount(): Int
    fun sinhalaDirectWordCount(): Int
}
