package com.callisto.keys.core.common.security

import java.net.URI

/**
 * Pure-Kotlin validator for remote URLs, identifiers, and media MIME types.
 * Blocks cleartext HTTP, embedded userinfo, loopback/private/link-local/CGNAT IPs,
 * IPv6 ULA/link-local/mapped IPv4 addresses, control characters, and path traversal.
 */
object SecureConfigurationValidator {

    private val IPV4_LITERAL = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > SecurityPolicy.MAX_URL_LENGTH) return false
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (uri.userInfo != null) return false

        val rawHost = uri.host?.lowercase()?.trim() ?: return false
        if (rawHost.isBlank()) return false
        val host = rawHost.removePrefix("[").removeSuffix("]")
        if (host.isBlank() || host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return false
        }

        if (isDisallowedIpv4(host) || isDisallowedIpv6(host)) {
            return false
        }

        val path = uri.rawPath.orEmpty()
        if (path.contains("..") || path.contains("%2e%2e", ignoreCase = true) || path.contains('\\')) {
            return false
        }
        return true
    }

    fun isSafeIdentifier(raw: String): Boolean {
        if (raw.isBlank()) return false
        if (raw.contains("..")) return false
        return SecurityPolicy.SAFE_ID_REGEX.matches(raw)
    }

    fun isAllowedMediaMimeType(mimeType: String): Boolean {
        val normalized = mimeType.trim().lowercase()
        return normalized in SecurityPolicy.ALLOWED_MEDIA_MIME_TYPES
    }

    private fun isDisallowedIpv4(host: String): Boolean {
        val match = IPV4_LITERAL.matchEntire(host) ?: return false
        val a = match.groupValues[1].toIntOrNull() ?: return true
        val b = match.groupValues[2].toIntOrNull() ?: return true
        val c = match.groupValues[3].toIntOrNull() ?: return true
        val d = match.groupValues[4].toIntOrNull() ?: return true
        if (a !in 0..255 || b !in 0..255 || c !in 0..255 || d !in 0..255) return true

        return when {
            a == 0 -> true // 0.0.0.0/8 ("this host")
            a == 10 -> true // RFC 1918
            a == 100 && b in 64..127 -> true // CGNAT 100.64.0.0/10
            a == 127 -> true // Loopback
            a == 169 && b == 254 -> true // Link-local / cloud metadata
            a == 172 && b in 16..31 -> true // RFC 1918
            a == 192 && b == 168 -> true // RFC 1918
            a >= 224 -> true // Multicast / reserved
            else -> false
        }
    }

    private fun isDisallowedIpv6(host: String): Boolean {
        if (!host.contains(':')) return false
        val lower = host.lowercase()
        if (lower == "::1" || lower == "::" || lower == "0:0:0:0:0:0:0:1" || lower == "0:0:0:0:0:0:0:0") {
            return true
        }
        if (lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd")) {
            return true
        }
        if (lower.startsWith("::ffff:")) {
            val tail = lower.removePrefix("::ffff:")
            // Any IPv4-mapped IPv6 literal could bypass IPv4 checks; reject if private or unparseable.
            return if (IPV4_LITERAL.matches(tail)) isDisallowedIpv4(tail) else true
        }
        return false
    }
}
