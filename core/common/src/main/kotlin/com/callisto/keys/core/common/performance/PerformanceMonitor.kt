package com.callisto.keys.core.common.performance

import java.util.Arrays
import javax.inject.Inject
import javax.inject.Singleton

enum class MetricKind {
    KEY_PRESS,
    SUGGESTION_LOOKUP,
    SWIPE_DECODE,
    DB_OPERATION,
}

data class LatencySnapshot(
    val count: Int = 0,
    val p50Ms: Double = 0.0,
    val p95Ms: Double = 0.0,
    val maxMs: Double = 0.0,
)

/**
 * Low-overhead in-memory latency tracker backed by fixed-size primitive ring buffers.
 * Zero per-sample object allocations on the keypress path and zero user-text retention.
 */
@Singleton
class PerformanceMonitor @Inject constructor() {

    private class RingBuffer(private val capacity: Int = RING_CAPACITY) {
        private val samples = DoubleArray(capacity)
        private var writeIndex = 0
        private var count = 0
        private var maxMs = 0.0

        @Synchronized
        fun record(durationMs: Double) {
            if (durationMs < 0.0 || durationMs.isNaN() || durationMs.isInfinite()) return
            samples[writeIndex] = durationMs
            writeIndex = (writeIndex + 1) % capacity
            if (count < capacity) count++
            if (durationMs > maxMs) maxMs = durationMs
        }

        @Synchronized
        fun snapshot(): LatencySnapshot {
            if (count == 0) return LatencySnapshot()
            val copy = samples.copyOf(count)
            Arrays.sort(copy)
            return LatencySnapshot(
                count = count,
                p50Ms = percentile(copy, 0.50),
                p95Ms = percentile(copy, 0.95),
                maxMs = maxMs,
            )
        }

        @Synchronized
        fun reset() {
            Arrays.fill(samples, 0.0)
            writeIndex = 0
            count = 0
            maxMs = 0.0
        }

        private fun percentile(sorted: DoubleArray, p: Double): Double {
            if (sorted.isEmpty()) return 0.0
            val idx = ((sorted.size - 1) * p).toInt().coerceIn(0, sorted.lastIndex)
            return sorted[idx]
        }
    }

    private val buffers = Array(MetricKind.entries.size) { RingBuffer() }

    fun recordNanos(kind: MetricKind, durationNs: Long) {
        if (durationNs < 0L) return
        buffers[kind.ordinal].record(durationNs / 1_000_000.0)
    }

    fun recordMillis(kind: MetricKind, durationMs: Double) {
        buffers[kind.ordinal].record(durationMs)
    }

    fun snapshot(kind: MetricKind): LatencySnapshot = buffers[kind.ordinal].snapshot()

    fun allSnapshots(): Map<MetricKind, LatencySnapshot> =
        MetricKind.entries.associateWith { buffers[it.ordinal].snapshot() }

    fun reset() {
        buffers.forEach { it.reset() }
    }

    companion object {
        const val RING_CAPACITY = 64
    }
}
