package com.callisto.keys.keyboard.engine.layout

import com.callisto.keys.keyboard.engine.state.KeyboardMode

data class KeyboardRow(
    val keys: List<KeyDefinition>,
    val horizontalInsetRatio: Float = 0f,
    val rowWeight: Float = 1.0f,
) {
    /**
     * Computes deterministic pixel widths for each key in this row, adapting cleanly
     * across screen widths and display densities.
     */
    fun computeKeyWidthsPx(
        containerWidthPx: Int,
        sidePaddingPx: Int,
        horizontalGapPx: Int,
    ): List<Int> {
        if (keys.isEmpty()) return emptyList()
        val insetPx = (containerWidthPx * horizontalInsetRatio).toInt()
        val rowWidth = (containerWidthPx - sidePaddingPx * 2 - insetPx * 2).coerceAtLeast(keys.size)
        val totalGap = horizontalGapPx * (keys.size - 1).coerceAtLeast(0)
        val usableRowWidth = (rowWidth - totalGap).coerceAtLeast(keys.size)
        val totalWeight = keys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)

        return keys.map { key ->
            ((usableRowWidth * (key.weight / totalWeight))).toInt().coerceAtLeast(1)
        }
    }
}

data class KeyboardLayout(
    val mode: KeyboardMode,
    val languageTag: String = "en-US",
    val rows: List<KeyboardRow>,
) {
    fun validate(): Result<KeyboardLayout> = runCatching {
        require(rows.isNotEmpty()) { "KeyboardLayout must contain at least one row" }
        rows.forEachIndexed { index, row ->
            require(row.keys.isNotEmpty()) { "Row $index must contain at least one key" }
            require(row.horizontalInsetRatio in 0f..0.4f) {
                "Row $index inset ratio out of bounds: ${row.horizontalInsetRatio}"
            }
            require(row.rowWeight > 0f) { "Row $index weight must be positive" }
        }
        this
    }
}
