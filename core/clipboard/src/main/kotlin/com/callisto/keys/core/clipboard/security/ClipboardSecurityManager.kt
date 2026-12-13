package com.callisto.keys.core.clipboard.security

import com.callisto.keys.core.clipboard.model.ClipboardCaptureOutcome
import javax.inject.Inject
import javax.inject.Singleton

enum class SensitiveReason {
    ANDROID_METADATA,
    OTP_OR_PIN,
    PAYMENT_CARD,
    AUTH_TOKEN_OR_KEY,
    PASSWORD_LIKE,
}

data class SensitiveAssessment(
    val isSensitive: Boolean,
    val reason: SensitiveReason? = null,
)

/**
 * Evaluates Android sensitive clipboard flags, best-effort secret heuristics, paste safety,
 * and privacy-safe diagnostic summaries without ever retaining or logging clipboard text.
 */
@Singleton
class ClipboardSecurityManager @Inject constructor() {

    fun assess(
        text: String,
        isSensitiveMetadata: Boolean,
        excludeSensitive: Boolean,
    ): SensitiveAssessment {
        if (isSensitiveMetadata) {
            return SensitiveAssessment(isSensitive = true, reason = SensitiveReason.ANDROID_METADATA)
        }
        if (!excludeSensitive) {
            return SensitiveAssessment(isSensitive = false)
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return SensitiveAssessment(isSensitive = false)

        if (isOtpOrVerificationCode(trimmed)) {
            return SensitiveAssessment(isSensitive = true, reason = SensitiveReason.OTP_OR_PIN)
        }
        if (isPaymentCardNumber(trimmed)) {
            return SensitiveAssessment(isSensitive = true, reason = SensitiveReason.PAYMENT_CARD)
        }
        if (isAuthTokenOrApiKey(trimmed)) {
            return SensitiveAssessment(isSensitive = true, reason = SensitiveReason.AUTH_TOKEN_OR_KEY)
        }
        if (isPasswordLikeToken(trimmed)) {
            return SensitiveAssessment(isSensitive = true, reason = SensitiveReason.PASSWORD_LIKE)
        }
        return SensitiveAssessment(isSensitive = false)
    }

    /**
     * Enforces session validity and sensitive-field protection before inserting history or snippets.
     */
    fun canPaste(
        expectedSessionToken: Long,
        currentSessionToken: Long,
        isSensitiveField: Boolean,
    ): Boolean = expectedSessionToken == currentSessionToken && !isSensitiveField

    /**
     * Produces strictly metadata-only summaries suitable for diagnostic logging.
     * Never includes clipboard content or substring previews.
     */
    fun safeLogSummary(outcome: ClipboardCaptureOutcome): String = when (outcome) {
        is ClipboardCaptureOutcome.Saved ->
            "Saved category=${outcome.item.category} chars=${outcome.item.characterCount}"
        is ClipboardCaptureOutcome.DuplicateUpdated ->
            "DuplicateUpdated id=${outcome.item.id} chars=${outcome.item.characterCount}"
        ClipboardCaptureOutcome.SkippedDisabled -> "SkippedDisabled"
        ClipboardCaptureOutcome.SkippedPaused -> "SkippedPaused"
        ClipboardCaptureOutcome.SkippedEmpty -> "SkippedEmpty"
        ClipboardCaptureOutcome.SkippedUnsupported -> "SkippedUnsupported"
        ClipboardCaptureOutcome.SkippedTooLarge -> "SkippedTooLarge"
        ClipboardCaptureOutcome.SkippedSensitiveMetadata -> "SkippedSensitiveMetadata"
        ClipboardCaptureOutcome.SkippedSensitiveHeuristic -> "SkippedSensitiveHeuristic"
        ClipboardCaptureOutcome.UnavailableRestricted -> "UnavailableRestricted"
    }

    private fun isOtpOrVerificationCode(text: String): Boolean {
        if (OTP_STANDALONE_REGEX.matches(text)) return true
        return OTP_CONTEXT_REGEX.containsMatchIn(text) && text.length <= 80
    }

    private fun isPaymentCardNumber(text: String): Boolean {
        val candidate = text.replace(" ", "").replace("-", "")
        if (candidate.length !in 13..19 || !candidate.all { it.isDigit() }) return false
        return passesLuhn(candidate)
    }

    private fun passesLuhn(digits: String): Boolean {
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    private fun isAuthTokenOrApiKey(text: String): Boolean {
        if (JWT_REGEX.containsMatchIn(text)) return true
        if (BEARER_REGEX.containsMatchIn(text)) return true
        return KNOWN_KEY_PREFIX_REGEX.containsMatchIn(text)
    }

    private fun isPasswordLikeToken(text: String): Boolean {
        if (text.length !in 8..64) return false
        if (text.any { it.isWhitespace() }) return false
        // Skip URLs, emails, and Sinhala Unicode strings so legitimate non-secrets aren't dropped.
        if (text.startsWith("http://", ignoreCase = true) ||
            text.startsWith("https://", ignoreCase = true) ||
            text.contains('@') && text.contains('.') && !text.contains('!') && !text.contains('$')
        ) {
            return false
        }
        val hasUpper = text.any { it in 'A'..'Z' }
        val hasLower = text.any { it in 'a'..'z' }
        val hasDigit = text.any { it in '0'..'9' }
        val hasSymbol = text.any { it in PASSWORD_SYMBOLS }
        val classes = listOf(hasUpper, hasLower, hasDigit, hasSymbol).count { it }
        return hasSymbol && hasDigit && classes >= 3
    }

    companion object {
        private val OTP_STANDALONE_REGEX = Regex("^\\d{4,8}$")
        private val OTP_CONTEXT_REGEX = Regex(
            "\\b(otp|one[- ]?time|verification|passcode|pin|security code)\\b.*\\b\\d{4,8}\\b",
            RegexOption.IGNORE_CASE,
        )
        private val JWT_REGEX = Regex("\\beyJ[A-Za-z0-9_\\-]{8,}\\.eyJ[A-Za-z0-9_\\-]{8,}\\.[A-Za-z0-9_\\-]{8,}\\b")
        private val BEARER_REGEX = Regex("\\bBearer\\s+[A-Za-z0-9\\-._~+/]+=*", RegexOption.IGNORE_CASE)
        private val KNOWN_KEY_PREFIX_REGEX = Regex(
            "\\b(sk-[A-Za-z0-9]{16,}|gh[pou]_[A-Za-z0-9]{20,}|AIza[0-9A-Za-z_\\-]{24,}|AKIA[0-9A-Z]{16}|xox[baprs]-[A-Za-z0-9\\-]{16,})\\b",
        )
        private val PASSWORD_SYMBOLS = setOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')', '_', '+', '-', '=', '~')
    }
}
