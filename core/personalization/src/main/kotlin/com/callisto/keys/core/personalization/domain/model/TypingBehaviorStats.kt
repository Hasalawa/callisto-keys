package com.callisto.keys.core.personalization.domain.model

/**
 * Bounded aggregate counters describing typing behavior without storing raw typed content.
 */
data class TypingBehaviorStats(
    val languageUsageCounts: Map<String, Int> = emptyMap(),
    val layoutUsageCounts: Map<String, Int> = emptyMap(),
    val symbolUsageCounts: Map<String, Int> = emptyMap(),
    val emojiCategoryCounts: Map<String, Int> = emptyMap(),
    val totalAcceptedSuggestions: Int = 0,
    val totalRejectedSuggestions: Int = 0,
    val totalCorrections: Int = 0,
    val totalSwipeSelections: Int = 0,
    val lastUpdatedAt: Long = 0L,
) {
    val mostUsedLanguage: String?
        get() = languageUsageCounts.maxByOrNull { it.value }?.key

    val mostUsedLayout: String?
        get() = layoutUsageCounts.maxByOrNull { it.value }?.key

    val topSymbols: List<Pair<String, Int>>
        get() = symbolUsageCounts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }

    val preferredEmojiCategory: String?
        get() = emojiCategoryCounts.maxByOrNull { it.value }?.key

    companion object {
        const val BUCKET_LANGUAGE = "language"
        const val BUCKET_LAYOUT = "layout"
        const val BUCKET_SYMBOL = "symbol"
        const val BUCKET_EMOJI_CATEGORY = "emoji_category"
        const val BUCKET_SUMMARY = "summary"
        const val KEY_ACCEPTED = "accepted_suggestions"
        const val KEY_REJECTED = "rejected_suggestions"
        const val KEY_CORRECTIONS = "corrections"
        const val KEY_SWIPE_SELECTIONS = "swipe_selections"
    }
}
