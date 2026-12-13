package com.callisto.keys.core.clipboard.datasource

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.callisto.keys.core.clipboard.model.ClipboardItemType
import com.callisto.keys.core.common.CallistoLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AndroidClipboardSource"
private const val LEGACY_EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE"

/**
 * Safe Android [ClipboardManager] integration respecting Android 10+ background access limits
 * and Android 13+ [ClipDescription.EXTRA_IS_SENSITIVE] metadata flags.
 *
 * Listeners are registered ONLY during active IME input view sessions and removed immediately
 * in [stopObserving] to avoid leaks or hidden background surveillance.
 */
@Singleton
class AndroidClipboardDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: CallistoLogger,
) : SystemClipboardDataSource {

    private val clipboardManager: ClipboardManager? by lazy(LazyThreadSafetyMode.NONE) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    private var activeListener: ClipboardManager.OnPrimaryClipChangedListener? = null

    override fun readPrimaryClip(): ClipboardReadResult {
        val manager = clipboardManager ?: return ClipboardReadResult.Restricted
        return try {
            if (!manager.hasPrimaryClip()) {
                return ClipboardReadResult.Empty
            }
            val clip = manager.primaryClip ?: return ClipboardReadResult.Empty
            val description = clip.description
            if (clip.itemCount <= 0) {
                return ClipboardReadResult.Empty
            }

            val isSensitive = isClipMarkedSensitive(description)
            val isTextMime = description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) ||
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST)

            val item = clip.getItemAt(0)
            val resolvedType = when {
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) -> ClipboardItemType.PLAIN_TEXT
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) -> ClipboardItemType.HTML_TEXT
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) && item.text != null ->
                    ClipboardItemType.URI_TEXT
                else -> null
            }

            // If item carries binary URI only (e.g., image/file) without textual content, mark unsupported.
            if (!isTextMime && item.uri != null && item.text == null) {
                return ClipboardReadResult.Unsupported
            }
            if (resolvedType == null && item.text == null && item.htmlText == null) {
                return ClipboardReadResult.Unsupported
            }

            val text = item.text?.toString()
                ?: item.coerceToText(context)?.toString()
                ?: ""

            if (text.isBlank()) {
                return if (item.uri != null) ClipboardReadResult.Unsupported else ClipboardReadResult.Empty
            }

            ClipboardReadResult.Available(
                RawClipboardClip(
                    text = text,
                    contentType = resolvedType ?: ClipboardItemType.PLAIN_TEXT,
                    isSensitiveMetadata = isSensitive,
                    sourceLabel = description.label?.toString()?.take(40),
                ),
            )
        } catch (sec: SecurityException) {
            logger.debug(TAG, "Clipboard access restricted by OS focus policy")
            ClipboardReadResult.Restricted
        } catch (t: Throwable) {
            logger.warn(TAG, "Unable to read primary clip", t)
            ClipboardReadResult.Restricted
        }
    }

    override fun writePlainText(label: String, text: String): Boolean {
        val manager = clipboardManager ?: return false
        return runCatching {
            manager.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrElse {
            logger.warn(TAG, "Failed writing to primary clipboard", it)
            false
        }
    }

    @Synchronized
    override fun startObserving(onClipChanged: () -> Unit) {
        val manager = clipboardManager ?: return
        stopObserving()
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            onClipChanged()
        }
        activeListener = listener
        runCatching {
            manager.addPrimaryClipChangedListener(listener)
        }.onFailure {
            logger.warn(TAG, "Unable to attach primary clip listener", it)
            activeListener = null
        }
    }

    @Synchronized
    override fun stopObserving() {
        val manager = clipboardManager ?: return
        val listener = activeListener ?: return
        activeListener = null
        runCatching {
            manager.removePrimaryClipChangedListener(listener)
        }
    }

    private fun isClipMarkedSensitive(description: ClipDescription?): Boolean {
        val extras = description?.extras ?: return false
        val legacyFlag = extras.getBoolean(LEGACY_EXTRA_IS_SENSITIVE, false)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            legacyFlag || extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
        } else {
            legacyFlag
        }
    }
}
