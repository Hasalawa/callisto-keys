package com.callisto.keys.core.common

import com.callisto.keys.core.common.performance.CachePolicy
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.common.performance.MetricKind
import com.callisto.keys.core.common.performance.PerformanceMonitor
import com.callisto.keys.core.common.security.SafeDiagnosticLogger
import com.callisto.keys.core.common.security.SecureConfigurationValidator
import com.callisto.keys.core.common.security.SensitiveFieldDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndPerformanceHardeningTest {

    @Test
    fun safe_diagnostic_logger_scrubs_secrets_emails_and_digits() {
        val captured = mutableListOf<String>()
        val logger = SafeDiagnosticLogger(
            object : CallistoLogger {
                override fun debug(tag: String, message: String) { captured += message }
                override fun warn(tag: String, message: String, throwable: Throwable?) { captured += message }
                override fun error(tag: String, message: String, throwable: Throwable?) { captured += message }
            },
        )

        logger.debug("T", "user=alice@example.com key=secret123&token=abc123456 Bearer eyJhbGciOiJIUzI1NiJ9 sk-1234567890abcdef code=123456")
        val msg = captured.single()
        assertFalse(msg.contains("alice@example.com"))
        assertFalse(msg.contains("secret123"))
        assertFalse(msg.contains("abc123456"))
        assertFalse(msg.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(msg.contains("sk-1234567890abcdef"))
        assertFalse(msg.contains("123456"))
        assertTrue(msg.contains("[EMAIL]"))
        assertTrue(msg.contains("[REDACTED]"))
        assertTrue(msg.contains("[REDACTED_KEY]"))
        assertTrue(msg.contains("[NUMBER]"))
    }

    @Test
    fun secure_configuration_validator_blocks_ssrf_ipv6_userinfo_and_traversal() {
        assertTrue(SecureConfigurationValidator.isSafeHttpsUrl("https://api.example.com/v1/gifs"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("http://api.example.com/v1/gifs"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://user:pass@api.example.com/v1"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://localhost/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://foo.internal/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://0.0.0.0/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://127.0.0.1/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://100.64.0.1/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://10.0.0.5/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://172.16.0.1/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://192.168.1.1/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://[::1]/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://[fe80::1]/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://[fc00::1]/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://[fd12::1]/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://[::ffff:127.0.0.1]/api"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://cdn.example.com/%2e%2e/secret"))
        assertFalse(SecureConfigurationValidator.isSafeHttpsUrl("https://cdn.example.com/..\\secret"))

        assertTrue(SecureConfigurationValidator.isSafeIdentifier("greet_01.png"))
        assertFalse(SecureConfigurationValidator.isSafeIdentifier("../evil"))
        assertFalse(SecureConfigurationValidator.isSafeIdentifier("a/b"))
        assertTrue(SecureConfigurationValidator.isAllowedMediaMimeType("image/webp"))
        assertFalse(SecureConfigurationValidator.isAllowedMediaMimeType("text/html"))
    }

    @Test
    fun sensitive_field_detector_identifies_payment_otp_password_and_no_mic() {
        val payment = SensitiveFieldDetector.evaluate(
            isPasswordVariation = false,
            isNumericPassword = false,
            noPersonalizedLearning = false,
            hintText = "Credit Card Number",
        )
        assertTrue(payment.isPaymentField)
        assertTrue(payment.isSensitive)
        assertTrue(payment.isNoPersonalizedLearning)
        assertTrue(payment.isNoMicrophone)

        val otp = SensitiveFieldDetector.evaluate(
            isPasswordVariation = false,
            isNumericPassword = false,
            noPersonalizedLearning = false,
            hintText = "Enter 6-digit OTP",
        )
        assertTrue(otp.isPasswordOrPin)
        assertTrue(otp.isSensitive)

        val noMic = SensitiveFieldDetector.evaluate(
            isPasswordVariation = false,
            isNumericPassword = false,
            noPersonalizedLearning = false,
            privateImeOptions = "com.example.app.noMicrophoneKey",
        )
        assertTrue(noMic.isNoMicrophone)
        assertFalse(noMic.isSensitive)

        val normal = SensitiveFieldDetector.evaluate(
            isPasswordVariation = false,
            isNumericPassword = false,
            noPersonalizedLearning = false,
            hintText = "Search messages",
        )
        assertFalse(normal.isSensitive)
        assertFalse(normal.isNoMicrophone)
    }

    @Test
    fun performance_monitor_and_startup_metrics_track_percentiles_and_recovery() {
        val monitor = PerformanceMonitor()
        for (i in 1..100) {
            monitor.recordMillis(MetricKind.KEY_PRESS, i.toDouble())
        }
        val snap = monitor.snapshot(MetricKind.KEY_PRESS)
        assertEquals(PerformanceMonitor.RING_CAPACITY, snap.count)
        assertEquals(100.0, snap.maxMs, 0.001)
        assertTrue(snap.p95Ms >= snap.p50Ms)

        val startup = KeyboardStartupMetrics()
        startup.recordServiceCreate(12L)
        startup.recordInputViewCreate(24L)
        startup.recordFirstRender(40L)
        startup.recordFirstRender(99L) // first-only compareAndSet
        startup.recordDbRecovery()
        val s = startup.snapshot()
        assertEquals(12L, s.serviceCreateMs)
        assertEquals(24L, s.inputViewCreateMs)
        assertEquals(40L, s.firstRenderMs)
        assertEquals(1, s.dbRecoveryCount)

        assertTrue(CachePolicy.shouldTrimMemoryCache(CachePolicy.TRIM_MEMORY_UI_HIDDEN))
        assertFalse(CachePolicy.shouldTrimAllCaches(CachePolicy.TRIM_MEMORY_UI_HIDDEN))
        assertTrue(CachePolicy.shouldTrimAllCaches(CachePolicy.TRIM_MEMORY_BACKGROUND))
    }
}
