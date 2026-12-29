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
        ClipboardItemEntity::class,
        TextSnippetEntity::class,
        EmojiUsageEntity::class,
        GifItemEntity::class,
        StickerUsageEntity::class,
        ImportedStickerEntity::class,
        SuggestionFeedbackEntity::class,
        BehaviorCounterEntity::class,
        AdaptiveRecommendationEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class CallistoDatabase : RoomDatabase() {
    abstract fun sinhalaDictionaryDao(): SinhalaDictionaryDao
    abstract fun customThemeDao(): CustomThemeDao
    abstract fun personalDictionaryDao(): PersonalDictionaryDao
    abstract fun clipboardHistoryDao(): ClipboardHistoryDao
    abstract fun textSnippetDao(): TextSnippetDao
    abstract fun emojiUsageDao(): EmojiUsageDao
    abstract fun gifItemDao(): GifItemDao
    abstract fun stickerUsageDao(): StickerUsageDao
    abstract fun importedStickerDao(): ImportedStickerDao
    abstract fun personalizationDao(): PersonalizationDao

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

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `clipboard_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `contentType` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `source` TEXT,
                        `previewText` TEXT NOT NULL,
                        `isSensitive` INTEGER NOT NULL,
                        `characterCount` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_clipboard_history_contentHash` ON `clipboard_history` (`contentHash`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_clipboard_history_isPinned_updatedAt` ON `clipboard_history` (`isPinned`, `updatedAt`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_clipboard_history_createdAt` ON `clipboard_history` (`createdAt`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `text_snippets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_text_snippets_category_updatedAt` ON `text_snippets` (`category`, `updatedAt`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_text_snippets_title` ON `text_snippets` (`title`)",
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_emoji_usage` (
                        `baseUnicode` TEXT NOT NULL,
                        `lastRenderedUnicode` TEXT NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        PRIMARY KEY(`baseUnicode`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_emoji_usage_lastUsedAt` ON `media_emoji_usage` (`lastUsedAt`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_emoji_usage_isFavorite` ON `media_emoji_usage` (`isFavorite`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_gif_items` (
                        `id` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `contentDescription` TEXT NOT NULL,
                        `previewUrl` TEXT NOT NULL,
                        `mediaUrl` TEXT NOT NULL,
                        `linkUrl` TEXT NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `attributionText` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_gif_items_lastUsedAt` ON `media_gif_items` (`lastUsedAt`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_gif_items_isFavorite` ON `media_gif_items` (`isFavorite`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_sticker_usage` (
                        `stickerId` TEXT NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        PRIMARY KEY(`stickerId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_sticker_usage_lastUsedAt` ON `media_sticker_usage` (`lastUsedAt`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_sticker_usage_isFavorite` ON `media_sticker_usage` (`isFavorite`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_imported_stickers` (
                        `id` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `localFilePath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_imported_stickers_createdAt` ON `media_imported_stickers` (`createdAt`)",
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personalization_suggestion_feedback` (
                        `normalizedCandidate` TEXT NOT NULL,
                        `languageTag` TEXT NOT NULL,
                        `acceptedCount` INTEGER NOT NULL,
                        `rejectedCount` INTEGER NOT NULL,
                        `correctionCount` INTEGER NOT NULL,
                        `swipeAcceptedCount` INTEGER NOT NULL,
                        `lastUpdatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`normalizedCandidate`, `languageTag`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_personalization_suggestion_feedback_lastUpdatedAt` ON `personalization_suggestion_feedback` (`lastUpdatedAt`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personalization_behavior_counters` (
                        `bucket` TEXT NOT NULL,
                        `metricKey` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastUpdatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`bucket`, `metricKey`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_personalization_behavior_counters_bucket` ON `personalization_behavior_counters` (`bucket`)",
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personalization_recommendations` (
                        `id` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `previousValue` TEXT,
                        `suggestedValue` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_personalization_recommendations_status` ON `personalization_recommendations` (`status`)",
                )
            }
        }
    }
}
