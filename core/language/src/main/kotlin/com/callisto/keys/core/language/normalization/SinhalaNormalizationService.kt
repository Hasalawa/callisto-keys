package com.callisto.keys.core.language.normalization

import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides Sinhala Unicode range classification, ZWJ/ZWNJ awareness, and NFC normalization.
 *
 * Sinhala Unicode block spans U+0D80..U+0DFF. Dependent vowel signs, Al-lakuna (U+0DCA),
 * Anusvara (U+0D82), Visarga (U+0D83), and ZWJ (U+200D) combine with base consonants and
 * must be preserved as coherent sequences rather than split arbitrarily.
 */
@Singleton
class SinhalaNormalizationService @Inject constructor() {

    fun normalize(text: String): String {
        if (text.isEmpty()) return text
        // NFC preserves canonical Sinhala sequences including kombu + vowel combinations cleanly.
        return Normalizer.normalize(text, Normalizer.Form.NFC)
    }

    fun containsSinhala(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val cp = text.codePointAt(index)
            if (isSinhalaCodePoint(cp)) return true
            index += Character.charCount(cp)
        }
        return false
    }

    fun isSinhalaCodePoint(codePoint: Int): Boolean =
        codePoint in SINHALA_BLOCK_START..SINHALA_BLOCK_END

    fun isHalant(codePoint: Int): Boolean = codePoint == AL_LAKUNA

    fun isSinhalaCombiningSign(codePoint: Int): Boolean =
        codePoint == AL_LAKUNA ||
            codePoint in DEPENDENT_VOWEL_START..DEPENDENT_VOWEL_END ||
            codePoint == ANUSVARA ||
            codePoint == VISARGA

    /**
     * Strips redundant trailing ZWJ/ZWNJ characters that are not followed by another Sinhala letter.
     */
    fun sanitizeTrailingJoiners(text: String): String {
        if (text.isEmpty()) return text
        var end = text.length
        while (end > 0) {
            val cp = text.codePointBefore(end)
            if (cp == ZWJ || cp == ZWNJ) {
                end -= Character.charCount(cp)
            } else {
                break
            }
        }
        return if (end == text.length) text else text.substring(0, end)
    }

    companion object {
        const val SINHALA_BLOCK_START = 0x0D80
        const val SINHALA_BLOCK_END = 0x0DFF
        const val ANUSVARA = 0x0D82
        const val VISARGA = 0x0D83
        const val AL_LAKUNA = 0x0DCA
        const val DEPENDENT_VOWEL_START = 0x0DCF
        const val DEPENDENT_VOWEL_END = 0x0DDF
        const val ZWJ = 0x200D
        const val ZWNJ = 0x200C
    }
}
