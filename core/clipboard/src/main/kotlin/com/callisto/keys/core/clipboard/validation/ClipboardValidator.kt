package com.callisto.keys.core.clipboard.validation

import com.callisto.keys.core.clipboard.datasource.RawClipboardClip
import com.callisto.keys.core.clipboard.history.ClipboardFormatter
import com.callisto.keys.core.clipboard.model.ClipboardCategory
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed class ClipboardValidationResult {
    data class Valid(
        val normalizedContent: String,
        val contentType: ClipboardItemType,
        val category: ClipboardCategory,
        val contentHash: String,
        val previewText: String,
        val characterCount: Int,
        val isSensitiveMetadata: Boolean,
        val source: String?,
    ) : ClipboardValidationResult()

    data object Empty : ClipboardValidationResult()
    data object Unsupported : ClipboardValidationResult()
    data object TooLarge : ClipboardValidationResult()
}

/**
 * Validates, normalizes, hashes, and classifies raw clipboard payloads with Unicode/Sinhala safety.
 */
@Singleton
class ClipboardValidator @Inject constructor() {

    fun validate(
        rawClip: RawClipboardClip?,
        maxBytes: Int = DEFAULT_MAX_TEXT_BYTES,
    ): ClipboardValidationResult {
        if (rawClip == null) return ClipboardValidationResult.Empty
        val type = rawClip.contentType ?: return ClipboardValidationResult.Unsupported
        val rawText = rawClip.text ?: return ClipboardValidationResult.Empty
        if (rawText.isBlank()) return ClipboardValidationResult.Empty

        // Normalize CRLF -> LF only; never strip ZWJ/ZWNJ or alter Sinhala/emoji combining sequences.
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n')
        val byteCount = normalized.toByteArray(StandardCharsets.UTF_8).size
        if (byteCount > maxBytes) {
            return ClipboardValidationResult.TooLarge
        }

        val codePointCount = normalized.codePointCount(0, normalized.length)
        val hash = sha256Hex(normalized)
        val preview = ClipboardFormatter.buildPreviewText(normalized)
        val category = classify(normalized)

        return ClipboardValidationResult.Valid(
            normalizedContent = normalized,
            contentType = type,
            category = category,
            contentHash = hash,
            previewText = preview,
            characterCount = codePointCount,
            isSensitiveMetadata = rawClip.isSensitiveMetadata,
            source = rawClip.sourceLabel,
        )
    }

    fun classify(text: String): ClipboardCategory {
        val trimmed = text.trim()
        return when {
            URL_REGEX.matches(trimmed) -> ClipboardCategory.URL
            EMAIL_REGEX.matches(trimmed) -> ClipboardCategory.EMAIL
            PHONE_REGEX.matches(trimmed) -> ClipboardCategory.PHONE
            trimmed.contains('\n') -> {
                if (looksLikeCode(trimmed)) ClipboardCategory.CODE else ClipboardCategory.MULTILINE
            }
            looksLikeCode(trimmed) -> ClipboardCategory.CODE
            else -> ClipboardCategory.GENERAL
        }
    }

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(StandardCharsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(HEX_CHARS[(b.toInt() ushr 4) and 0x0F])
            sb.append(HEX_CHARS[b.toInt() and 0x0F])
        }
        return sb.toString()
    }

    private fun looksLikeCode(text: String): Boolean {
        if (text.length < 4) return false
        val codeMarkers = listOf("{", "}", "=>", "->", "();", "fun ", "val ", "const ", "import ", "</")
        return codeMarkers.any { text.contains(it) }
    }

    companion object {
        const val DEFAULT_MAX_TEXT_BYTES = 20 * 1024 // 20 KB UTF-8
        private val HEX_CHARS = "0123456789abcdef".toCharArray()
        private val URL_REGEX = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
        private val PHONE_REGEX = Regex("^\\+?[0-9][0-9\\s\\-().]{5,18}[0-9]$")
    }
}
