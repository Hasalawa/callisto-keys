package com.callisto.keys.keyboard.theme.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Repository managing built-in themes, custom themes, and reactive active-theme selection.
 */
interface ThemeRepository {
    fun observeAllThemes(): Flow<List<KeyboardTheme>>
    fun observeCustomThemes(): Flow<List<KeyboardTheme>>
    fun observeActiveTheme(): Flow<KeyboardTheme>

    suspend fun getThemeById(id: String): KeyboardTheme?
    suspend fun selectTheme(themeId: String): AppResult<Unit>
    suspend fun saveCustomTheme(theme: KeyboardTheme): AppResult<KeyboardTheme>
    suspend fun deleteCustomTheme(themeId: String): AppResult<Unit>
    suspend fun restoreBuiltInThemes(): AppResult<Unit>
}

/**
 * Pure-Kotlin in-memory [ThemeRepository] suitable for JVM unit testing.
 */
class InMemoryThemeRepository(
    initialCustomThemes: List<KeyboardTheme> = emptyList(),
    initialSelectedThemeId: String = BuiltInThemes.DEFAULT_THEME_ID,
) : ThemeRepository {

    private val customThemesFlow = MutableStateFlow(initialCustomThemes)
    private val selectedIdFlow = MutableStateFlow(initialSelectedThemeId)

    override fun observeAllThemes(): Flow<List<KeyboardTheme>> =
        customThemesFlow.map { custom -> BuiltInThemes.all + custom }

    override fun observeCustomThemes(): Flow<List<KeyboardTheme>> = customThemesFlow

    override fun observeActiveTheme(): Flow<KeyboardTheme> =
        combine(selectedIdFlow, customThemesFlow) { selectedId, custom ->
            BuiltInThemes.byId(selectedId)
                ?: custom.firstOrNull { it.id == selectedId }
                ?: BuiltInThemes.CallistoMidnight
        }

    override suspend fun getThemeById(id: String): KeyboardTheme? =
        BuiltInThemes.byId(id) ?: customThemesFlow.value.firstOrNull { it.id == id }

    override suspend fun selectTheme(themeId: String): AppResult<Unit> {
        val exists = getThemeById(themeId) != null
        if (!exists) {
            return AppResult.Failure("Theme '$themeId' does not exist")
        }
        selectedIdFlow.value = themeId
        return AppResult.Success(Unit)
    }

    override suspend fun saveCustomTheme(theme: KeyboardTheme): AppResult<KeyboardTheme> {
        val normalized = theme.copy(isCustom = true)
        customThemesFlow.update { current ->
            current.filterNot { it.id == normalized.id } + normalized
        }
        return AppResult.Success(normalized)
    }

    override suspend fun deleteCustomTheme(themeId: String): AppResult<Unit> {
        if (BuiltInThemes.isBuiltIn(themeId)) {
            return AppResult.Failure("Built-in themes cannot be deleted")
        }
        customThemesFlow.update { current -> current.filterNot { it.id == themeId } }
        if (selectedIdFlow.value == themeId) {
            selectedIdFlow.value = BuiltInThemes.DEFAULT_THEME_ID
        }
        return AppResult.Success(Unit)
    }

    override suspend fun restoreBuiltInThemes(): AppResult<Unit> {
        selectedIdFlow.value = BuiltInThemes.DEFAULT_THEME_ID
        return AppResult.Success(Unit)
    }
}
