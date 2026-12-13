package com.callisto.keys.core.clipboard.history

/**
 * Surrogate-safe preview and relative-time formatting helpers for English, Sinhala, and emoji text.
 */
object ClipboardFormatter {

    fun buildPreviewText(
        content: String,
        maxCodePoints: Int = 140,
    ): String {
        val collapsed = content
            .replace('\n', ' ')
            .replace('\t', ' ')
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        if (collapsed.isEmpty()) return ""
        val totalCp = collapsed.codePointCount(0, collapsed.length)
        if (totalCp <= maxCodePoints) return collapsed
        val endIndex = collapsed.offsetByCodePoints(0, maxCodePoints - 1)
        return collapsed.substring(0, endIndex) + "…"
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long): String {
        val deltaMs = (nowMs - timestampMs).coerceAtLeast(0L)
        val minutes = deltaMs / 60_000L
        val hours = deltaMs / 3_600_000L
        val days = deltaMs / 86_400_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 30L -> "${days}d ago"
            else -> "${days / 30L}mo ago"
        }
    }

    private val MULTI_SPACE_REGEX = Regex("\\s{2,}")
}
