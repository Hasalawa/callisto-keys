package com.callisto.keys.keyboard.swipe.domain.model

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState

/**
 * Measured axis-aligned bounds for a single rendered keyboard key tile.
 */
data class KeyBounds(
    val keyId: String,
    val label: String,
    val normalizedChar: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val isSwipeable: Boolean,
) {
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom
}

/**
 * Immutable snapshot of actual measured keyboard geometry emitted by the presentation layer.
 * Never relies on hardcoded coordinates; adapts cleanly to screen size, density, orientation,
 * height presets, width presets, and language layouts.
 */
data class KeyboardGeometry(
    val width: Float,
    val height: Float,
    val mode: KeyboardMode,
    val languageMode: LanguageMode,
    val shiftState: ShiftState,
    val keys: List<KeyBounds>,
) {
    val swipeableKeys: List<KeyBounds> by lazy(LazyThreadSafetyMode.NONE) {
        keys.filter { it.isSwipeable && it.normalizedChar.isNotEmpty() }
    }

    val keyUnitPx: Float by lazy(LazyThreadSafetyMode.NONE) {
        val list = swipeableKeys
        if (list.isEmpty()) {
            (width / 10f).coerceAtLeast(1f)
        } else {
            var sum = 0f
            for (k in list) sum += k.width
            (sum / list.size).coerceAtLeast(1f)
        }
    }

    val boundsByNormalizedChar: Map<String, KeyBounds> by lazy(LazyThreadSafetyMode.NONE) {
        val map = LinkedHashMap<String, KeyBounds>(swipeableKeys.size)
        for (key in swipeableKeys) {
            map.putIfAbsent(key.normalizedChar, key)
        }
        map
    }

    val geometrySignature: Int by lazy(LazyThreadSafetyMode.NONE) {
        var result = mode.ordinal
        result = 31 * result + languageMode.ordinal
        result = 31 * result + width.toInt()
        result = 31 * result + height.toInt()
        result = 31 * result + swipeableKeys.size
        result
    }

    fun toKeyUnit(x: Float, y: Float): NormalizedPoint {
        val unit = keyUnitPx
        return NormalizedPoint(x / unit, y / unit)
    }

    companion object {
        val Empty = KeyboardGeometry(
            width = 0f,
            height = 0f,
            mode = KeyboardMode.ALPHABET,
            languageMode = LanguageMode.ENGLISH,
            shiftState = ShiftState.OFF,
            keys = emptyList(),
        )
    }
}
