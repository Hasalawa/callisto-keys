package com.callisto.keys.core.clipboard

import com.callisto.keys.core.clipboard.model.ClipboardCaptureOutcome
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItem
import com.callisto.keys.core.clipboard.security.ClipboardSecurityManager
import com.callisto.keys.core.clipboard.security.SensitiveReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardSecurityManagerTest {

    private val security = ClipboardSecurityManager()

    @Test
    fun `flags Android EXTRA_IS_SENSITIVE metadata even when heuristic exclusion is off`() {
        val result = security.assess(
            text = "ordinary copied text",
            isSensitiveMetadata = true,
            excludeSensitive = false,
        )
        assertTrue(result.isSensitive)
        assertEquals(SensitiveReason.ANDROID_METADATA, result.reason)
    }

    @Test
    fun `detects OTPs payment cards JWTs API keys and password tokens when enabled`() {
        assertEquals(
            SensitiveReason.OTP_OR_PIN,
            security.assess("482910", isSensitiveMetadata = false, excludeSensitive = true).reason,
        )
        assertEquals(
            SensitiveReason.OTP_OR_PIN,
            security.assess("Your OTP is 918273", isSensitiveMetadata = false, excludeSensitive = true).reason,
        )
        assertEquals(
            SensitiveReason.PAYMENT_CARD,
            security.assess("4532 0151 1283 0366", isSensitiveMetadata = false, excludeSensitive = true).reason,
        )
        assertEquals(
            SensitiveReason.AUTH_TOKEN_OR_KEY,
            security.assess("Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjM0NTYifQ.signatureTokenHere123", false, true).reason,
        )
        assertEquals(
            SensitiveReason.PASSWORD_LIKE,
            security.assess("Tr0ub4dor&3!Pass", isSensitiveMetadata = false, excludeSensitive = true).reason,
        )
    }

    @Test
    fun `preserves normal English Sinhala URLs and phone-like non-Luhn numbers`() {
        assertFalse(security.assess("මම ගෙදර යනවා", isSensitiveMetadata = false, excludeSensitive = true).isSensitive)
        assertFalse(security.assess("Meet at 10:30 AM near Galle Face", false, true).isSensitive)
        assertFalse(security.assess("https://example.com/reset?step=1", false, true).isSensitive)
    }

    @Test
    fun `enforces session token and sensitive field paste guard and scrubs log summaries`() {
        assertTrue(security.canPaste(expectedSessionToken = 5L, currentSessionToken = 5L, isSensitiveField = false))
        assertFalse(security.canPaste(expectedSessionToken = 5L, currentSessionToken = 6L, isSensitiveField = false))
        assertFalse(security.canPaste(expectedSessionToken = 5L, currentSessionToken = 5L, isSensitiveField = true))

        val secretText = "VerySecretPhraseNeverLog"
        val item = ClipboardItem(
            id = 7L,
            content = secretText,
            category = ClipboardCategory.GENERAL,
            createdAt = 100L,
            updatedAt = 100L,
            contentHash = "hash",
            previewText = secretText,
            characterCount = secretText.length,
        )
        val summary = security.safeLogSummary(ClipboardCaptureOutcome.Saved(item))
        assertFalse(summary.contains(secretText))
        assertTrue(summary.contains("chars=${secretText.length}"))
    }
}
