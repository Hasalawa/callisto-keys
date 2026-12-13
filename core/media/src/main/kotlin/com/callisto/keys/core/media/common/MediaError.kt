package com.callisto.keys.core.media.common

/**
 * Explicit error taxonomy for Emoji, GIF, Sticker, and Rich Content insertion pipelines.
 */
sealed class MediaError(val userMessage: String) {
    data class ProviderNotConfigured(
        val providerName: String,
    ) : MediaError(
        "$providerName GIF search requires an HTTPS proxy URL or backend API configuration in Settings → Media.",
    )

    data object NetworkUnavailable : MediaError("No internet connection for GIF search.")
    data object Timeout : MediaError("GIF request timed out. Tap Retry to try again.")
    data class HttpFailure(val statusCode: Int) : MediaError("GIF service returned HTTP $statusCode.")
    data object InvalidResponse : MediaError("Unable to parse GIF search response.")
    data object InvalidMediaUrl : MediaError("Rejected unsafe or malformed media URL.")
    data object FileTooLarge : MediaError("Media asset exceeds maximum size limit.")
    data class UnsupportedEditor(val mimeType: String) : MediaError(
        "This app does not support direct $mimeType insertion.",
    )

    data object SensitiveFieldBlocked : MediaError("Media insertion is disabled in password fields.")
    data class StorageFailure(val detail: String) : MediaError("Media storage failed: $detail")
}

sealed class MediaLoadingState {
    data object Idle : MediaLoadingState()
    data object Loading : MediaLoadingState()
    data object Loaded : MediaLoadingState()
    data object Empty : MediaLoadingState()
    data class Error(val error: MediaError) : MediaLoadingState()
}

sealed class MediaResult<out T> {
    data class Success<T>(val data: T) : MediaResult<T>()
    data class Failure(val error: MediaError) : MediaResult<Nothing>()
}
