package com.callisto.keys.keyboard.engine

import com.callisto.keys.keyboard.engine.editing.UnicodeGraphemeAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Test

class UnicodeGraphemeAnalyzerTest {

    @Test
    fun `deletes single ASCII and BMP characters safely`() {
        assertEquals(0, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(""))
        assertEquals(1, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength("hello"))
        assertEquals(1, UnicodeGraphemeAnalyzer.firstGraphemeClusterLength("hello"))
    }

    @Test
    fun `treats combining diacritical sequence as single grapheme cluster`() {
        val accented = "abce\u0301" // e + COMBINING ACUTE ACCENT
        assertEquals(2, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(accented))
        assertEquals(2, UnicodeGraphemeAnalyzer.firstGraphemeClusterLength("e\u0301xyz"))
    }

    @Test
    fun `treats supplementary UTF-16 surrogate pair emoji as single cluster`() {
        val text = "hi 😀"
        assertEquals(2, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(text))
        assertEquals(2, UnicodeGraphemeAnalyzer.firstGraphemeClusterLength("😀!"))
    }

    @Test
    fun `treats variation selector and skin tone emoji as single cluster`() {
        val heart = "love ❤️" // U+2764 + U+FE0F
        assertEquals(2, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(heart))

        val thumbsUpTone = "ok 👍🏽" // U+1F44D (2) + U+1F3FD (2) = 4 chars
        assertEquals(4, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(thumbsUpTone))
    }

    @Test
    fun `treats keycap emoji sequence as single cluster`() {
        val keycap = "num 1\uFE0F\u20E3"
        assertEquals(3, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(keycap))
    }

    @Test
    fun `treats ZWJ family and profession emoji sequences as single cluster`() {
        val technologist = "dev 👩‍💻" // woman(2) + ZWJ(1) + laptop(2) = 5 chars
        assertEquals(5, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(technologist))
        assertEquals(5, UnicodeGraphemeAnalyzer.firstGraphemeClusterLength("👩‍💻!"))

        val family = "hi 👨‍👩‍👧‍👦" // 4 emoji (8) + 3 ZWJs (3) = 11 chars
        assertEquals(11, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(family))
    }

    @Test
    fun `treats regional indicator flag pairs cleanly even with adjacent flags`() {
        val sriLanka = "🇱🇰" // 4 UTF-16 chars
        assertEquals(4, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(sriLanka))
        assertEquals(4, UnicodeGraphemeAnalyzer.firstGraphemeClusterLength(sriLanka))

        val twoFlags = "🇱🇰🇺🇸" // 8 UTF-16 chars -> last flag is 4 chars
        assertEquals(4, UnicodeGraphemeAnalyzer.lastGraphemeClusterLength(twoFlags))
    }
}
