package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.model.ClipboardCaptureOutcome
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.repository.InMemoryClipboardHistoryRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.domain.model.KeyboardPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardHistoryManagerTest {

    private var nowMs = 1_000_000L
    private val clock = ClipboardClock { nowMs }
    private val repo = InMemoryClipboardHistoryRepository()
    private val manager = ClipboardHistoryManager(
        historyRepository = repo,
        validator = ClipboardValidator(),
        securityManager = ClipboardSecurityManager(),
        clock = clock,
    )

    @Test
    fun `captures deduplicates pins favorites deletes restores and searches Sinhala and English`() = runTest {
        val prefs = KeyboardPreferences()

        val r1 = manager.captureClip(
            RawClipboardClip("මම ගෙදර යනවා 🎉", ClipboardItemType.PLAIN_TEXT),
            prefs,
        )
        assertTrue(r1 is ClipboardCaptureOutcome.Saved)

        nowMs += 5_000L
        val r2 = manager.captureClip(
            RawClipboardClip("Quarterly report draft", ClipboardItemType.PLAIN_TEXT),
            prefs,
        )
        assertTrue(r2 is ClipboardCaptureOutcome.Saved)

        // Copying exact same Sinhala clip bumps timestamp instead of creating duplicate row
        nowMs += 5_000L
        val dup = manager.captureClip(
            RawClipboardClip("මම ගෙදර යනවා 🎉", ClipboardItemType.PLAIN_TEXT),
            prefs,
        )
        assertTrue(dup is ClipboardCaptureOutcome.DuplicateUpdated)

        val recent = repo.observeRecent(limit = 50, showPinnedFirst = true).first()
        assertEquals(2, recent.size)
        assertEquals("මම ගෙදර යනවා 🎉", recent.first().content)

        // Pin & favorite
        assertTrue(manager.togglePin(recent.first()))
        manager.toggleFavorite(recent.last())
        assertEquals(1, repo.observePinned().first().size)
        assertEquals(1, repo.observeFavorites().first().size)

        // Search English & Sinhala
        assertEquals(1, repo.search("ගෙදර", 50).first().size)
        assertEquals(1, repo.search("QUARTERLY", 50).first().size)
        assertEquals(2, repo.search("", 50).first().size)

        // Delete & restore
        val removed = recent.last()
        manager.deleteItem(removed.id)
        assertEquals(1, repo.observeRecent(50, true).first().size)
        manager.restoreItem(removed)
        assertEquals(2, repo.observeRecent(50, true).first().size)
    }

    @Test
    fun `respects disabled paused and sensitive flags and preserves pinned during expiration and trimming`() = runTest {
        val disabled = KeyboardPreferences(clipboardHistoryEnabled = false)
        assertEquals(
            ClipboardCaptureOutcome.SkippedDisabled,
            manager.captureClip(RawClipboardClip("abc", ClipboardItemType.PLAIN_TEXT), disabled),
        )

        val paused = KeyboardPreferences(clipboardCapturePaused = true)
        assertEquals(
            ClipboardCaptureOutcome.SkippedPaused,
            manager.captureClip(RawClipboardClip("abc", ClipboardItemType.PLAIN_TEXT), paused),
        )
        // Manual bypasses pause flag
        assertTrue(
            manager.captureClip(
                RawClipboardClip("manual clip", ClipboardItemType.PLAIN_TEXT),
                paused,
                bypassPauseCheck = true,
            ) is ClipboardCaptureOutcome.Saved,
        )

        // Sensitive metadata or OTP excluded
        val defaultPrefs = KeyboardPreferences()
        assertEquals(
            ClipboardCaptureOutcome.SkippedSensitiveMetadata,
            manager.captureClip(
                RawClipboardClip("normal", ClipboardItemType.PLAIN_TEXT, isSensitiveMetadata = true),
                defaultPrefs,
            ),
        )
        assertEquals(
            ClipboardCaptureOutcome.SkippedSensitiveHeuristic,
            manager.captureClip(
                RawClipboardClip("123456", ClipboardItemType.PLAIN_TEXT),
                defaultPrefs,
            ),
        )

        // Create old pinned item + old unpinned item + fresh unpinned items exceeding cap
        val pinned = (manager.captureClip(
            RawClipboardClip("Pinned note සිංහල", ClipboardItemType.PLAIN_TEXT),
            defaultPrefs,
        ) as ClipboardCaptureOutcome.Saved).item
        manager.togglePin(pinned)

        nowMs += 1_000L
        manager.captureClip(RawClipboardClip("Old expired clip", ClipboardItemType.PLAIN_TEXT), defaultPrefs)

        // Advance 10 days -> expiration at 7 days must remove old unpinned item but keep pinned item
        nowMs += 10L * 86_400_000L
        val tightPrefs = KeyboardPreferences(clipboardMaxHistoryItems = 20, clipboardAutoCleanupDays = 7)
        for (i in 1..25) {
            nowMs += 100L
            manager.captureClip(RawClipboardClip("Fresh clip $i", ClipboardItemType.PLAIN_TEXT), tightPrefs)
        }
        manager.runMaintenance(tightPrefs)

        val remaining = repo.observeRecent(limit = 100, showPinnedFirst = true).first()
        assertTrue(remaining.any { it.content == "Pinned note සිංහල" })
        assertFalse(remaining.any { it.content == "Old expired clip" })
        assertEquals(20, remaining.count { !it.isPinned })

        // Clear unpinned leaves pinned intact; clearAll wipes everything
        manager.clearHistory(preservePinned = true)
        assertEquals(1, repo.observeRecent(100, true).first().size)
        manager.clearHistory(preservePinned = false)
        assertTrue(repo.observeRecent(100, true).first().isEmpty())
    }
}
