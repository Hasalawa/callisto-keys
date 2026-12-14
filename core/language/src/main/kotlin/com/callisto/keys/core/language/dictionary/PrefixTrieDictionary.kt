package com.callisto.keys.core.language.dictionary

import com.callisto.keys.core.language.model.SinhalaDictionaryEntry

/**
 * Thread-safe immutable snapshot prefix index for fast O(prefix + k) dictionary lookups
 * without scanning the entire vocabulary on each keypress.
 */
class PrefixTrieDictionary(
    entries: List<SinhalaDictionaryEntry>,
) {

    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        val entries = ArrayList<SinhalaDictionaryEntry>(2)
    }

    private val latinRoot = TrieNode()
    private val sinhalaRoot = TrieNode()
    private val exactLatinMap: Map<String, List<SinhalaDictionaryEntry>>

    init {
        val sorted = entries.sortedByDescending { it.frequency }
        val groupedExact = HashMap<String, MutableList<SinhalaDictionaryEntry>>(sorted.size)

        for (entry in sorted) {
            val normalizedLatin = entry.latinInput.lowercase()
            groupedExact.getOrPut(normalizedLatin) { ArrayList(2) }.add(entry)
            insertIntoTrie(latinRoot, normalizedLatin, entry)
            insertIntoTrie(sinhalaRoot, entry.sinhalaWord, entry)
        }

        exactLatinMap = groupedExact
    }

    fun lookupExactLatin(latinInput: String): List<SinhalaDictionaryEntry> {
        if (latinInput.isEmpty()) return emptyList()
        return exactLatinMap[latinInput.lowercase()].orEmpty()
    }

    fun searchLatinPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> {
        if (prefix.isEmpty() || limit <= 0) return emptyList()
        return searchPrefix(latinRoot, prefix.lowercase(), limit)
    }

    fun searchSinhalaPrefix(prefix: String, limit: Int): List<SinhalaDictionaryEntry> {
        if (prefix.isEmpty() || limit <= 0) return emptyList()
        return searchPrefix(sinhalaRoot, prefix, limit)
    }

    private fun insertIntoTrie(
        root: TrieNode,
        key: String,
        entry: SinhalaDictionaryEntry,
    ) {
        var node = root
        for (ch in key) {
            node = node.children.getOrPut(ch) { TrieNode() }
        }
        node.entries.add(entry)
    }

    private fun searchPrefix(
        root: TrieNode,
        prefix: String,
        limit: Int,
    ): List<SinhalaDictionaryEntry> {
        var node = root
        for (ch in prefix) {
            node = node.children[ch] ?: return emptyList()
        }

        val collected = ArrayList<SinhalaDictionaryEntry>(limit * 2)
        val stack = ArrayDeque<TrieNode>()
        stack.addLast(node)

        val traversalCap = maxOf(limit * 16, 256)
        while (stack.isNotEmpty() && collected.size < traversalCap) {
            val current = stack.removeLast()
            collected.addAll(current.entries)
            for (child in current.children.values) {
                stack.addLast(child)
            }
        }

        return collected
            .sortedByDescending { it.frequency }
            .distinctBy { it.sinhalaWord }
            .take(limit)
    }
}
