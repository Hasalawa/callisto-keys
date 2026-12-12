package com.callisto.keys.feature.themes

import androidx.lifecycle.SavedStateHandle
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.testing.FakeBackgroundImageImporter
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomThemeStudioViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeClock(var now: Long = 25_000L) : TimeProvider {
        override fun elapsedRealtimeMillis(): Long = now
    }

    @Test
    fun `validates contrast auto-fixes readability imports photo background and saves custom theme`() = runTest {
        val repo = InMemoryThemeRepository()
        val manager = ThemeManager(repo, FakeClock())
        val imageImporter = FakeBackgroundImageImporter()

        val viewModel = CustomThemeStudioViewModel(
            savedStateHandle = SavedStateHandle(mapOf("sourceId" to BuiltInThemes.Obsidian.id)),
            themeRepository = repo,
            themeManager = manager,
            backgroundImageImporter = imageImporter,
        )
        advanceUntilIdle()

        viewModel.onNameChanged("Studio Neon")
        viewModel.onBackgroundStyleChanged(BackgroundStyleType.PATTERN)
        viewModel.onPatternChanged(BackgroundPatternType.DOT_GRID)
        viewModel.onCornerRadiusChanged(12f)
        viewModel.onFontScaleChanged(1.10f)

        // Force unreadable low contrast, verify save blocks cleanly, then auto-fix
        viewModel.onKeyBackgroundColor(0xFF1E222A.toInt())
        viewModel.onKeyTextColor(0xFF22262E.toInt())
        assertFalse(viewModel.uiState.value.contrastReport.isReadable)

        viewModel.onSaveAndApply()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.savedSuccessfully)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.onAutoFixContrast()
        assertTrue(viewModel.uiState.value.contrastReport.isReadable)

        viewModel.onBackgroundPhotoPicked("content://media/picker/12345")
        advanceUntilIdle()
        assertEquals(BackgroundStyleType.IMAGE, viewModel.uiState.value.draft.backgroundConfig.type)

        viewModel.onSaveAndApply()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.savedSuccessfully)

        val savedId = viewModel.uiState.value.draft.id
        assertEquals(savedId, repo.observeActiveTheme().first().id)

        // Delete removes custom theme & cleans up local image file
        viewModel.onDeleteTheme()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.deletedSuccessfully)
        assertEquals(1, imageImporter.deletedPaths.size)
    }
}
