package com.callisto.keys.keyboard.swipe.domain.model

/**
 * Timestamped touch point recorded in KeyboardGridView pixel coordinates.
 */
data class GesturePoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
)

/**
 * Scale- and translation-independent 2D point used for shape similarity scoring.
 */
data class NormalizedPoint(
    val x: Float,
    val y: Float,
)
