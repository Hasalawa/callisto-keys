package com.callisto.keys.keyboard.swipe

import com.callisto.keys.domain.model.LanguageMode
import com.callisto.keys.domain.model.SwipeSensitivity
import com.callisto.keys.domain.model.SwipeSmoothingLevel
import com.callisto.keys.keyboard.engine.state.KeyboardMode
import com.callisto.keys.keyboard.engine.state.ShiftState
import com.callisto.keys.keyboard.swipe.domain.model.GesturePoint
import com.callisto.keys.keyboard.swipe.domain.model.KeyBounds
import com.callisto.keys.keyboard.swipe.domain.model.KeyboardGeometry
import com.callisto.keys.keyboard.swipe.domain.model.SwipeConfiguration

/**
 * Deterministic QWERTY and Sinhala Direct keyboard geometries for unit tests.
 */
object SwipeTestGeometries {

    fun qwerty(
        width: Float = 1080f,
        height: Float = 660f,
        languageMode: LanguageMode = LanguageMode.ENGLISH,
        shiftState: ShiftState = ShiftState.OFF,
    ): KeyboardGeometry {
        val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        val row3 = listOf("z", "x", "c", "v", "b", "n", "m")
        val keyW = width / 10f
        val rowH = height / 4f
        val keys = ArrayList<KeyBounds>(32)

        row1.forEachIndexed { idx, ch ->
            keys.add(KeyBounds("key_$ch", ch, ch, idx * keyW, 0f, (idx + 1) * keyW, rowH, true))
        }
        val row2Offset = keyW * 0.5f
        row2.forEachIndexed { idx, ch ->
            val left = row2Offset + idx * keyW
            keys.add(KeyBounds("key_$ch", ch, ch, left, rowH, left + keyW, rowH * 2f, true))
        }
        val row3Offset = keyW * 1.5f
        row3.forEachIndexed { idx, ch ->
            val left = row3Offset + idx * keyW
            keys.add(KeyBounds("key_$ch", ch, ch, left, rowH * 2f, left + keyW, rowH * 3f, true))
        }
        keys.add(KeyBounds("key_space", "", "", keyW * 2.5f, rowH * 3f, keyW * 7.5f, height, false))

        return KeyboardGeometry(
            width = width,
            height = height,
            mode = KeyboardMode.ALPHABET,
            languageMode = languageMode,
            shiftState = shiftState,
            keys = keys,
        )
    }

    fun sinhalaDirect(width: Float = 1080f, height: Float = 660f): KeyboardGeometry {
        val row1 = listOf("\u0DCA", "\u0DCF", "\u0DD2", "\u0DD4", "\u0DD9", "\u0D85", "\u0D89", "\u0D91", "\u0D9A", "\u0D9C")
        val row2 = listOf("\u0DAD", "\u0DAF", "\u0DB1", "\u0DB4", "\u0DB6", "\u0DB8", "\u0DBA", "\u0DBB", "\u0DBD")
        val row3 = listOf("\u0DC0", "\u0DC3", "\u0DC4", "\u0DA7", "\u0DA9", "\u0DA0", "\u0DA2")
        val keyW = width / 10f
        val rowH = height / 4f
        val keys = ArrayList<KeyBounds>(30)

        row1.forEachIndexed { idx, ch ->
            keys.add(KeyBounds("si_r1_$idx", ch, ch, idx * keyW, 0f, (idx + 1) * keyW, rowH, true))
        }
        val row2Offset = keyW * 0.5f
        row2.forEachIndexed { idx, ch ->
            val left = row2Offset + idx * keyW
            keys.add(KeyBounds("si_r2_$idx", ch, ch, left, rowH, left + keyW, rowH * 2f, true))
        }
        val row3Offset = keyW * 1.5f
        row3.forEachIndexed { idx, ch ->
            val left = row3Offset + idx * keyW
            keys.add(KeyBounds("si_r3_$idx", ch, ch, left, rowH * 2f, left + keyW, rowH * 3f, true))
        }
        keys.add(KeyBounds("key_space", "", "", keyW * 2.5f, rowH * 3f, keyW * 7.5f, height, false))

        return KeyboardGeometry(
            width = width,
            height = height,
            mode = KeyboardMode.ALPHABET,
            languageMode = LanguageMode.SINHALA_DIRECT,
            shiftState = ShiftState.OFF,
            keys = keys,
        )
    }

    fun synthesizeSwipe(
        geometry: KeyboardGeometry,
        tokens: List<String>,
        stepsPerSegment: Int = 5,
        stepTimeMs: Long = 18L,
        offsetX: (Int) -> Float = { 0f },
        offsetY: (Int) -> Float = { 0f },
    ): List<GesturePoint> {
        val centers = tokens.mapNotNull { geometry.boundsByNormalizedChar[it] }
        require(centers.size >= 2) { "Need at least 2 valid key tokens in geometry, got $tokens" }
        val result = ArrayList<GesturePoint>(centers.size * stepsPerSegment)
        var t = 0L
        var sampleIdx = 0
        for (i in 0 until centers.lastIndex) {
            val a = centers[i]
            val b = centers[i + 1]
            val count = if (i == centers.lastIndex - 1) stepsPerSegment + 1 else stepsPerSegment
            for (s in 0 until count) {
                val frac = s.toFloat() / stepsPerSegment.toFloat()
                val x = a.centerX + (b.centerX - a.centerX) * frac + offsetX(sampleIdx)
                val y = a.centerY + (b.centerY - a.centerY) * frac + offsetY(sampleIdx)
                result.add(GesturePoint(x, y, t))
                t += stepTimeMs
                sampleIdx++
            }
        }
        return result
    }

    fun defaultConfig(sinhalaExperimental: Boolean = false): SwipeConfiguration = SwipeConfiguration(
        enabled = true,
        trailEnabled = true,
        sensitivity = SwipeSensitivity.MEDIUM,
        minDistanceDp = 36,
        smoothingLevel = SwipeSmoothingLevel.MEDIUM,
        candidateCount = 3,
        autoInsertEnabled = true,
        englishEnabled = true,
        sinhalaExperimentalEnabled = sinhalaExperimental,
    )
}
