package com.callisto.keys.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import com.callisto.keys.keyboard.theme.model.KeyboardTheme
import com.callisto.keys.keyboard.theme.model.ThemeBackgroundConfig
import com.callisto.keys.keyboard.theme.model.ThemeCategory
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String,
    val keyboardBackground: Int,
    val keyBackground: Int,
    val keyBackgroundPressed: Int,
    val keyTextColor: Int,
    val secondaryTextColor: Int,
    val accentColor: Int,
    val specialKeyBackground: Int,
    val specialKeyTextColor: Int,
    val borderColor: Int,
    val keyCornerRadius: Float,
    val keySpacing: Float,
    val keyboardOpacity: Float,
    val keyElevation: Float,
    val fontScale: Float,
    val isLightTheme: Boolean,
    val createdAt: Long,
    val backgroundType: String,
    val gradientStartArgb: Int,
    val gradientEndArgb: Int,
    val patternType: String,
    val imagePath: String?,
    val overlayAlpha: Float,
) {
    fun toDomainModel(): KeyboardTheme = KeyboardTheme(
        id = id,
        name = name,
        description = description,
        category = ThemeCategory.CUSTOM,
        keyboardBackground = keyboardBackground,
        keyBackground = keyBackground,
        keyBackgroundPressed = keyBackgroundPressed,
        keyTextColor = keyTextColor,
        secondaryTextColor = secondaryTextColor,
        accentColor = accentColor,
        specialKeyBackground = specialKeyBackground,
        specialKeyTextColor = specialKeyTextColor,
        borderColor = borderColor,
        keyCornerRadius = keyCornerRadius.coerceIn(0f, 20f),
        keySpacing = keySpacing.coerceIn(2f, 12f),
        keyboardOpacity = keyboardOpacity.coerceIn(0.55f, 1.0f),
        keyElevation = keyElevation.coerceIn(0f, 8f),
        fontScale = fontScale.coerceIn(0.80f, 1.35f),
        isPremium = false,
        isCustom = true,
        createdAt = createdAt,
        isLightTheme = isLightTheme,
        backgroundConfig = ThemeBackgroundConfig(
            type = BackgroundStyleType.fromName(backgroundType),
            gradientStartArgb = gradientStartArgb,
            gradientEndArgb = gradientEndArgb,
            patternType = BackgroundPatternType.fromName(patternType),
            imagePath = imagePath,
            overlayAlpha = overlayAlpha.coerceIn(0.10f, 0.90f),
        ),
    )

    companion object {
        fun fromDomainModel(theme: KeyboardTheme): CustomThemeEntity = CustomThemeEntity(
            id = theme.id,
            name = theme.name,
            description = theme.description,
            keyboardBackground = theme.keyboardBackground,
            keyBackground = theme.keyBackground,
            keyBackgroundPressed = theme.keyBackgroundPressed,
            keyTextColor = theme.keyTextColor,
            secondaryTextColor = theme.secondaryTextColor,
            accentColor = theme.accentColor,
            specialKeyBackground = theme.specialKeyBackground,
            specialKeyTextColor = theme.specialKeyTextColor,
            borderColor = theme.borderColor,
            keyCornerRadius = theme.keyCornerRadius,
            keySpacing = theme.keySpacing,
            keyboardOpacity = theme.keyboardOpacity,
            keyElevation = theme.keyElevation,
            fontScale = theme.fontScale,
            isLightTheme = theme.isLightTheme,
            createdAt = theme.createdAt,
            backgroundType = theme.backgroundConfig.type.name,
            gradientStartArgb = theme.backgroundConfig.gradientStartArgb,
            gradientEndArgb = theme.backgroundConfig.gradientEndArgb,
            patternType = theme.backgroundConfig.patternType.name,
            imagePath = theme.backgroundConfig.imagePath,
            overlayAlpha = theme.backgroundConfig.overlayAlpha,
        )
    }
}

@Dao
interface CustomThemeDao {

    @Query("SELECT * FROM custom_themes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomThemeEntity>>

    @Query("SELECT * FROM custom_themes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomThemeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomThemeEntity)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_themes")
    suspend fun deleteAll()
}
