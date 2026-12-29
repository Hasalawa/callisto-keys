package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.repository.InMemoryClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.InMemoryTextSnippetRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.model.KeyboardPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClipboardLifecycleAndIncognitoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeClipboardSource : SystemClipboardDataSource {
        var result: ClipboardReadResult = ClipboardReadResult.Empty
        var observing: Boolean = false
        override fun readPrimaryClip(): ClipboardReadResult = result
        override fun writePlainText(label: String, text: String): Boolean = true
        override fun startObserving(onClipChanged: () -> Unit) { observing = true }
        override fun stopObserving() { observing = false }
    }

    @Test
    fun onServiceDestroyed_stops_observer_without_killing_singleton_scope_and_incognito_blocks_capture() =
        runTest(mainDispatcherRule.testDispatcher) {
            val sysClip = FakeClipboardSource()
            val historyRepo = InMemoryClipboardHistoryRepository()
            val security = ClipboardSecurityManager()
            val manager = CallistoClipboardManager(
                systemClipboard = sysClip,
                historyRepository = historyRepo,
                snippetRepository = InMemoryTextSnippetRepository(),
                historyManager = ClipboardHistoryManager(historyRepo, ClipboardValidator(), security, ClipboardClock { 1_000L }),
                securityManager = security,
                dispatchers = mainDispatcherRule.dispatchers,
                logger = NoOpCallistoLogger,
            )

            // Simulate IME service destroy/recreate cycle
            sysClip.observing = true
            manager.onServiceDestroyed()
            assertFalse(sysClip.observing)

            // Incognito field: auto capture must be suppressed & observer stopped
            sysClip.result = ClipboardReadResult.Available(RawClipboardClip("secret note", ClipboardItemType.PLAIN_TEXT))
            manager.onInputViewStarted(
                inputSessionToken = 2L,
                isSensitiveField = false,
                preferences = KeyboardPreferences(),
                noPersonalizedLearning = true,
            )
            advanceTimeBy(200L)
            advanceUntilIdle()
            assertFalse(sysClip.observing)
            assertTrue(manager.state.value.recentItems.isEmpty())

            // Recreated normal session: singleton scope MUST still process capture & emit history
            sysClip.result = ClipboardReadResult.Available(RawClipboardClip("hello world", ClipboardItemType.PLAIN_TEXT))
            manager.onInputViewStarted(
                inputSessionToken = 3L,
                isSensitiveField = false,
                preferences = KeyboardPreferences(),
                noPersonalizedLearning = false,
            )
            advanceTimeBy(200L)
            advanceUntilIdle()
            assertTrue(sysClip.observing)
            assertEquals(1, manager.state.value.recentItems.size)
            assertEquals("hello world", manager.state.value.recentItems.first().content)

            manager.release()
        }
}
