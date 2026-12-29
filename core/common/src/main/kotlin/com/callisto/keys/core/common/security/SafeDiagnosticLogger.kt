package com.callisto.keys.core.common.security

import com.callisto.keys.core.common.CallistoLogger

/**
 * Wraps a [CallistoLogger] and scrubs potential PII, secrets, API keys, emails,
 * query credentials, bearer tokens, and long digit runs even in debug builds.
 */
class SafeDiagnosticLogger(
    private val delegate: CallistoLogger,
) : CallistoLogger {

    override fun debug(tag: String, message: String) {
        delegate.debug(tag, scrub(message))
    }

    override fun warn(tag: String, message: String, throwable: Throwable?) {
        delegate.warn(tag, scrub(message), throwable)
    }

    override fun error(tag: String, message: String, throwable: Throwable?) {
        delegate.error(tag, scrub(message), throwable)
    }

    companion object {
        private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
        private val BEARER_REGEX = Regex("\\bBearer\\s+[A-Za-z0-9\\-._~+/]+=*", RegexOption.IGNORE_CASE)
        private val API_KEY_PREFIX_REGEX = Regex(
            "\\b(sk-[A-Za-z0-9]{12,}|gh[pou]_[A-Za-z0-9]{16,}|AIza[0-9A-Za-z_\\-]{20,}|AKIA[0-9A-Z]{16}|xox[baprs]-[A-Za-z0-9\\-]{12,})\\b",
        )
        private val QUERY_SECRET_REGEX = Regex(
            "(?<![A-Za-z0-9_])(key|api_key|token|secret|password|auth)=([^&\\s,]+)",
            RegexOption.IGNORE_CASE,
        )
        private val LONG_DIGIT_REGEX = Regex("\\b\\d{6,}\\b")

        fun scrub(raw: String): String {
            if (raw.isEmpty()) return raw
            var out = QUERY_SECRET_REGEX.replace(raw) { m -> "${m.groupValues[1]}=[REDACTED]" }
            out = BEARER_REGEX.replace(out, "Bearer [REDACTED]")
            out = API_KEY_PREFIX_REGEX.replace(out, "[REDACTED_KEY]")
            out = EMAIL_REGEX.replace(out, "[EMAIL]")
            out = LONG_DIGIT_REGEX.replace(out, "[NUMBER]")
            return out
        }
    }
}
