package com.callisto.keys.data.repository

import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.personalization.domain.model.RecommendationRecord
import com.callisto.keys.core.personalization.domain.model.SuggestionFeedbackRecord
import com.callisto.keys.core.personalization.domain.model.TypingBehaviorStats
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import com.callisto.keys.data.local.AdaptiveRecommendationEntity
import com.callisto.keys.data.local.BehaviorCounterEntity
import com.callisto.keys.data.local.PersonalizationDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val TAG = "TypingBehaviorRepo"

/**
 * Room-backed local personalization repository exposing volatile in-memory snapshots
 * so IME suggestion ranking never blocks the main thread on SQLite I/O.
 */
@Singleton
class RoomTypingBehaviorRepository @Inject constructor(
    private val dao: PersonalizationDao,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : TypingBehaviorRepository {

    @Volatile
    private var feedbackSnapshot: Map<String, SuggestionFeedbackRecord> = emptyMap()

    @Volatile
    private var behaviorStatsSnapshot: TypingBehaviorStats = TypingBehaviorStats()

    @Volatile
    private var recommendationsSnapshot: List<RecommendationRecord> = emptyList()

    override suspend fun warmSnapshot() {
        withContext(dispatchers.io) {
            runCatching {
                feedbackSnapshot = dao.getAllFeedback().associate { entity ->
                    val domain = entity.toDomain()
                    TypingBehaviorRepository.feedbackKey(domain.normalizedCandidate, domain.languageTag) to domain
                }
                behaviorStatsSnapshot = mapCountersToStats(dao.getAllCounters())
                recommendationsSnapshot = dao.getAllRecommendations().mapNotNull { it.toDomain() }
            }.onFailure { error ->
                logger.warn(TAG, "Failed warming personalization snapshots", error)
            }
        }
    }

    override fun observeFeedback(): Flow<Map<String, SuggestionFeedbackRecord>> =
        dao.observeAllFeedback()
            .map { entities ->
                val mapped = entities.associate { entity ->
                    val domain = entity.toDomain()
                    TypingBehaviorRepository.feedbackKey(domain.normalizedCandidate, domain.languageTag) to domain
                }
                feedbackSnapshot = mapped
                mapped
            }
            .catch { error ->
                logger.warn(TAG, "Failed observing suggestion feedback", error)
                emit(emptyMap())
            }

    override fun getFeedbackSnapshot(): Map<String, SuggestionFeedbackRecord> = feedbackSnapshot

    override fun observeBehaviorStats(): Flow<TypingBehaviorStats> =
        dao.observeAllCounters()
            .map { entities ->
                val mapped = mapCountersToStats(entities)
                behaviorStatsSnapshot = mapped
                mapped
            }
            .catch { error ->
                logger.warn(TAG, "Failed observing behavior counters", error)
                emit(TypingBehaviorStats())
            }

    override fun getBehaviorStatsSnapshot(): TypingBehaviorStats = behaviorStatsSnapshot

    override fun observeRecommendations(): Flow<List<RecommendationRecord>> =
        dao.observeAllRecommendations()
            .map { entities ->
                val mapped = entities.mapNotNull { it.toDomain() }
                recommendationsSnapshot = mapped
                mapped
            }
            .catch { error ->
                logger.warn(TAG, "Failed observing adaptive recommendations", error)
                emit(emptyList())
            }

    override fun getRecommendationsSnapshot(): List<RecommendationRecord> = recommendationsSnapshot

    override suspend fun recordFeedbackIncrement(
        normalizedCandidate: String,
        languageTag: String,
        acceptedDelta: Int,
        rejectedDelta: Int,
        correctionDelta: Int,
        swipeAcceptedDelta: Int,
        timestampMs: Long,
    ) {
        val lang = languageTag.lowercase()
        withContext(dispatchers.io) {
            runCatching {
                dao.incrementFeedbackBounded(
                    candidate = normalizedCandidate,
                    languageTag = lang,
                    acceptedDelta = acceptedDelta,
                    rejectedDelta = rejectedDelta,
                    correctionDelta = correctionDelta,
                    swipeAcceptedDelta = swipeAcceptedDelta,
                    timestampMs = timestampMs,
                    maxKeep = TypingBehaviorRepository.MAX_FEEDBACK_ENTRIES,
                )
                if (acceptedDelta > 0) {
                    dao.incrementCounterAtomic(
                        TypingBehaviorStats.BUCKET_SUMMARY,
                        TypingBehaviorStats.KEY_ACCEPTED,
                        acceptedDelta,
                        timestampMs,
                    )
                }
                if (rejectedDelta > 0) {
                    dao.incrementCounterAtomic(
                        TypingBehaviorStats.BUCKET_SUMMARY,
                        TypingBehaviorStats.KEY_REJECTED,
                        rejectedDelta,
                        timestampMs,
                    )
                }
                if (correctionDelta > 0) {
                    dao.incrementCounterAtomic(
                        TypingBehaviorStats.BUCKET_SUMMARY,
                        TypingBehaviorStats.KEY_CORRECTIONS,
                        correctionDelta,
                        timestampMs,
                    )
                }
                if (swipeAcceptedDelta > 0) {
                    dao.incrementCounterAtomic(
                        TypingBehaviorStats.BUCKET_SUMMARY,
                        TypingBehaviorStats.KEY_SWIPE_SELECTIONS,
                        swipeAcceptedDelta,
                        timestampMs,
                    )
                }
                refreshSnapshotsLocked()
            }.onFailure { error ->
                logger.warn(TAG, "Failed recording personalization feedback", error)
            }
        }
    }

    override suspend fun incrementCounter(bucket: String, metricKey: String, timestampMs: Long) {
        withContext(dispatchers.io) {
            runCatching {
                dao.incrementCounterAtomic(bucket, metricKey, delta = 1, timestampMs = timestampMs)
                behaviorStatsSnapshot = mapCountersToStats(dao.getAllCounters())
            }.onFailure { error ->
                logger.warn(TAG, "Failed incrementing behavior counter", error)
            }
        }
    }

    override suspend fun upsertRecommendation(record: RecommendationRecord) {
        withContext(dispatchers.io) {
            runCatching {
                dao.upsertRecommendation(AdaptiveRecommendationEntity.fromDomain(record))
                recommendationsSnapshot = dao.getAllRecommendations().mapNotNull { it.toDomain() }
            }.onFailure { error ->
                logger.warn(TAG, "Failed updating recommendation record", error)
            }
        }
    }

    override suspend fun clearFeedback() {
        withContext(dispatchers.io) {
            runCatching {
                dao.clearFeedback()
                feedbackSnapshot = emptyMap()
            }.onFailure { error ->
                logger.warn(TAG, "Failed clearing suggestion feedback", error)
            }
        }
    }

    override suspend fun clearBehaviorStats() {
        withContext(dispatchers.io) {
            runCatching {
                dao.clearCounters()
                behaviorStatsSnapshot = TypingBehaviorStats()
            }.onFailure { error ->
                logger.warn(TAG, "Failed clearing behavior stats", error)
            }
        }
    }

    override suspend fun clearRecommendations() {
        withContext(dispatchers.io) {
            runCatching {
                dao.clearRecommendations()
                recommendationsSnapshot = emptyList()
            }.onFailure { error ->
                logger.warn(TAG, "Failed clearing recommendations", error)
            }
        }
    }

    private suspend fun refreshSnapshotsLocked() {
        feedbackSnapshot = dao.getAllFeedback().associate { entity ->
            val domain = entity.toDomain()
            TypingBehaviorRepository.feedbackKey(domain.normalizedCandidate, domain.languageTag) to domain
        }
        behaviorStatsSnapshot = mapCountersToStats(dao.getAllCounters())
    }

    private fun mapCountersToStats(entities: List<BehaviorCounterEntity>): TypingBehaviorStats {
        if (entities.isEmpty()) return TypingBehaviorStats()
        val langMap = LinkedHashMap<String, Int>()
        val layoutMap = LinkedHashMap<String, Int>()
        val symbolMap = LinkedHashMap<String, Int>()
        val emojiCatMap = LinkedHashMap<String, Int>()
        var accepted = 0
        var rejected = 0
        var corrections = 0
        var swipes = 0
        var latest = 0L

        for (entity in entities) {
            if (entity.lastUpdatedAt > latest) latest = entity.lastUpdatedAt
            when (entity.bucket) {
                TypingBehaviorStats.BUCKET_LANGUAGE -> langMap[entity.metricKey] = entity.count
                TypingBehaviorStats.BUCKET_LAYOUT -> layoutMap[entity.metricKey] = entity.count
                TypingBehaviorStats.BUCKET_SYMBOL -> symbolMap[entity.metricKey] = entity.count
                TypingBehaviorStats.BUCKET_EMOJI_CATEGORY -> emojiCatMap[entity.metricKey] = entity.count
                TypingBehaviorStats.BUCKET_SUMMARY -> when (entity.metricKey) {
                    TypingBehaviorStats.KEY_ACCEPTED -> accepted = entity.count
                    TypingBehaviorStats.KEY_REJECTED -> rejected = entity.count
                    TypingBehaviorStats.KEY_CORRECTIONS -> corrections = entity.count
                    TypingBehaviorStats.KEY_SWIPE_SELECTIONS -> swipes = entity.count
                }
            }
        }

        return TypingBehaviorStats(
            languageUsageCounts = langMap,
            layoutUsageCounts = layoutMap,
            symbolUsageCounts = symbolMap,
            emojiCategoryCounts = emojiCatMap,
            totalAcceptedSuggestions = accepted,
            totalRejectedSuggestions = rejected,
            totalCorrections = corrections,
            totalSwipeSelections = swipes,
            lastUpdatedAt = latest,
        )
    }
}
