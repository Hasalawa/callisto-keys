package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.callisto.keys.core.personalization.domain.model.RecommendationRecord
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus
import com.callisto.keys.core.personalization.domain.model.RecommendationType
import com.callisto.keys.core.personalization.domain.model.SuggestionFeedbackRecord
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "personalization_suggestion_feedback",
    primaryKeys = ["normalizedCandidate", "languageTag"],
    indices = [
        Index(value = ["lastUpdatedAt"]),
    ],
)
data class SuggestionFeedbackEntity(
    val normalizedCandidate: String,
    val languageTag: String,
    val acceptedCount: Int,
    val rejectedCount: Int,
    val correctionCount: Int,
    val swipeAcceptedCount: Int,
    val lastUpdatedAt: Long,
) {
    fun toDomain(): SuggestionFeedbackRecord = SuggestionFeedbackRecord(
        normalizedCandidate = normalizedCandidate,
        languageTag = languageTag,
        acceptedCount = acceptedCount,
        rejectedCount = rejectedCount,
        correctionCount = correctionCount,
        swipeAcceptedCount = swipeAcceptedCount,
        lastUpdatedAt = lastUpdatedAt,
    )
}

@Entity(
    tableName = "personalization_behavior_counters",
    primaryKeys = ["bucket", "metricKey"],
    indices = [
        Index(value = ["bucket"]),
    ],
)
data class BehaviorCounterEntity(
    val bucket: String,
    val metricKey: String,
    val count: Int,
    val lastUpdatedAt: Long,
)

@Entity(
    tableName = "personalization_recommendations",
    indices = [
        Index(value = ["status"]),
    ],
)
data class AdaptiveRecommendationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val status: String,
    val previousValue: String?,
    val suggestedValue: String,
    val updatedAt: Long,
) {
    fun toDomain(): RecommendationRecord? {
        val parsedType = runCatching { RecommendationType.valueOf(type) }.getOrNull() ?: return null
        val parsedStatus = runCatching { RecommendationStatus.valueOf(status) }.getOrNull() ?: return null
        return RecommendationRecord(
            id = id,
            type = parsedType,
            status = parsedStatus,
            previousValue = previousValue,
            suggestedValue = suggestedValue,
            updatedAt = updatedAt,
        )
    }

    companion object {
        fun fromDomain(record: RecommendationRecord): AdaptiveRecommendationEntity =
            AdaptiveRecommendationEntity(
                id = record.id,
                type = record.type.name,
                status = record.status.name,
                previousValue = record.previousValue,
                suggestedValue = record.suggestedValue,
                updatedAt = record.updatedAt,
            )
    }
}

@Dao
interface PersonalizationDao {
    @Query("SELECT * FROM personalization_suggestion_feedback ORDER BY lastUpdatedAt DESC")
    fun observeAllFeedback(): Flow<List<SuggestionFeedbackEntity>>

    @Query("SELECT * FROM personalization_suggestion_feedback ORDER BY lastUpdatedAt DESC")
    suspend fun getAllFeedback(): List<SuggestionFeedbackEntity>

    @Query(
        "SELECT * FROM personalization_suggestion_feedback " +
            "WHERE normalizedCandidate = :candidate AND languageTag = :languageTag LIMIT 1",
    )
    suspend fun findFeedback(candidate: String, languageTag: String): SuggestionFeedbackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeedback(entity: SuggestionFeedbackEntity)

    @Query(
        "DELETE FROM personalization_suggestion_feedback WHERE " +
            "(normalizedCandidate || ':' || languageTag) NOT IN (" +
            "SELECT (normalizedCandidate || ':' || languageTag) FROM personalization_suggestion_feedback " +
            "ORDER BY lastUpdatedAt DESC LIMIT :maxKeep)",
    )
    suspend fun pruneFeedbackBeyond(maxKeep: Int)

    @Transaction
    suspend fun incrementFeedbackBounded(
        candidate: String,
        languageTag: String,
        acceptedDelta: Int,
        rejectedDelta: Int,
        correctionDelta: Int,
        swipeAcceptedDelta: Int,
        timestampMs: Long,
        maxKeep: Int,
    ) {
        val existing = findFeedback(candidate, languageTag)
        val updated = SuggestionFeedbackEntity(
            normalizedCandidate = candidate,
            languageTag = languageTag,
            acceptedCount = (existing?.acceptedCount ?: 0) + acceptedDelta,
            rejectedCount = (existing?.rejectedCount ?: 0) + rejectedDelta,
            correctionCount = (existing?.correctionCount ?: 0) + correctionDelta,
            swipeAcceptedCount = (existing?.swipeAcceptedCount ?: 0) + swipeAcceptedDelta,
            lastUpdatedAt = timestampMs,
        )
        upsertFeedback(updated)
        pruneFeedbackBeyond(maxKeep)
    }

    @Query("DELETE FROM personalization_suggestion_feedback")
    suspend fun clearFeedback()

    @Query("SELECT * FROM personalization_behavior_counters")
    fun observeAllCounters(): Flow<List<BehaviorCounterEntity>>

    @Query("SELECT * FROM personalization_behavior_counters")
    suspend fun getAllCounters(): List<BehaviorCounterEntity>

    @Query("SELECT * FROM personalization_behavior_counters WHERE bucket = :bucket AND metricKey = :metricKey LIMIT 1")
    suspend fun findCounter(bucket: String, metricKey: String): BehaviorCounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCounter(entity: BehaviorCounterEntity)

    @Transaction
    suspend fun incrementCounterAtomic(
        bucket: String,
        metricKey: String,
        delta: Int,
        timestampMs: Long,
    ) {
        val existing = findCounter(bucket, metricKey)
        upsertCounter(
            BehaviorCounterEntity(
                bucket = bucket,
                metricKey = metricKey,
                count = (existing?.count ?: 0) + delta,
                lastUpdatedAt = timestampMs,
            ),
        )
    }

    @Query("DELETE FROM personalization_behavior_counters")
    suspend fun clearCounters()

    @Query("SELECT * FROM personalization_recommendations ORDER BY updatedAt DESC")
    fun observeAllRecommendations(): Flow<List<AdaptiveRecommendationEntity>>

    @Query("SELECT * FROM personalization_recommendations ORDER BY updatedAt DESC")
    suspend fun getAllRecommendations(): List<AdaptiveRecommendationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecommendation(entity: AdaptiveRecommendationEntity)

    @Query("DELETE FROM personalization_recommendations")
    suspend fun clearRecommendations()
}
