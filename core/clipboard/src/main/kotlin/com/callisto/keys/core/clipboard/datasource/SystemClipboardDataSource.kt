package com.callisto.keys.core.clipboard.datasource

import com.callisto.keys.core.clipboard.model.ClipboardItemType

/**
 * Result of reading the OS clipboard, preserving sensitive metadata and unsupported indicators.
 */
data class RawClipboardClip(
    val text: String? = null,
    val contentType: ClipboardItemType? = null,
    val isSensitiveMetadata: Boolean = false,
    val sourceLabel: String? = null,
)

/**
 * Result wrapper distinguishing normal reads from OS background-focus restrictions on Android 10+.
 */
sealed class ClipboardReadResult {
    data class Available(val clip: RawClipboardClip) : ClipboardReadResult()
    data object Empty : ClipboardReadResult()
    data object Unsupported : ClipboardReadResult()
    data object Restricted : ClipboardReadResult()
}

/**
 * Platform abstraction around Android [android.content.ClipboardManager].
 */
interface SystemClipboardDataSource {
    fun readPrimaryClip(): ClipboardReadResult
    fun writePlainText(label: String, text: String): Boolean
    fun startObserving(onClipChanged: () -> Unit)
    fun stopObserving()
}
