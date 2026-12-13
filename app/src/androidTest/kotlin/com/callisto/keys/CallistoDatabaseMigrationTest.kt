package com.callisto.keys

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import android.os.PersistableBundle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import com.callisto.keys.core.clipboard.datasource.AndroidClipboardDataSource
import com.callisto.keys.core.clipboard.datasource.ClipboardReadResult
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.model.SnippetCategory
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.data.local.CallistoDatabase
import com.callisto.keys.data.local.ClipboardItemEntity
import com.callisto.keys.data.local.TextSnippetEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CallistoDatabaseMigrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    private lateinit var context: Context
    private val dbName = "callisto_migration_v3_to_v4_test.db"

    @Before
    fun setUp() {
        hiltRule.inject()
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration3To4PreservesExistingDataAndEnablesClipboardAndSnippetDaos() = runBlocking {
        // 1. Seed a real v3 SQLite database using the exact v1-v3 schema
        val v3Helper = object : SQLiteOpenHelper(context, dbName, null, 3) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sinhala_dictionary` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `latinInput` TEXT NOT NULL,
                        `sinhalaWord` TEXT NOT NULL,
                        `frequency` INTEGER NOT NULL,
                        `language` TEXT NOT NULL,
                        `isVerified` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sinhala_dictionary_latinInput` ON `sinhala_dictionary` (`latinInput`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sinhala_dictionary_sinhalaWord` ON `sinhala_dictionary` (`sinhalaWord`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sinhala_dictionary_latinInput_sinhalaWord` ON `sinhala_dictionary` (`latinInput`, `sinhalaWord`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dictionary_metadata` (
                        `id` INTEGER NOT NULL,
                        `version` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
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
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_dictionary_normalizedWord_language` ON `personal_dictionary` (`normalizedWord`, `language`)")
                db.execSQL(
                    "INSERT INTO `personal_dictionary` (`word`, `language`, `normalizedWord`, `createdAt`, `usageCount`, `isUserApproved`) VALUES ('CallistoSeed', 'en', 'callistoseed', 1000, 3, 1)",
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v3Helper.writableDatabase.close()

        // 2. Re-open with Room v4 and MIGRATION_3_4 (will throw if Room schema validation mismatches!)
        val db = Room.databaseBuilder(context, CallistoDatabase::class.java, dbName)
            .addMigrations(
                CallistoDatabase.MIGRATION_1_2,
                CallistoDatabase.MIGRATION_2_3,
                CallistoDatabase.MIGRATION_3_4,
            )
            .build()

        try {
            val preservedWords = db.personalDictionaryDao().getAll()
            assertEquals(1, preservedWords.size)
            assertEquals("CallistoSeed", preservedWords.first().word)

            val clipDao = db.clipboardHistoryDao()
            val snippetDao = db.textSnippetDao()

            val insertedClipId = clipDao.insert(
                ClipboardItemEntity(
                    content = "මම අද office යනවා 🚀",
                    contentType = ClipboardItemType.PLAIN_TEXT.name,
                    category = ClipboardCategory.GENERAL.name,
                    createdAt = 2_000L,
                    updatedAt = 2_000L,
                    isPinned = true,
                    isFavorite = false,
                    contentHash = "hash_sinhala_1",
                    source = "test",
                    previewText = "මම අද office යනවා 🚀",
                    isSensitive = false,
                    characterCount = 19,
                ),
            )
            clipDao.insert(
                ClipboardItemEntity(
                    content = "Old unpinned draft",
                    contentType = ClipboardItemType.PLAIN_TEXT.name,
                    category = ClipboardCategory.GENERAL.name,
                    createdAt = 1_000L,
                    updatedAt = 1_000L,
                    isPinned = false,
                    isFavorite = false,
                    contentHash = "hash_old_1",
                    source = "test",
                    previewText = "Old unpinned draft",
                    isSensitive = false,
                    characterCount = 18,
                ),
            )

            assertTrue(insertedClipId > 0L)
            assertEquals(1, clipDao.search("office", 20).first().size)
            assertEquals(1, clipDao.search("යනවා", 20).first().size)

            // Prune expired keeps pinned item intact
            clipDao.pruneExpired(cutoffTimestamp = 1_500L)
            val remaining = clipDao.observeRecentPinnedFirst(20).first()
            assertEquals(1, remaining.size)
            assertEquals("මම අද office යනවා 🚀", remaining.first().content)

            // Snippets DAO CRUD & multiline Sinhala
            val snippetId = snippetDao.upsert(
                TextSnippetEntity(
                    title = "Greeting",
                    content = "ආයුබෝවන්!\nCallisto Keys",
                    category = SnippetCategory.SINHALA.name,
                    createdAt = 3_000L,
                    updatedAt = 3_000L,
                    usageCount = 0,
                    isFavorite = true,
                ),
            )
            assertTrue(snippetId > 0L)
            snippetDao.incrementUsage(snippetId, 3_500L)
            val snippets = snippetDao.searchAll("ආයුබෝවන්").first()
            assertEquals(1, snippets.size)
            assertEquals(1, snippets.first().usageCount)
            assertTrue(snippets.first().content.contains("\n"))
        } finally {
            db.close()
        }
    }

    @Test
    fun androidClipboardDataSourceReadsPlainTextAndRespectsExtraIsSensitive() {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val dataSource = AndroidClipboardDataSource(context, NoOpCallistoLogger)

        // Write Sinhala + Emoji plain text via OS ClipboardManager
        assertTrue(dataSource.writePlainText("CallistoTest", "ආයුබෝවන් 👋"))
        val plainRes = dataSource.readPrimaryClip()
        assertTrue("Expected Available clip but got $plainRes", plainRes is ClipboardReadResult.Available)
        val available = plainRes as ClipboardReadResult.Available
        assertEquals("ආයුබෝවන් 👋", available.clip.text)
        assertFalse(available.clip.isSensitiveMetadata)

        // Write sensitive clip using Android's EXTRA_IS_SENSITIVE flag
        val sensitiveClip = ClipData.newPlainText("OTP", "948201").apply {
            val flagKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ClipDescription.EXTRA_IS_SENSITIVE
            } else {
                "android.content.extra.IS_SENSITIVE"
            }
            description.extras = PersistableBundle().apply { putBoolean(flagKey, true) }
        }
        manager.setPrimaryClip(sensitiveClip)
        val sensitiveRes = dataSource.readPrimaryClip()
        assertTrue(sensitiveRes is ClipboardReadResult.Available)
        assertTrue((sensitiveRes as ClipboardReadResult.Available).clip.isSensitiveMetadata)
    }
}
