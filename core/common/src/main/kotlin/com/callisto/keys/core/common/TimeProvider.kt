package com.callisto.keys.core.common

/**
 * Deterministic clock abstraction used for shift double-tap detection and repeat timing.
 */
interface TimeProvider {
    fun elapsedRealtimeMillis(): Long
    fun currentTimeMillis(): Long = System.currentTimeMillis()
}

class SystemTimeProvider : TimeProvider {
    override fun elapsedRealtimeMillis(): Long = System.nanoTime() / 1_000_000L
}
