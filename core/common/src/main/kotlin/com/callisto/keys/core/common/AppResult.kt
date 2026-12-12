package com.callisto.keys.core.common

/**
 * Explicit outcome wrapper for operations that can succeed or fail cleanly without throwing
 * unchecked exceptions across architectural boundaries.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(
        val message: String,
        val cause: Throwable? = null,
    ) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.getOrElse(fallback: (AppResult.Failure) -> T): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> fallback(this)
}
