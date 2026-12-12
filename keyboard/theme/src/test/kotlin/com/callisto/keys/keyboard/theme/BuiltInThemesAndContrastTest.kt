package com.callisto.keys.keyboard.theme

import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.ThemeContrastValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInThemesAndContrastTest {

    @Test
    fun `all 10 built-in themes have unique ids pass bounds validation and meet WCAG contrast`() {
        val themes = BuiltInThemes.all
        assertTrue("Expected at least 10 built-in themes", themes.size >= 10)

        val uniqueIds = themes.map { it.id }.toSet()
        assertEquals(themes.size, uniqueIds.size)

        themes.forEach { theme ->
            val validation = theme.validate()
            assertTrue("Validation failed for ${theme.name}: ${validation.exceptionOrNull()}", validation.isSuccess)
            assertFalse("Built-in theme ${theme.name} must not be marked custom", theme.isCustom)

            val contrast = ThemeContrastValidator.evaluate(theme)
            assertTrue(
                "Contrast warnings for ${theme.name}: ${contrast.warnings}",
                contrast.isReadable,
            )
        }

        assertNotNull(BuiltInThemes.byId("callisto_midnight"))
        assertNotNull(BuiltInThemes.byId("minimal_light"))
        assertNotNull(BuiltInThemes.byId("rose_gold"))
        assertNotNull(BuiltInThemes.byId("classic"))
    }
}
