package com.callisto.keys.keyboard.engine.editing

/**
 * Pure-Kotlin Unicode grapheme cluster boundary analyzer.
 *
 * Prevents deletion and cursor navigation from splitting UTF-16 surrogate pairs,
 * combining diacritics, emoji skin-tone modifiers, variation selectors, keycap sequences,
 * ZWJ emoji sequences, and Regional Indicator flag pairs.
 *
 * Platform limitation: Android `InputConnection.getTextBeforeCursor` returns a bounded
 * window; clusters longer than the requested window or OEM editors that reject
 * `deleteSurroundingText` fall back gracefully to `deleteSurroundingTextInCodePoints`
 * or `KEYCODE_DEL`.
 */
object UnicodeGraphemeAnalyzer {

    private const val ZWJ = 0x200D
    private const val ZWNJ = 0x200C
    private const val COMBINING_ENCLOSING_KEYCAP = 0x20E3

    /**
     * Returns the number of UTF-16 `Char`s forming the final user-perceived grapheme cluster
     * at the end of [text], or 0 if [text] is empty.
     */
    fun lastGraphemeClusterLength(text: CharSequence): Int {
        if (text.isEmpty()) return 0

        var index = text.length
        val lastCp = Character.codePointBefore(text, index)
        val lastCount = Character.charCount(lastCp)
        index -= lastCount

        // Regional indicator pairs (flags like 🇱🇰 or 🇺🇸)
        if (isRegionalIndicator(lastCp)) {
            var riCount = 1
            var scan = index
            while (scan > 0) {
                val prev = Character.codePointBefore(text, scan)
                if (isRegionalIndicator(prev)) {
                    riCount++
                    scan -= Character.charCount(prev)
                } else {
                    break
                }
            }
            if (riCount % 2 == 0 && index > 0) {
                val partner = Character.codePointBefore(text, index)
                index -= Character.charCount(partner)
            }
            return text.length - index
        }

        // Keycap sequence: [0-9#*] + U+FE0F? + U+20E3
        if (lastCp == COMBINING_ENCLOSING_KEYCAP && index > 0) {
            var prev = Character.codePointBefore(text, index)
            if (isVariationSelector(prev)) {
                index -= Character.charCount(prev)
                if (index > 0) {
                    prev = Character.codePointBefore(text, index)
                } else {
                    return text.length - index
                }
            }
            if (isKeycapBase(prev)) {
                index -= Character.charCount(prev)
            }
            return text.length - index
        }

        // Walk backward consuming trailing extenders, emoji modifiers, and ZWJ-linked segments.
        var currentCp = lastCp
        while (index > 0) {
            val prevCp = Character.codePointBefore(text, index)
            val prevCount = Character.charCount(prevCp)

            when {
                // Current code point extends the previous base/emoji/modifier
                isClusterExtender(currentCp) -> {
                    index -= prevCount
                    currentCp = prevCp
                }

                // ZWJ binds the preceding segment with the current segment
                prevCp == ZWJ && index - prevCount > 0 -> {
                    index -= prevCount
                    val beforeZwj = Character.codePointBefore(text, index)
                    index -= Character.charCount(beforeZwj)
                    currentCp = beforeZwj
                }

                else -> break
            }
        }

        return text.length - index
    }

    /**
     * Returns the number of UTF-16 `Char`s forming the first user-perceived grapheme cluster
     * at the start of [text], or 0 if [text] is empty.
     */
    fun firstGraphemeClusterLength(text: CharSequence): Int {
        if (text.isEmpty()) return 0

        var index = 0
        val firstCp = Character.codePointAt(text, index)
        index += Character.charCount(firstCp)

        if (isRegionalIndicator(firstCp) && index < text.length) {
            val secondCp = Character.codePointAt(text, index)
            if (isRegionalIndicator(secondCp)) {
                index += Character.charCount(secondCp)
            }
            return index
        }

        while (index < text.length) {
            val nextCp = Character.codePointAt(text, index)
            val nextCount = Character.charCount(nextCp)

            when {
                isClusterExtender(nextCp) -> {
                    index += nextCount
                }

                nextCp == ZWJ && index + nextCount < text.length -> {
                    index += nextCount
                    val joinedCp = Character.codePointAt(text, index)
                    index += Character.charCount(joinedCp)
                }

                else -> break
            }
        }

        return index
    }

    private fun isClusterExtender(cp: Int): Boolean {
        if (
            cp == ZWNJ ||
            isVariationSelector(cp) ||
            isEmojiModifier(cp) ||
            isTagChar(cp) ||
            cp == COMBINING_ENCLOSING_KEYCAP
        ) {
            return true
        }
        return when (Character.getType(cp)) {
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            -> true
            else -> false
        }
    }

    private fun isVariationSelector(cp: Int): Boolean =
        cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF

    private fun isEmojiModifier(cp: Int): Boolean =
        cp in 0x1F3FB..0x1F3FF

    private fun isRegionalIndicator(cp: Int): Boolean =
        cp in 0x1F1E6..0x1F1FF

    private fun isTagChar(cp: Int): Boolean =
        cp in 0xE0020..0xE007F

    private fun isKeycapBase(cp: Int): Boolean =
        cp in '0'.code..'9'.code || cp == '#'.code || cp == '*'.code
}
