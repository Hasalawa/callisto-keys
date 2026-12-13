package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.model.ClipboardPasteRequest
import com.callisto.keys.core.clipboard.model.ClipboardPasteSource
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.model.TextSnippet
import com.callisto.keys.core.clipboard.repository.InMemoryClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.InMemoryTextSnippetRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardPreferences
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClipboardPasteGuardTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `paste requests preserve Sinhala emoji multiline text and enforce session and sensitive guards`() =
        runTest(mainDispatcherRule.testDispatcher) {
        val historyRepo = InMemoryClipboardHistoryRepository()
        val snippetRepo = InMemoryTextSnippetRepository()
        val security = ClipboardSecurityManager()
        val sysClip = object : SystemClipboardDataSource {
            override fun readPrimaryClip() = ClipboardReadResult.Available(RawClipboardClip("x", ClipboardItemType.PLAIN_TEXT))
            override fun writePlainText(label: String, text: String) = true
            override fun startObserving(onClipChanged: () -> Unit) = Unit
            override fun stopObserving() = Unit
        }
        val manager = CallistoClipboardManager(
            systemClipboard = sysClip,
            historyRepository = historyRepo,
            snippetRepository = snippetRepo,
            historyManager = ClipboardHistoryManager(historyRepo, ClipboardValidator(), security, ClipboardClock { 1_000L }),
            securityManager = security,
            dispatchers = mainDispatcherRule.dispatchers,
            logger = NoOpCallistoLogger,
        )

        val requests = mutableListOf<ClipboardPasteRequest>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.pasteEvents.collect { requests.add(it) }
        }

        manager.onInputViewStarted(42L, isSensitiveField = false, preferences = KeyboardPreferences())
        val item = ClipboardItem(
            id = 1L,
            content = "ශ්‍රී ලංකා 🇱🇰\nColombo 07",
            category = ClipboardCategory.MULTILINE,
            createdAt = 100L,
            updatedAt = 100L,
            contentHash = "hash",
            previewText = "ශ්‍රී ලංකා 🇱🇰 Colombo 07",
            characterCount = 22,
        )
        manager.pasteItem(item)
        advanceUntilIdle()
        assertEquals(1, requests.size)
        val req = requests.first()
        assertEquals("ශ්‍රී ලංකා 🇱🇰\nColombo 07", req.text)
        assertEquals(ClipboardPasteSource.HISTORY_ITEM, req.sourceType)

        // Matching session + non-sensitive field allows commit; stale session or sensitive field rejects
        assertTrue(security.canPaste(req.inputSessionToken, currentSessionToken = 42L, isSensitiveField = false))
        assertFalse(security.canPaste(req.inputSessionToken, currentSessionToken = 43L, isSensitiveField = false))
        assertFalse(security.canPaste(req.inputSessionToken, currentSessionToken = 42L, isSensitiveField = true))

        // Snippet paste blocked when field turns sensitive
        manager.onInputSessionUpdated(43L, isSensitiveField = true)
        val snippet = TextSnippet(
            id = 9L,
            title = "Pin test",
            content = "Secret snippet",
            category = SnippetCategory.GENERAL,
            createdAt = 100L,
            updatedAt = 100L,
        )
        manager.pasteSnippet(snippet)
        advanceUntilIdle()
        assertEquals(1, requests.size)

        job.cancel()
        manager.release()
    }
}
