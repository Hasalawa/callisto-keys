package com.callisto.keys.core.common.performance

/**
 * Central Android ComponentCallbacks2 memory-trim thresholds shared across services and managers.
 */
object CachePolicy {
    /** Matches ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN without Android framework dependency. */
    const val TRIM_MEMORY_UI_HIDDEN = 20

    /** Matches ComponentCallbacks2.TRIM_MEMORY_BACKGROUND without Android framework dependency. */
    const val TRIM_MEMORY_BACKGROUND = 40

    /** Matches ComponentCallbacks2.TRIM_MEMORY_MODERATE without Android framework dependency. */
    const val TRIM_MEMORY_MODERATE = 60

    fun shouldTrimMemoryCache(level: Int): Boolean = level >= TRIM_MEMORY_UI_HIDDEN

    fun shouldTrimAllCaches(level: Int): Boolean = level >= TRIM_MEMORY_BACKGROUND
}
