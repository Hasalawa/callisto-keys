package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.model.ClipboardPasteRequest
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClipboardManagerOrchestrationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeSystemClipboardDataSource : SystemClipboardDataSource {
        var currentResult: ClipboardReadResult = ClipboardReadResult.Empty
        var observing: Boolean = false
        private var listener: (() -> Unit)? = null

        override fun readPrimaryClip(): ClipboardReadResult = currentResult

        override fun writePlainText(label: String, text: String): Boolean {
            currentResult = ClipboardReadResult.Available(RawClipboardClip(text, ClipboardItemType.PLAIN_TEXT))
            listener?.invoke()
            return true
        }

        override fun startObserving(onClipChanged: () -> Unit) {
            observing = true
            listener = onClipChanged
        }

        override fun stopObserving() {
            observing = false
            listener = null
        }

        fun simulateCopy(text: String, sensitive: Boolean = false) {
            currentResult = ClipboardReadResult.Available(
                RawClipboardClip(text, ClipboardItemType.PLAIN_TEXT, isSensitiveMetadata = sensitive),
            )
            listener?.invoke()
        }
    }

    @Test
    fun `lifecycle search snippet paste sensitive blocking and clear-on-disable work cleanly`() =
        runTest(mainDispatcherRule.testDispatcher) {
        val sysClip = FakeSystemClipboardDataSource()
        val historyRepo = InMemoryClipboardHistoryRepository()
        val snippetRepo = InMemoryTextSnippetRepository()
        var nowMs = 5_000L
        val clock = ClipboardClock { nowMs }
        val security = ClipboardSecurityManager()
        val manager = CallistoClipboardManager(
            systemClipboard = sysClip,
            historyRepository = historyRepo,
            snippetRepository = snippetRepo,
            historyManager = ClipboardHistoryManager(historyRepo, ClipboardValidator(), security, clock),
            securityManager = security,
            dispatchers = mainDispatcherRule.dispatchers,
            logger = NoOpCallistoLogger,
        )

        val pasteEvents = mutableListOf<ClipboardPasteRequest>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) {
            manager.pasteEvents.collect { pasteEvents.add(it) }
        }

        val prefs = KeyboardPreferences(clipboardClearOnDisable = true)
        sysClip.currentResult = ClipboardReadResult.Available(
            RawClipboardClip("Hello සිංහල", ClipboardItemType.PLAIN_TEXT),
        )
        manager.onInputViewStarted(inputSessionToken = 10L, isSensitiveField = false, preferences = prefs)
        advanceTimeBy(200L)
        advanceUntilIdle()

        assertTrue(sysClip.observing)
        assertEquals(1, manager.state.value.recentItems.size)

        // Simulate second copy while keyboard is active
        nowMs += 1_000L
        sysClip.simulateCopy("Office address\nColombo 03")
        advanceTimeBy(200L)
        advanceUntilIdle()
        assertEquals(2, manager.state.value.recentItems.size)

        // Save multiline Sinhala snippet and verify debounced search
        snippetRepo.upsert(
            TextSnippet(
                id = 0L,
                title = "Greeting",
                content = "ආයුබෝවන්!\nසුබ දවසක්",
                category = SnippetCategory.SINHALA,
                createdAt = nowMs,
                updatedAt = nowMs,
            ),
        )
        advanceTimeBy(200L)
        advanceUntilIdle()
        assertEquals(1, manager.state.value.snippets.size)

        manager.togglePanel()
        assertTrue(manager.state.value.isPanelOpen)
        manager.toggleSearchMode()
        manager.updateSearchQuery("Colombo")
        advanceTimeBy(200L)
        advanceUntilIdle()
        assertEquals(1, manager.state.value.recentItems.size)
        assertEquals("Office address\nColombo 03", manager.state.value.recentItems.first().content)

        // Paste history item emits paste request with matching session token
        manager.pasteItem(manager.state.value.recentItems.first())
        advanceUntilIdle()
        assertEquals(1, pasteEvents.size)
        assertEquals(10L, pasteEvents.first().inputSessionToken)
        assertFalse(manager.state.value.isPanelOpen)

        // Paste snippet preserves multiline Sinhala and increments usage
        manager.pasteSnippet(manager.state.value.snippets.first())
        advanceUntilIdle()
        assertEquals(2, pasteEvents.size)
        assertEquals("ආයුබෝවන්!\nසුබ දවසක්", pasteEvents.last().text)
        assertEquals(1, manager.state.value.snippets.first().usageCount)

        // Sensitive field stops observing and blocks paste
        manager.onInputViewStarted(inputSessionToken = 11L, isSensitiveField = true, preferences = prefs)
        advanceTimeBy(200L)
        advanceUntilIdle()
        assertFalse(sysClip.observing)
        manager.togglePanel()
        assertFalse(manager.state.value.isPanelOpen)

        // Disabling history with clipboardClearOnDisable wipes entries
        manager.onPreferencesChanged(prefs.copy(clipboardHistoryEnabled = false))
        advanceTimeBy(200L)
        advanceUntilIdle()
        assertTrue(manager.state.value.recentItems.isEmpty())

        manager.onInputViewFinished()
        assertFalse(sysClip.observing)
        collectJob.cancel()
        manager.release()
    }
}
