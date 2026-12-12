package com.callisto.keys.core.common

/**
 * Privacy-safe logging abstraction for Callisto Keys.
 *
 * Implementations MUST NEVER log user-entered text, key labels pressed during typing,
 * surrounding editor text, or clipboard contents. Only lifecycle and diagnostic metadata
 * are permitted.
 */
interface CallistoLogger {
    fun debug(tag: String, message: String)
    fun warn(tag: String, message: String, throwable: Throwable? = null)
    fun error(tag: String, message: String, throwable: Throwable? = null)
}

object NoOpCallistoLogger : CallistoLogger {
    override fun debug(tag: String, message: String) = Unit
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
    override fun error(tag: String, message: String, throwable: Throwable?) = Unit
}
