package com.callisto.keys.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SinhalaDictionaryEntity::class,
        DictionaryMetadataEntity::class,
        CustomThemeEntity::class,
        PersonalDictionaryEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class CallistoDatabase : RoomDatabase() {
    abstract fun sinhalaDictionaryDao(): SinhalaDictionaryDao
    abstract fun customThemeDao(): CustomThemeDao
    abstract fun personalDictionaryDao(): PersonalDictionaryDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_themes` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `keyboardBackground` INTEGER NOT NULL,
                        `keyBackground` INTEGER NOT NULL,
                        `keyBackgroundPressed` INTEGER NOT NULL,
                        `keyTextColor` INTEGER NOT NULL,
                        `secondaryTextColor` INTEGER NOT NULL,
                        `accentColor` INTEGER NOT NULL,
                        `specialKeyBackground` INTEGER NOT NULL,
                        `specialKeyTextColor` INTEGER NOT NULL,
                        `borderColor` INTEGER NOT NULL,
                        `keyCornerRadius` REAL NOT NULL,
                        `keySpacing` REAL NOT NULL,
                        `keyboardOpacity` REAL NOT NULL,
                        `keyElevation` REAL NOT NULL,
                        `fontScale` REAL NOT NULL,
                        `isLightTheme` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `backgroundType` TEXT NOT NULL,
                        `gradientStartArgb` INTEGER NOT NULL,
                        `gradientEndArgb` INTEGER NOT NULL,
                        `patternType` TEXT NOT NULL,
                        `imagePath` TEXT,
                        `overlayAlpha` REAL NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personal_dictionary` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `word` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `normalizedWord` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `isUserApproved` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_dictionary_normalizedWord_language` ON `personal_dictionary` (`normalizedWord`, `language`)",
                )
            }
        }
    }
}
