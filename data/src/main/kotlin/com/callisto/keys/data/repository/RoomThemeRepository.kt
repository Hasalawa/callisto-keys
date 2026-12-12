package com.callisto.keys.data.repository

import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.data.local.CustomThemeDao
import com.callisto.keys.data.local.CustomThemeEntity
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import com.callisto.keys.keyboard.theme.model.BuiltInThemes
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val TAG = "RoomThemeRepo"

/**
 * Combines built-in themes with Room-persisted user themes and DataStore selection state.
 * Protects against corrupted theme rows by falling back safely to [BuiltInThemes.CallistoMidnight].
 */
@Singleton
class RoomThemeRepository @Inject constructor(
    private val customThemeDao: CustomThemeDao,
    private val preferencesRepository: KeyboardPreferencesRepository,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : ThemeRepository {

    override fun observeCustomThemes(): Flow<List<KeyboardTheme>> =
        customThemeDao.observeAll()
            .catch { error ->
                logger.warn(TAG, "Failed reading custom themes; emitting empty list", error)
                emit(emptyList())
            }
            .map { entities ->
                entities.mapNotNull { entity ->
                    runCatching {
                        entity.toDomainModel().validate().getOrThrow()
                    }.getOrNull()
                }
            }

    override fun observeAllThemes(): Flow<List<KeyboardTheme>> =
        observeCustomThemes().map { custom -> BuiltInThemes.all + custom }

    override fun observeActiveTheme(): Flow<KeyboardTheme> =
        combine(preferencesRepository.preferences, observeCustomThemes()) { prefs, customThemes ->
            val targetId = if (prefs.rememberSelectedTheme) {
                prefs.selectedThemeId
            } else {
                BuiltInThemes.DEFAULT_THEME_ID
            }
            val resolved = BuiltInThemes.byId(targetId)
                ?: customThemes.firstOrNull { it.id == targetId }
                ?: BuiltInThemes.CallistoMidnight
            applyUserBackgroundOverride(resolved, prefs.customBackgroundImagePath, prefs.customBackgroundOverlayAlpha)
        }

    override suspend fun getThemeById(id: String): KeyboardTheme? = withContext(dispatchers.io) {
        BuiltInThemes.byId(id) ?: runCatching {
            customThemeDao.getById(id)?.toDomainModel()?.validate()?.getOrNull()
        }.getOrNull()
    }

    override suspend fun selectTheme(themeId: String): AppResult<Unit> {
        val exists = getThemeById(themeId) != null
        if (!exists) {
            return AppResult.Failure("Selected theme '$themeId' could not be found")
        }
        return preferencesRepository.setSelectedThemeId(themeId)
    }

    override suspend fun saveCustomTheme(theme: KeyboardTheme): AppResult<KeyboardTheme> =
        withContext(dispatchers.io) {
            try {
                val safeTheme = theme.copy(isCustom = true)
                customThemeDao.upsert(CustomThemeEntity.fromDomainModel(safeTheme))
                AppResult.Success(safeTheme)
            } catch (t: Throwable) {
                logger.error(TAG, "Failed saving custom theme", t)
                AppResult.Failure("Unable to save custom theme", t)
            }
        }

    override suspend fun deleteCustomTheme(themeId: String): AppResult<Unit> {
        if (BuiltInThemes.isBuiltIn(themeId)) {
            return AppResult.Failure("Built-in themes cannot be deleted")
        }
        return withContext(dispatchers.io) {
            try {
                customThemeDao.deleteById(themeId)
                val prefs = preferencesRepository.preferences.first()
                if (prefs.selectedThemeId == themeId) {
                    preferencesRepository.setSelectedThemeId(BuiltInThemes.DEFAULT_THEME_ID)
                }
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.error(TAG, "Failed deleting custom theme", t)
                AppResult.Failure("Unable to delete custom theme", t)
            }
        }
    }

    override suspend fun restoreBuiltInThemes(): AppResult<Unit> {
        return preferencesRepository.setSelectedThemeId(BuiltInThemes.DEFAULT_THEME_ID)
    }

    private fun applyUserBackgroundOverride(
        theme: KeyboardTheme,
        globalImagePath: String?,
        globalOverlayAlpha: Float,
    ): KeyboardTheme {
        if (!theme.backgroundConfig.imagePath.isNullOrBlank()) {
            return theme
        }
        if (globalImagePath.isNullOrBlank()) {
            return theme
        }
        return theme.copy(
            backgroundConfig = theme.backgroundConfig.copy(
                type = com.callisto.keys.keyboard.theme.model.BackgroundStyleType.IMAGE,
                imagePath = globalImagePath,
                overlayAlpha = globalOverlayAlpha,
            ),
        )
    }
}
