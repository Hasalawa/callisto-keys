package com.callisto.keys.core.common.security

/**
 * Centralized security boundary constants shared across Callisto Keys modules.
 */
object SecurityPolicy {
    /** Maximum characters accepted in a single InputConnection commitText/setComposingText IPC call. */
    const val MAX_COMMIT_TEXT_CHARS = 10_000

    /** Maximum length allowed for remote HTTPS URLs (API proxies, GIF media, links). */
    const val MAX_URL_LENGTH = 2048

    /** Maximum manual HTTP redirect hops allowed while re-validating every hop against SSRF rules. */
    const val MAX_REDIRECT_HOPS = 3

    /** Maximum size allowed for local rich-content media files shared through FileProvider. */
    const val MAX_MEDIA_FILE_BYTES = 10L * 1024L * 1024L // 10 MB

    /** Allowed MIME types for rich-content sticker/GIF insertion. */
    val ALLOWED_MEDIA_MIME_TYPES: Set<String> = setOf(
        "image/gif",
        "image/png",
        "image/webp",
        "image/jpeg",
    )

    /** Strict allowlist for identifiers interpolated into file names (e.g. sticker IDs). */
    val SAFE_ID_REGEX: Regex = Regex("^[A-Za-z0-9._-]{1,80}$")
}
