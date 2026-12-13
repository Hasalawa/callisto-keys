package com.callisto.keys.core.clipboard.history

import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.model.ClipboardCaptureOutcome
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.repository.ClipboardHistoryRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.security.SensitiveReason
import com.callisto.keys.core.clipboard.validation.ClipboardValidationResult
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.domain.model.KeyboardPreferences
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wall-clock abstraction allowing deterministic timestamp and expiry tests.
 */
fun interface ClipboardClock {
    fun currentTimeMillis(): Long
}

/**
 * Coordinates validation, privacy filtering, deduplication, pinning limits,
 * and background expiration cleanup for local clipboard history.
 */
@Singleton
class ClipboardHistoryManager @Inject constructor(
    private val historyRepository: ClipboardHistoryRepository,
    private val validator: ClipboardValidator,
    private val securityManager: ClipboardSecurityManager,
    private val clock: ClipboardClock,
) {
    suspend fun captureClip(
        rawClip: RawClipboardClip?,
        preferences: KeyboardPreferences,
        bypassPauseCheck: Boolean = false,
    ): ClipboardCaptureOutcome {
        if (!preferences.clipboardHistoryEnabled) {
            return ClipboardCaptureOutcome.SkippedDisabled
        }
        if (preferences.clipboardCapturePaused && !bypassPauseCheck) {
            return ClipboardCaptureOutcome.SkippedPaused
        }

        val validated = when (val res = validator.validate(rawClip)) {
            is ClipboardValidationResult.Valid -> res
            ClipboardValidationResult.Empty -> return ClipboardCaptureOutcome.SkippedEmpty
            ClipboardValidationResult.Unsupported -> return ClipboardCaptureOutcome.SkippedUnsupported
            ClipboardValidationResult.TooLarge -> return ClipboardCaptureOutcome.SkippedTooLarge
        }

        val assessment = securityManager.assess(
            text = validated.normalizedContent,
            isSensitiveMetadata = validated.isSensitiveMetadata,
            excludeSensitive = preferences.clipboardExcludeSensitive,
        )
        if (assessment.isSensitive) {
            return when (assessment.reason) {
                SensitiveReason.ANDROID_METADATA -> ClipboardCaptureOutcome.SkippedSensitiveMetadata
                else -> ClipboardCaptureOutcome.SkippedSensitiveHeuristic
            }
        }

        val now = clock.currentTimeMillis()
        val existing = historyRepository.findByHash(validated.contentHash)
        if (existing != null) {
            val refreshed = existing.copy(
                updatedAt = now,
                previewText = validated.previewText,
                category = validated.category,
                source = validated.source ?: existing.source,
            )
            historyRepository.update(refreshed)
            return ClipboardCaptureOutcome.DuplicateUpdated(refreshed)
        }

        val newItem = ClipboardItem(
            id = 0L,
            content = validated.normalizedContent,
            contentType = validated.contentType,
            category = validated.category,
            createdAt = now,
            updatedAt = now,
            isPinned = false,
            isFavorite = false,
            contentHash = validated.contentHash,
            source = validated.source,
            previewText = validated.previewText,
            isSensitive = false,
            characterCount = validated.characterCount,
        )
        val insertedId = historyRepository.insert(newItem)
        historyRepository.trimExcessUnpinned(preferences.clipboardMaxHistoryItems.coerceIn(20, 200))
        return ClipboardCaptureOutcome.Saved(newItem.copy(id = insertedId))
    }

    suspend fun togglePin(item: ClipboardItem): Boolean {
        val nextPinned = !item.isPinned
        if (nextPinned && historyRepository.countPinned() >= MAX_PINNED_ITEMS) {
            return false
        }
        historyRepository.setPinned(item.id, nextPinned, clock.currentTimeMillis())
        return true
    }

    suspend fun toggleFavorite(item: ClipboardItem) {
        historyRepository.setFavorite(item.id, !item.isFavorite, clock.currentTimeMillis())
    }

    suspend fun deleteItem(id: Long) {
        historyRepository.deleteById(id)
    }

    suspend fun restoreItem(item: ClipboardItem): Long {
        val restored = item.copy(
            id = 0L,
            updatedAt = clock.currentTimeMillis(),
        )
        return historyRepository.insert(restored)
    }

    suspend fun clearHistory(preservePinned: Boolean = true) {
        if (preservePinned) {
            historyRepository.clearUnpinned()
        } else {
            historyRepository.clearAll()
        }
    }

    suspend fun runMaintenance(preferences: KeyboardPreferences) {
        val now = clock.currentTimeMillis()
        val cleanupDays = preferences.clipboardAutoCleanupDays.coerceIn(0, 365)
        if (cleanupDays > 0) {
            val cutoff = now - cleanupDays * MILLIS_PER_DAY
            historyRepository.pruneExpired(cutoff)
        }
        historyRepository.trimExcessUnpinned(preferences.clipboardMaxHistoryItems.coerceIn(20, 200))
    }

    companion object {
        const val MAX_PINNED_ITEMS = 25
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
