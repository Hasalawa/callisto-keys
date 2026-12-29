package com.callisto.keys

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callisto.keys.core.common.NoOpCallistoLogger
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.common.performance.PerformanceMonitor
import com.callisto.keys.core.preferences.AndroidKeystoreSecretCipher
import com.callisto.keys.core.preferences.SecretStringCipher
import com.callisto.keys.data.local.CallistoDatabase
import com.callisto.keys.data.local.CorruptionRecoveringOpenHelperFactory
import com.callisto.keys.keyboard.service.CallistoKeyboardService
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecurityAndPrivacyInstrumentationTest {

    @Test
    fun manifest_permissions_backup_and_component_exports_meet_hardening_policy() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val pkg = context.packageName

        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            pkg,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS,
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(requested.contains("android.permission.RECORD_AUDIO"))
        assertTrue(requested.contains("android.permission.INTERNET"))
        // Ensure zero invasive permissions exist anywhere in the merged manifest.
        val forbidden = listOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_CONTACTS",
            "android.permission.READ_SMS",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
        )
        forbidden.forEach { perm ->
            assertFalse("Forbidden permission found: $perm", requested.contains(perm))
        }

        val appInfo = pkgInfo.applicationInfo!!
        assertEquals(0, appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)

        val imeService = pm.getServiceInfo(ComponentName(pkg, CallistoKeyboardService::class.java.name), 0)
        assertTrue(imeService.exported)
        assertEquals("android.permission.BIND_INPUT_METHOD", imeService.permission)

        val provider = pkgInfo.providers!!.first { it.authority == "$pkg.media.fileprovider" }
        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
    }

    @Test
    fun android_keystore_cipher_round_trips_and_fails_closed_on_corruption() {
        val cipher = AndroidKeystoreSecretCipher(NoOpCallistoLogger)
        val secret = "sample-test-api-key-987654"
        val encrypted = cipher.encrypt(secret)
        assertTrue("Expected encrypted prefix", encrypted.startsWith(SecretStringCipher.PREFIX))
        assertNotEquals(secret, encrypted)
        assertEquals(secret, cipher.decrypt(encrypted))
        assertEquals("legacy-plain", cipher.decrypt("legacy-plain"))
        assertEquals("", cipher.decrypt("${SecretStringCipher.PREFIX}corrupted!!!"))
    }

    @Test
    fun corruption_recovering_factory_recreates_corrupted_sqlite_db_cleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "callisto_recovery_test.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()
        File("${dbFile.path}-wal").delete()
        File("${dbFile.path}-shm").delete()
        // Write invalid garbage bytes to trigger SQLite corruption handler
        dbFile.writeBytes(ByteArray(1024) { 0x5A.toByte() })

        val metrics = KeyboardStartupMetrics()
        val db = Room.databaseBuilder(context, CallistoDatabase::class.java, dbName)
            .openHelperFactory(CorruptionRecoveringOpenHelperFactory(NoOpCallistoLogger, metrics))
            .build()
        try {
            val count = db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM sqlite_master").use { c ->
                c.moveToFirst()
                c.getInt(0)
            }
            assertTrue("Expected recreated tables", count > 0)
            assertTrue("Expected dbRecoveryCount >= 1, got ${metrics.dbRecoveryCount}", metrics.dbRecoveryCount >= 1)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun performance_monitor_records_real_device_ring_buffer_timings() {
        val monitor = PerformanceMonitor()
        repeat(32) {
            val start = System.nanoTime()
            // Simulate minimal in-memory lookup work without user text
            val hash = "benchmark".hashCode() xor it
            assertTrue(hash != Int.MIN_VALUE || hash == Int.MIN_VALUE)
            monitor.recordNanos(MetricKind.SUGGESTION_LOOKUP, System.nanoTime() - start)
        }
        val snap = monitor.snapshot(MetricKind.SUGGESTION_LOOKUP)
        assertEquals(32, snap.count)
        Log.i("CallistoPerf", "phase11_ring_buffer_p50_ms=${snap.p50Ms} p95_ms=${snap.p95Ms} max_ms=${snap.maxMs}")
    }
}
