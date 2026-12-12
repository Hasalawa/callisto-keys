package com.callisto.keys.keyboard.theme.manager

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.model.ThemeCategory
import com.callisto.keys.keyboard.theme.model.ThemeContrastReport
import com.callisto.keys.keyboard.theme.model.ThemeContrastValidator
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Coordinates validation, contrast protection, built-in immutability, duplication,
 * and lifecycle-safe mutations across [ThemeRepository].
 */
@Singleton
class ThemeManager @Inject constructor(
    private val repository: ThemeRepository,
    private val timeProvider: TimeProvider,
) {
    val allThemes: Flow<List<KeyboardTheme>> = repository.observeAllThemes()
    val customThemes: Flow<List<KeyboardTheme>> = repository.observeCustomThemes()
    val activeTheme: Flow<KeyboardTheme> = repository.observeActiveTheme()

    fun evaluateContrast(theme: KeyboardTheme): ThemeContrastReport =
        ThemeContrastValidator.evaluate(theme)

    suspend fun selectTheme(themeId: String): AppResult<Unit> =
        repository.selectTheme(themeId)

    /**
     * Validates and persists a custom theme. Never overwrites built-in themes; if [theme.id]
     * matches a built-in theme, a fresh custom clone ID is generated automatically.
     */
    suspend fun saveCustomTheme(
        theme: KeyboardTheme,
        requireStrictContrast: Boolean = true,
    ): AppResult<KeyboardTheme> {
        val now = timeProvider.elapsedRealtimeMillis()
        val safeId = if (BuiltInThemes.isBuiltIn(theme.id) || theme.id.isBlank()) {
            "custom_${now}"
        } else {
            theme.id.trim()
        }

        val normalized = theme.copy(
            id = safeId,
            name = theme.name.trim(),
            category = ThemeCategory.CUSTOM,
            isCustom = true,
            createdAt = if (theme.createdAt > 0L) theme.createdAt else now,
            isLightTheme = ThemeContrastValidator.relativeLuminance(theme.keyBackground) >= 0.45,
        )

        val boundsCheck = normalized.validate()
        if (boundsCheck.isFailure) {
            return AppResult.Failure(
                boundsCheck.exceptionOrNull()?.message ?: "Invalid theme configuration",
                boundsCheck.exceptionOrNull(),
            )
        }

        val contrast = evaluateContrast(normalized)
        if (requireStrictContrast && !contrast.isReadable) {
            return AppResult.Failure(
                contrast.warnings.firstOrNull()
                    ?: "Text contrast is too low for comfortable typing.",
            )
        }

        return repository.saveCustomTheme(normalized)
    }

    suspend fun duplicateTheme(
        source: KeyboardTheme,
        newName: String = "${source.name} Copy",
    ): AppResult<KeyboardTheme> {
        val now = timeProvider.elapsedRealtimeMillis()
        val clone = source.copy(
            id = "custom_${now}_${source.id.take(8)}",
            name = newName.trim().ifEmpty { "Custom Theme" },
            category = ThemeCategory.CUSTOM,
            isCustom = true,
            isPremium = false,
            createdAt = now,
        )
        return repository.saveCustomTheme(clone)
    }

    suspend fun renameCustomTheme(themeId: String, newName: String): AppResult<KeyboardTheme> {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Failure("Theme name cannot be empty")
        }
        val existing = repository.getThemeById(themeId)
            ?: return AppResult.Failure("Theme not found")
        if (!existing.isCustom || BuiltInThemes.isBuiltIn(themeId)) {
            return AppResult.Failure("Built-in themes cannot be renamed directly")
        }
        return repository.saveCustomTheme(existing.copy(name = trimmed))
    }

    suspend fun deleteCustomTheme(themeId: String): AppResult<Unit> =
        repository.deleteCustomTheme(themeId)

    suspend fun restoreDefaults(): AppResult<Unit> =
        repository.restoreBuiltInThemes()

    fun createDraftFrom(base: KeyboardTheme = BuiltInThemes.CallistoMidnight): KeyboardTheme {
        val now = timeProvider.elapsedRealtimeMillis()
        return base.copy(
            id = "custom_$now",
            name = if (base.isCustom) "${base.name} Copy" else "${base.name} Custom",
            category = ThemeCategory.CUSTOM,
            isCustom = true,
            isPremium = false,
            createdAt = now,
        )
    }
}
