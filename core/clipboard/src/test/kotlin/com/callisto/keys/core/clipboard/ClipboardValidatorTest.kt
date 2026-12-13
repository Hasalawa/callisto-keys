package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.clipboard.validation.ClipboardValidationResult
import com.callisto.keys.core.clipboard.validation.ClipboardValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardValidatorTest {

    private val validator = ClipboardValidator()

    @Test
    fun `validates English Sinhala mixed-language and emoji clips while preserving Unicode`() {
        val sinhala = "ආයුබෝවන් කොහොමද?"
        val mixed = "mama අද office යනවා 🚀🇱🇰"
        val resSi = validator.validate(RawClipboardClip(text = sinhala, contentType = ClipboardItemType.PLAIN_TEXT))
        val resMix = validator.validate(RawClipboardClip(text = mixed, contentType = ClipboardItemType.PLAIN_TEXT))

        assertTrue(resSi is ClipboardValidationResult.Valid)
        assertTrue(resMix is ClipboardValidationResult.Valid)

        val validSi = resSi as ClipboardValidationResult.Valid
        val validMix = resMix as ClipboardValidationResult.Valid
        assertEquals(sinhala, validSi.normalizedContent)
        assertEquals(mixed, validMix.normalizedContent)
        assertNotEquals(validSi.contentHash, validMix.contentHash)
        // Surrogate pair / Sinhala grapheme codepoint count is strictly less than UTF-16 length for emoji
        assertTrue(validMix.characterCount < mixed.length)
    }

    @Test
    fun `rejects empty blank unsupported binary and over-20KB payloads`() {
        assertEquals(ClipboardValidationResult.Empty, validator.validate(null))
        assertEquals(
            ClipboardValidationResult.Empty,
            validator.validate(RawClipboardClip(text = "   \n\t ", contentType = ClipboardItemType.PLAIN_TEXT)),
        )
        assertEquals(
            ClipboardValidationResult.Unsupported,
            validator.validate(RawClipboardClip(text = "ignored", contentType = null)),
        )

        val overLimit = "a".repeat(ClipboardValidator.DEFAULT_MAX_TEXT_BYTES + 1)
        assertEquals(
            ClipboardValidationResult.TooLarge,
            validator.validate(RawClipboardClip(text = overLimit, contentType = ClipboardItemType.PLAIN_TEXT)),
        )

        val exactLimit = "a".repeat(ClipboardValidator.DEFAULT_MAX_TEXT_BYTES)
        assertTrue(
            validator.validate(RawClipboardClip(text = exactLimit, contentType = ClipboardItemType.PLAIN_TEXT))
                is ClipboardValidationResult.Valid,
        )
    }

    @Test
    fun `classifies URL email phone multiline and normalizes CRLF`() {
        val urlRes = validator.validate(
            RawClipboardClip(text = "https://callisto.keys/docs", contentType = ClipboardItemType.PLAIN_TEXT),
        ) as ClipboardValidationResult.Valid
        val emailRes = validator.validate(
            RawClipboardClip(text = "hello@callisto.lk", contentType = ClipboardItemType.PLAIN_TEXT),
        ) as ClipboardValidationResult.Valid
        val phoneRes = validator.validate(
            RawClipboardClip(text = "+94 77 123 4567", contentType = ClipboardItemType.PLAIN_TEXT),
        ) as ClipboardValidationResult.Valid
        val multiRes = validator.validate(
            RawClipboardClip(text = "Line 1\r\nLine 2 ශ්‍රී", contentType = ClipboardItemType.PLAIN_TEXT),
        ) as ClipboardValidationResult.Valid

        assertEquals(ClipboardCategory.URL, urlRes.category)
        assertEquals(ClipboardCategory.EMAIL, emailRes.category)
        assertEquals(ClipboardCategory.PHONE, phoneRes.category)
        assertEquals(ClipboardCategory.MULTILINE, multiRes.category)
        assertEquals("Line 1\nLine 2 ශ්‍රී", multiRes.normalizedContent)
        assertEquals("Line 1 Line 2 ශ්‍රී", multiRes.previewText)
    }
}
