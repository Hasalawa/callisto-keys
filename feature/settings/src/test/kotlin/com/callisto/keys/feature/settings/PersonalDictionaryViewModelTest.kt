package com.callisto.keys.feature.settings

import com.callisto.keys.core.ai.repository.InMemoryPersonalDictionaryRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PersonalDictionaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `adds searches prevents blank input and deletes personal dictionary words`() = runTest {
        val repository = InMemoryPersonalDictionaryRepository()
        val viewModel = PersonalDictionaryViewModel(repository)
        advanceUntilIdle()

        // Blank word shows validation error
        viewModel.onAddWord()
        assertNotNull(viewModel.uiState.value.errorMessage)

        // Add English custom word
        viewModel.onNewWordChanged("CallistoKeys")
        viewModel.onLanguageSelected("en")
        viewModel.onAddWord()
        advanceUntilIdle()

        // Add Sinhala custom word
        viewModel.onNewWordChanged("කැලිස්ටෝ")
        viewModel.onLanguageSelected("si")
        viewModel.onAddWord()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.entries.size)
        assertEquals("", viewModel.uiState.value.newWordInput)
        assertNull(viewModel.uiState.value.errorMessage)

        // Search filters down cleanly
        viewModel.onSearchQueryChanged("callisto")
        assertEquals(1, viewModel.uiState.value.filteredEntries.size)
        assertEquals("CallistoKeys", viewModel.uiState.value.filteredEntries.first().word)

        // Clear search & delete entry
        viewModel.onSearchQueryChanged("")
        val idToRemove = viewModel.uiState.value.entries.first { it.normalizedWord == "callistokeys" }.id
        viewModel.onRemoveWord(idToRemove)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.entries.size)
        assertTrue(viewModel.uiState.value.entries.none { it.id == idToRemove })

        // Edit existing Sinhala entry
        val sinhalaEntry = viewModel.uiState.value.entries.first()
        viewModel.onStartEdit(sinhalaEntry)
        viewModel.onEditWordChanged("කැලිස්ටෝව")
        viewModel.onSaveEdit()
        advanceUntilIdle()
        assertEquals("කැලිස්ටෝව", viewModel.uiState.value.entries.first().word)

        // Export and import portable TSV
        val exported = viewModel.exportToPortableText()
        assertTrue(exported.contains("si\tකැලිස්ටෝව"))
        viewModel.onImportFromText("en\tKotlintest\nsi\tආයුබෝවන්")
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.entries.size)

        // Clear all with confirmation
        viewModel.onRequestClearAll()
        assertTrue(viewModel.uiState.value.showClearConfirmation)
        viewModel.onClearAllConfirmed()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.entries.isEmpty())
    }
}
