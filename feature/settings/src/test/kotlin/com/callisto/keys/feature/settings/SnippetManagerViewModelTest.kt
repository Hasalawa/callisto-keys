package com.callisto.keys.feature.settings

import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import com.callisto.keys.core.clipboard.history.ClipboardHistoryManager
import com.callisto.keys.core.clipboard.manager.CallistoClipboardManager
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.clipboard.repository.InMemoryClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.InMemoryTextSnippetRepository
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SnippetManagerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `creates edits filters searches copies and deletes multiline Sinhala and English snippets`() = runTest {
        var nowMs = 10_000L
        val clock = ClipboardClock { nowMs }
        val snippetRepo = InMemoryTextSnippetRepository()
        val historyRepo = InMemoryClipboardHistoryRepository()
        val security = ClipboardSecurityManager()
        val copied = mutableListOf<String>()
        val sysClip = object : SystemClipboardDataSource {
            override fun readPrimaryClip() = ClipboardReadResult.Empty
            override fun writePlainText(label: String, text: String): Boolean {
                copied.add(text)
                return true
            }
            override fun startObserving(onClipChanged: () -> Unit) = Unit
            override fun stopObserving() = Unit
        }
        val clipManager = CallistoClipboardManager(
            systemClipboard = sysClip,
            historyRepository = historyRepo,
            snippetRepository = snippetRepo,
            historyManager = ClipboardHistoryManager(historyRepo, ClipboardValidator(), security, clock),
            securityManager = security,
            dispatchers = mainDispatcherRule.dispatchers,
            logger = NoOpCallistoLogger,
        )
        val viewModel = SnippetManagerViewModel(snippetRepo, clipManager, clock)
        advanceUntilIdle()

        // Validation error on empty fields
        viewModel.onSaveSnippet()
        assertNotNull(viewModel.uiState.value.errorMessage)

        // Create multiline Sinhala snippet
        viewModel.onTitleChanged("Office Address")
        viewModel.onContentChanged("Callisto Tech\nකොළඹ 03")
        viewModel.onCategoryInputSelected(SnippetCategory.SINHALA)
        viewModel.onFavoriteInputToggled(true)
        viewModel.onSaveSnippet()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.snippets.size)
        val created = viewModel.uiState.value.snippets.first()
        assertEquals("Callisto Tech\nකොළඹ 03", created.content)
        assertTrue(created.isFavorite)

        // Edit snippet
        nowMs += 1_000L
        viewModel.onStartEdit(created)
        viewModel.onTitleChanged("Colombo HQ")
        viewModel.onSaveSnippet()
        advanceUntilIdle()
        assertEquals("Colombo HQ", viewModel.uiState.value.snippets.first().title)

        // Search in Sinhala & copy
        viewModel.onSearchQueryChanged("කොළඹ")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.snippets.size)
        viewModel.onCopySnippet(viewModel.uiState.value.snippets.first())
        assertEquals(listOf("Callisto Tech\nකොළඹ 03"), copied)

        // Delete snippet
        viewModel.onDeleteSnippet(created.id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.snippets.isEmpty())

        clipManager.release()
    }
}
