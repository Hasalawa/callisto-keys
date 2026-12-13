package com.callisto.keys.core.media.gif

import java.net.URI

/**
 * Validates remote GIF search and media URLs before issuing any HTTPS requests or downloads.
 */
object GifUrlValidator {

    private val IPV4_LITERAL = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) return false
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return false
        if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.")) {
            return false
        }
        if (host == "::1" || host == "[::1]") return false
        if (IPV4_LITERAL.matches(host)) {
            val second = host.split('.').getOrNull(1)?.toIntOrNull() ?: 0
            if (host.startsWith("172.") && second in 16..31) return false
        }
        return uri.path?.contains("..") != true
    }
}
