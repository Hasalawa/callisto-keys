package com.callisto.keys.core.common.security

/**
 * Evaluates Android EditorInfo signals locally in memory (never logged or persisted)
 * to detect password, PIN, OTP, payment card, incognito, and no-microphone fields.
 *
 * Platform limitation: target apps may omit hints or use custom input views without standard
 * inputType flags; this detector is best-effort defense-in-depth on top of Android input flags.
 */
object SensitiveFieldDetector {

    private val PAYMENT_KEYWORDS = listOf(
        "credit card",
        "debit card",
        "card number",
        "card num",
        "card no",
        "cc number",
        "cvv",
        "cvc",
        "csc",
        "security code",
        "expir",
        "iban",
        "routing number",
        "account number",
    )

    private val SECRET_KEYWORDS = listOf(
        "one-time",
        "one time",
        "otp",
        "passcode",
        "password",
        "passwd",
        "verification code",
        "2fa code",
        "auth code",
        "recovery code",
        "seed phrase",
    )

    private val PIN_TOKEN_REGEX = Regex("\\bpin\\b", RegexOption.IGNORE_CASE)

    fun evaluate(
        isPasswordVariation: Boolean,
        isNumericPassword: Boolean,
        noPersonalizedLearning: Boolean,
        hintText: String? = null,
        labelText: String? = null,
        privateImeOptions: String? = null,
    ): SensitiveFieldAssessment {
        val combinedHint = buildString {
            if (!hintText.isNullOrBlank()) append(hintText.lowercase())
            if (!labelText.isNullOrBlank()) {
                if (isNotEmpty()) append(' ')
                append(labelText.lowercase())
            }
        }

        val hintLooksPayment = combinedHint.isNotEmpty() && PAYMENT_KEYWORDS.any { combinedHint.contains(it) }
        val hintLooksSecret = combinedHint.isNotEmpty() && (
            SECRET_KEYWORDS.any { combinedHint.contains(it) } ||
                PIN_TOKEN_REGEX.containsMatchIn(combinedHint)
            )

        val isPasswordOrPin = isPasswordVariation || isNumericPassword || hintLooksSecret
        val isPaymentField = hintLooksPayment
        val isNoMicrophone = hasNoMicrophoneOption(privateImeOptions)
        val isSensitive = isPasswordOrPin || isPaymentField

        return SensitiveFieldAssessment(
            isPasswordOrPin = isPasswordOrPin,
            isPaymentField = isPaymentField,
            isNoPersonalizedLearning = noPersonalizedLearning || isSensitive,
            isNoMicrophone = isNoMicrophone || isSensitive,
            isSensitive = isSensitive,
        )
    }

    private fun hasNoMicrophoneOption(privateImeOptions: String?): Boolean {
        if (privateImeOptions.isNullOrBlank()) return false
        return privateImeOptions.split(',')
            .map { it.trim() }
            .any { token ->
                token.equals("nm", ignoreCase = true) ||
                    token.equals("noMicrophoneKey", ignoreCase = true) ||
                    token.endsWith(".noMicrophoneKey", ignoreCase = true)
            }
    }
}
