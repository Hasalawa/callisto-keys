package com.callisto.keys.core.media.insertion

/**
 * Pure-Kotlin evaluator checking whether an external editor's [EditorInfo.contentMimeTypes]
 * advertises support for a given media MIME type.
 */
object RichContentSupportChecker {

    fun supportsMimeType(
        supportedMimeTypes: Set<String>,
        targetMimeType: String,
    ): Boolean {
        if (supportedMimeTypes.isEmpty()) return false
        val normalizedTarget = targetMimeType.trim().lowercase()
        val targetType = normalizedTarget.substringBefore('/', "")
        if (targetType.isEmpty()) return false

        return supportedMimeTypes.any { rawPattern ->
            val pattern = rawPattern.trim().lowercase()
            when {
                pattern == "*/*" -> true
                pattern == normalizedTarget -> true
                pattern == "$targetType/*" -> true
                else -> false
            }
        }
    }
}
