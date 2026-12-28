package com.callisto.keys.keyboard.swipe.domain.model

/**
 * Explicit reason why a swipe gesture was not converted into word candidates.
 */
enum class SwipeRejectionReason {
    TOO_SHORT,
    TOO_FEW_KEYS,
    TOO_LONG_DURATION,
    LOW_CONFIDENCE,
    DISABLED,
    SENSITIVE_FIELD,
    UNSUPPORTED_MODE,
}

/**
 * Outcome emitted by [com.callisto.keys.keyboard.swipe.domain.decoder.SwipeDecoder].
 */
sealed interface GestureResult {
    data class Recognized(
        val candidates: List<SwipeCandidate>,
        val isLowConfidence: Boolean,
        val fromCache: Boolean,
        val decodeTimeMs: Long,
    ) : GestureResult

    data class Rejected(val reason: SwipeRejectionReason) : GestureResult
    data object InsufficientData : GestureResult
    data object Cancelled : GestureResult
}
