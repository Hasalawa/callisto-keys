package com.callisto.keys.core.media.gif

import com.callisto.keys.core.common.security.SecureConfigurationValidator

/**
 * Validates remote GIF search and media URLs before issuing any HTTPS requests or downloads.
 * Delegates to [SecureConfigurationValidator] for consistent SSRF, IPv4/IPv6, userinfo,
 * and path-traversal enforcement across the codebase.
 */
object GifUrlValidator {
    fun isSafeHttpsUrl(rawUrl: String): Boolean =
        SecureConfigurationValidator.isSafeHttpsUrl(rawUrl)
}
