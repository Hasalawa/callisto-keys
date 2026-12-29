package com.callisto.keys.data.local

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import java.io.File

private const val TAG = "CallistoDbRecovery"

/**
 * Wraps [FrameworkSQLiteOpenHelperFactory] so a corrupted `callisto_keys.db` deletes and
 * recreates itself instead of crash-looping the Android IME service.
 *
 * Logs metadata only (never SQL queries, row contents, or user text).
 */
class CorruptionRecoveringOpenHelperFactory(
    private val logger: CallistoLogger,
    private val startupMetrics: KeyboardStartupMetrics,
    private val delegate: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
) : SupportSQLiteOpenHelper.Factory {

    override fun create(
        configuration: SupportSQLiteOpenHelper.Configuration,
    ): SupportSQLiteOpenHelper {
        val originalCallback = configuration.callback
        val recoveringCallback = object : SupportSQLiteOpenHelper.Callback(originalCallback.version) {
            override fun onCreate(db: SupportSQLiteDatabase) = originalCallback.onCreate(db)

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                originalCallback.onUpgrade(db, oldVersion, newVersion)

            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                originalCallback.onDowngrade(db, oldVersion, newVersion)

            override fun onOpen(db: SupportSQLiteDatabase) = originalCallback.onOpen(db)

            override fun onConfigure(db: SupportSQLiteDatabase) = originalCallback.onConfigure(db)

            override fun onCorruption(db: SupportSQLiteDatabase) {
                startupMetrics.recordDbRecovery()
                logger.error(TAG, "Detected corrupted SQLite database; deleting to recover cleanly", null)
                recoverCorruptedDatabase(db, logger)
            }
        }
        val wrappedConfig = SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
            .name(configuration.name)
            .callback(recoveringCallback)
            .noBackupDirectory(configuration.useNoBackupDirectory)
            .allowDataLossOnRecovery(true)
            .build()
        return delegate.create(wrappedConfig)
    }

    companion object {
        fun recoverCorruptedDatabase(db: SupportSQLiteDatabase, logger: CallistoLogger) {
            val dbPath = db.path
            runCatching { db.close() }
                .onFailure { logger.warn(TAG, "Error closing corrupted database handle", it) }
            if (!dbPath.isNullOrBlank() && dbPath != ":memory:") {
                deleteDatabaseFile(dbPath, logger)
            }
        }

        fun deleteDatabaseFile(dbPath: String, logger: CallistoLogger): Boolean {
            val file = File(dbPath)
            return runCatching {
                SQLiteDatabase.deleteDatabase(file)
            }.onFailure {
                logger.warn(TAG, "Failed deleting corrupted database file", it)
            }.getOrDefault(false)
        }
    }
}
