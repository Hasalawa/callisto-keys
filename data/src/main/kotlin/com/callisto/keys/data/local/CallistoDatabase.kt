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
    ],
    version = 2,
    exportSchema = false,
)
abstract class CallistoDatabase : RoomDatabase() {
    abstract fun sinhalaDictionaryDao(): SinhalaDictionaryDao
    abstract fun customThemeDao(): CustomThemeDao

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
    }
}
