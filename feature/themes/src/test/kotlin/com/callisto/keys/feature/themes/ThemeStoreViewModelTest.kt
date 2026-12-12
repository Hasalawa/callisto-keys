package com.callisto.keys.feature.themes

import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.testing.FakeKeyboardPreferencesRepository
import com.callisto.keys.core.testing.MainDispatcherRule
import com.callisto.keys.domain.usecase.ObserveKeyboardPreferencesUseCase
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeStoreViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeClock(var now: Long = 10_000L) : TimeProvider {
        override fun elapsedRealtimeMillis(): Long = now
    }

    @Test
    fun `loads all built-in themes filters by category or search applies duplicates and deletes custom themes`() = runTest {
        val repo = InMemoryThemeRepository()
        val manager = ThemeManager(repo, FakeClock())
        val prefsRepo = FakeKeyboardPreferencesRepository()

        val viewModel = ThemeStoreViewModel(
            themeManager = manager,
            observeKeyboardPreferences = ObserveKeyboardPreferencesUseCase(prefsRepo),
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.allThemes.size >= 10)
        assertEquals(BuiltInThemes.DEFAULT_THEME_ID, viewModel.uiState.value.activeThemeId)

        viewModel.onCategorySelected(ThemeFilterCategory.LIGHT)
        assertTrue(viewModel.uiState.value.filteredBuiltInThemes.any { it.id == BuiltInThemes.MinimalLight.id })

        viewModel.onSearchQueryChanged("Aurora")
        viewModel.onCategorySelected(ThemeFilterCategory.ALL)
        assertEquals(1, viewModel.uiState.value.filteredBuiltInThemes.size)

        viewModel.onApplyTheme(BuiltInThemes.Aurora.id)
        advanceUntilIdle()
        assertEquals(BuiltInThemes.Aurora.id, viewModel.uiState.value.activeThemeId)

        viewModel.onDuplicateTheme(BuiltInThemes.Aurora)
        advanceUntilIdle()
        val customId = viewModel.uiState.value.allThemes.first { it.isCustom }.id
        viewModel.onDeleteCustomTheme(customId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allThemes.none { it.id == customId })

        viewModel.onRestoreBuiltInDefault()
        advanceUntilIdle()
        assertEquals(BuiltInThemes.DEFAULT_THEME_ID, viewModel.uiState.value.activeThemeId)
    }
}
