package com.callisto.keys.core.common.performance

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privacy-safe, in-memory startup and recovery counters for the IME service.
 * Stores strictly numeric durations and counts — never text or editor identifiers.
 */
@Singleton
class KeyboardStartupMetrics @Inject constructor() {

    private val _serviceCreateMs = AtomicLong(-1L)
    private val _inputViewCreateMs = AtomicLong(-1L)
    private val _firstRenderMs = AtomicLong(-1L)
    private val _dbRecoveryCount = AtomicInteger(0)

    val serviceCreateMs: Long get() = _serviceCreateMs.get()
    val inputViewCreateMs: Long get() = _inputViewCreateMs.get()
    val firstRenderMs: Long get() = _firstRenderMs.get()
    val dbRecoveryCount: Int get() = _dbRecoveryCount.get()

    fun recordServiceCreate(durationMs: Long) {
        if (durationMs >= 0L) _serviceCreateMs.set(durationMs)
    }

    fun recordInputViewCreate(durationMs: Long) {
        if (durationMs >= 0L) _inputViewCreateMs.set(durationMs)
    }

    fun recordFirstRender(durationMs: Long) {
        if (durationMs >= 0L) {
            _firstRenderMs.compareAndSet(-1L, durationMs)
        }
    }

    fun recordDbRecovery() {
        _dbRecoveryCount.incrementAndGet()
    }

    fun snapshot(): StartupMetricsSnapshot = StartupMetricsSnapshot(
        serviceCreateMs = serviceCreateMs,
        inputViewCreateMs = inputViewCreateMs,
        firstRenderMs = firstRenderMs,
        dbRecoveryCount = dbRecoveryCount,
    )

    fun reset() {
        _serviceCreateMs.set(-1L)
        _inputViewCreateMs.set(-1L)
        _firstRenderMs.set(-1L)
        _dbRecoveryCount.set(0)
    }
}

data class StartupMetricsSnapshot(
    val serviceCreateMs: Long = -1L,
    val inputViewCreateMs: Long = -1L,
    val firstRenderMs: Long = -1L,
    val dbRecoveryCount: Int = 0,
)
