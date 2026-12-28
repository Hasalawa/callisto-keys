package com.callisto.keys.keyboard.swipe.domain.model

/**
 * Normalized and summarized representation of a completed finger swipe gesture.
 */
data class GesturePath(
    val rawPoints: List<GesturePoint>,
    val smoothedPoints: List<GesturePoint>,
    val resampledPoints: List<NormalizedPoint>,
    val shapeSignature: List<NormalizedPoint>,
    val visitedKeyIds: List<String>,
    val visitedChars: List<String>,
    val inflectionChars: List<String>,
    val startPoint: GesturePoint,
    val endPoint: GesturePoint,
    val totalDistancePx: Float,
    val durationMs: Long,
    val keyUnitPx: Float,
)
