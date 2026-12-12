package com.callisto.keys.core.ai.cache

import com.callisto.keys.core.ai.model.AIResponse
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thread-safe bounded LRU cache for reusable AI and rewrite responses.
 * Stored strictly in volatile memory and cleared immediately on user privacy actions.
 */
@Singleton
class SuggestionCache @Inject constructor() {

    private val lock = Any()
    private val map = object : LinkedHashMap<String, AIResponse>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AIResponse>?): Boolean =
            size > MAX_ENTRIES
    }

    fun get(key: String): AIResponse? = synchronized(lock) {
        map[key]?.copy(fromCache = true)
    }

    fun put(key: String, response: AIResponse) {
        if (response.errorCode != null || response.suggestions.isEmpty()) return
        synchronized(lock) {
            map[key] = response
        }
    }

    fun clear() {
        synchronized(lock) {
            map.clear()
        }
    }

    fun size(): Int = synchronized(lock) { map.size }

    private companion object {
        const val MAX_ENTRIES = 128
    }
}
