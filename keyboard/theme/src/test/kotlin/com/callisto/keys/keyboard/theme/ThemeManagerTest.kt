package com.callisto.keys.keyboard.theme

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.keyboard.theme.manager.ThemeManager
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.ThemeCategory
import com.callisto.keys.keyboard.theme.repository.InMemoryThemeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeManagerTest {

    private class FakeClock(var now: Long = 5_000L) : TimeProvider {
        override fun elapsedRealtimeMillis(): Long = now
    }

    @Test
    fun `selecting unknown theme fails and activeTheme falls back safely to Callisto Midnight`() = runTest {
        val repo = InMemoryThemeRepository(initialSelectedThemeId = "corrupt_id")
        val manager = ThemeManager(repo, FakeClock())

        assertEquals(BuiltInThemes.CallistoMidnight.id, manager.activeTheme.first().id)

        val failResult = manager.selectTheme("non_existent")
        assertTrue(failResult is AppResult.Failure)

        val okResult = manager.selectTheme(BuiltInThemes.MinimalLight.id)
        assertTrue(okResult is AppResult.Success)
        assertEquals(BuiltInThemes.MinimalLight.id, manager.activeTheme.first().id)
    }

    @Test
    fun `saving draft from built-in creates custom theme without overwriting built-in`() = runTest {
        val repo = InMemoryThemeRepository()
        val manager = ThemeManager(repo, FakeClock(10_000L))

        val builtInEditAttempt = BuiltInThemes.CallistoMidnight.copy(name = "Edited BuiltIn")
        val saved = manager.saveCustomTheme(builtInEditAttempt)
        assertTrue(saved is AppResult.Success)
        val created = (saved as AppResult.Success).value

        assertTrue(created.isCustom)
        assertEquals(ThemeCategory.CUSTOM, created.category)
        assertFalse(BuiltInThemes.isBuiltIn(created.id))
        assertEquals("Callisto Midnight", BuiltInThemes.byId("callisto_midnight")?.name)

        manager.selectTheme(created.id)
        assertEquals(created.id, manager.activeTheme.first().id)

        val renamed = manager.renameCustomTheme(created.id, "Midnight Studio")
        assertTrue(renamed is AppResult.Success)
        assertEquals("Midnight Studio", (renamed as AppResult.Success).value.name)

        val duplicated = manager.duplicateTheme(created, "Midnight Studio Copy")
        assertTrue(duplicated is AppResult.Success)
        assertEquals(2, manager.customThemes.first().size)

        val deleteResult = manager.deleteCustomTheme(created.id)
        assertTrue(deleteResult is AppResult.Success)
        // Deleting active custom theme restores default theme cleanly
        assertEquals(BuiltInThemes.DEFAULT_THEME_ID, manager.activeTheme.first().id)
    }

    @Test
    fun `rejects invalid bounds and unreadable low-contrast custom themes`() = runTest {
        val repo = InMemoryThemeRepository()
        val manager = ThemeManager(repo, FakeClock())

        val badContrast = manager.createDraftFrom().copy(
            keyBackground = 0xFF202020.toInt(),
            keyTextColor = 0xFF252525.toInt(),
        )
        assertTrue(manager.saveCustomTheme(badContrast) is AppResult.Failure)

        val badBounds = manager.createDraftFrom().copy(
            keyCornerRadius = 48f,
        )
        assertTrue(manager.saveCustomTheme(badBounds) is AppResult.Failure)
    }

    @Test
    fun `built-in themes cannot be deleted and restoreDefaults resets selection`() = runTest {
        val repo = InMemoryThemeRepository(initialSelectedThemeId = BuiltInThemes.Aurora.id)
        val manager = ThemeManager(repo, FakeClock())

        assertEquals(BuiltInThemes.Aurora.id, manager.activeTheme.first().id)
        assertTrue(manager.deleteCustomTheme(BuiltInThemes.Aurora.id) is AppResult.Failure)

        assertTrue(manager.restoreDefaults() is AppResult.Success)
        assertEquals(BuiltInThemes.DEFAULT_THEME_ID, manager.activeTheme.first().id)
    }
}
