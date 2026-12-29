package com.callisto.keys.core.personalization.domain.repository

import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.RecommendationRecord
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus
import com.callisto.keys.core.personalization.domain.model.SuggestionFeedbackRecord
import com.callisto.keys.core.personalization.domain.model.TypingBehaviorStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local-only store for aggregate suggestion feedback, behavior counters, and
 * adaptive recommendation states. Exposes volatile in-memory snapshots so IME
 * suggestion ranking never performs disk/SQLite I/O on the main thread.
 */
interface TypingBehaviorRepository {
    suspend fun warmSnapshot() = Unit

    fun observeFeedback(): Flow<Map<String, SuggestionFeedbackRecord>>
    fun getFeedbackSnapshot(): Map<String, SuggestionFeedbackRecord>

    fun observeBehaviorStats(): Flow<TypingBehaviorStats>
    fun getBehaviorStatsSnapshot(): TypingBehaviorStats

    fun observeRecommendations(): Flow<List<RecommendationRecord>>
    fun getRecommendationsSnapshot(): List<RecommendationRecord>

    suspend fun recordFeedbackIncrement(
        normalizedCandidate: String,
        languageTag: String,
        acceptedDelta: Int = 0,
        rejectedDelta: Int = 0,
        correctionDelta: Int = 0,
        swipeAcceptedDelta: Int = 0,
        timestampMs: Long,
    )

    suspend fun incrementCounter(bucket: String, metricKey: String, timestampMs: Long)

    suspend fun upsertRecommendation(record: RecommendationRecord)

    suspend fun clearFeedback()
    suspend fun clearBehaviorStats()
    suspend fun clearRecommendations()

    companion object {
        const val MAX_FEEDBACK_ENTRIES = 500
        const val MAX_SYMBOLS_PER_BUCKET = 64

        fun feedbackKey(normalizedCandidate: String, languageTag: String): String =
            "${languageTag.lowercase()}:$normalizedCandidate"
    }
}

/**
 * Pure-Kotlin in-memory [TypingBehaviorRepository] for JVM unit tests and isolated engine runs.
 */
class InMemoryTypingBehaviorRepository : TypingBehaviorRepository {

    private val feedbackFlow = MutableStateFlow<Map<String, SuggestionFeedbackRecord>>(emptyMap())
    private val statsFlow = MutableStateFlow(TypingBehaviorStats())
    private val recommendationsFlow = MutableStateFlow<List<RecommendationRecord>>(emptyList())

    override fun observeFeedback(): Flow<Map<String, SuggestionFeedbackRecord>> = feedbackFlow.asStateFlow()
    override fun getFeedbackSnapshot(): Map<String, SuggestionFeedbackRecord> = feedbackFlow.value

    override fun observeBehaviorStats(): Flow<TypingBehaviorStats> = statsFlow.asStateFlow()
    override fun getBehaviorStatsSnapshot(): TypingBehaviorStats = statsFlow.value

    override fun observeRecommendations(): Flow<List<RecommendationRecord>> = recommendationsFlow.asStateFlow()
    override fun getRecommendationsSnapshot(): List<RecommendationRecord> = recommendationsFlow.value

    override suspend fun recordFeedbackIncrement(
        normalizedCandidate: String,
        languageTag: String,
        acceptedDelta: Int,
        rejectedDelta: Int,
        correctionDelta: Int,
        swipeAcceptedDelta: Int,
        timestampMs: Long,
    ) {
        val key = TypingBehaviorRepository.feedbackKey(normalizedCandidate, languageTag)
        feedbackFlow.update { current ->
            val prev = current[key]
            val updated = SuggestionFeedbackRecord(
                normalizedCandidate = normalizedCandidate,
                languageTag = languageTag.lowercase(),
                acceptedCount = (prev?.acceptedCount ?: 0) + acceptedDelta,
                rejectedCount = (prev?.rejectedCount ?: 0) + rejectedDelta,
                correctionCount = (prev?.correctionCount ?: 0) + correctionDelta,
                swipeAcceptedCount = (prev?.swipeAcceptedCount ?: 0) + swipeAcceptedDelta,
                lastUpdatedAt = timestampMs,
            )
            val next = LinkedHashMap(current)
            next[key] = updated
            if (next.size > TypingBehaviorRepository.MAX_FEEDBACK_ENTRIES) {
                val oldestKey = next.entries.minByOrNull { it.value.lastUpdatedAt }?.key
                if (oldestKey != null) next.remove(oldestKey)
            }
            next
        }
        statsFlow.update { cur ->
            cur.copy(
                totalAcceptedSuggestions = cur.totalAcceptedSuggestions + acceptedDelta,
                totalRejectedSuggestions = cur.totalRejectedSuggestions + rejectedDelta,
                totalCorrections = cur.totalCorrections + correctionDelta,
                totalSwipeSelections = cur.totalSwipeSelections + swipeAcceptedDelta,
                lastUpdatedAt = timestampMs,
            )
        }
    }

    override suspend fun incrementCounter(bucket: String, metricKey: String, timestampMs: Long) {
        statsFlow.update { cur ->
            when (bucket) {
                TypingBehaviorStats.BUCKET_LANGUAGE -> {
                    val m = cur.languageUsageCounts.toMutableMap()
                    m[metricKey] = (m[metricKey] ?: 0) + 1
                    cur.copy(languageUsageCounts = m, lastUpdatedAt = timestampMs)
                }
                TypingBehaviorStats.BUCKET_LAYOUT -> {
                    val m = cur.layoutUsageCounts.toMutableMap()
                    m[metricKey] = (m[metricKey] ?: 0) + 1
                    cur.copy(layoutUsageCounts = m, lastUpdatedAt = timestampMs)
                }
                TypingBehaviorStats.BUCKET_SYMBOL -> {
                    val m = cur.symbolUsageCounts.toMutableMap()
                    if (m.containsKey(metricKey) || m.size < TypingBehaviorRepository.MAX_SYMBOLS_PER_BUCKET) {
                        m[metricKey] = (m[metricKey] ?: 0) + 1
                    }
                    cur.copy(symbolUsageCounts = m, lastUpdatedAt = timestampMs)
                }
                TypingBehaviorStats.BUCKET_EMOJI_CATEGORY -> {
                    val m = cur.emojiCategoryCounts.toMutableMap()
                    m[metricKey] = (m[metricKey] ?: 0) + 1
                    cur.copy(emojiCategoryCounts = m, lastUpdatedAt = timestampMs)
                }
                else -> cur
            }
        }
    }

    override suspend fun upsertRecommendation(record: RecommendationRecord) {
        recommendationsFlow.update { current ->
            current.filterNot { it.id == record.id } + record
        }
    }

    override suspend fun clearFeedback() {
        feedbackFlow.value = emptyMap()
    }

    override suspend fun clearBehaviorStats() {
        statsFlow.value = TypingBehaviorStats()
    }

    override suspend fun clearRecommendations() {
        recommendationsFlow.value = emptyList()
    }
}
