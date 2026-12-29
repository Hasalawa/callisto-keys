package com.callisto.keys.core.media.insertion

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.inputmethod.EditorInfo
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.media.gif.GifUrlValidator
import com.callisto.keys.core.media.model.RichContentInsertResult
import com.callisto.keys.keyboard.engine.config.EditorConfiguration
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MediaContentInserter"

/**
 * Performs genuine Android rich-content insertion via [InputConnectionCompat.commitContent]
 * using a path-confined [FileProvider] and temporary URI read permission grants.
 */
@Singleton
class MediaContentInserter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contentUriValidator: ContentUriValidator,
    private val logger: CallistoLogger,
) {
    val fileProviderAuthority: String
        get() = "${context.packageName}.media.fileprovider"

    fun buildShareUri(localFile: File, mimeType: String = "image/png"): Uri? {
        if (!contentUriValidator.isValidLocalMediaFile(localFile, mimeType)) {
            return null
        }
        return runCatching {
            FileProvider.getUriForFile(context, fileProviderAuthority, localFile)
        }.onFailure {
            logger.warn(TAG, "FileProvider URI creation failed", it)
        }.getOrNull()
    }

    fun insertMedia(
        inputConnection: android.view.inputmethod.InputConnection?,
        editorInfo: EditorInfo?,
        editorConfiguration: EditorConfiguration,
        expectedSessionToken: Long,
        currentSessionToken: Long,
        localFile: File,
        mimeType: String,
        description: String,
        linkUrl: String?,
    ): RichContentInsertResult {
        if (editorConfiguration.isSensitive) {
            return RichContentInsertResult.BlockedSensitiveField
        }
        if (expectedSessionToken != currentSessionToken || inputConnection == null) {
            return RichContentInsertResult.Failed("Input session changed before media insertion")
        }

        val shareUri = buildShareUri(localFile, mimeType)
            ?: return RichContentInsertResult.Failed("Media file is unavailable or outside approved directory")

        val safeLinkUri = linkUrl?.takeIf { GifUrlValidator.isSafeHttpsUrl(it) }?.let { Uri.parse(it) }
        val mimeSupported = RichContentSupportChecker.supportsMimeType(
            supportedMimeTypes = editorConfiguration.supportedContentMimeTypes,
            targetMimeType = mimeType,
        )
        if (!mimeSupported) {
            return RichContentInsertResult.UnsupportedByEditor(
                mimeType = mimeType,
                shareUriString = shareUri.toString(),
                linkUrl = safeLinkUri?.toString(),
                displayTitle = description,
            )
        }

        val effectiveEditorInfo = editorInfo ?: return RichContentInsertResult.UnsupportedByEditor(
            mimeType = mimeType,
            shareUriString = shareUri.toString(),
            linkUrl = safeLinkUri?.toString(),
            displayTitle = description,
        )

        val clipDescription = ClipDescription(description.take(64).ifBlank { "Media" }, arrayOf(mimeType))
        val inputContentInfo = InputContentInfoCompat(shareUri, clipDescription, safeLinkUri)
        val targetPackage = effectiveEditorInfo.packageName
        if (!targetPackage.isNullOrBlank()) {
            runCatching {
                context.grantUriPermission(
                    targetPackage,
                    shareUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        val committed = runCatching {
            InputConnectionCompat.commitContent(
                inputConnection,
                effectiveEditorInfo,
                inputContentInfo,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null,
            )
        }.onFailure {
            logger.warn(TAG, "commitContent failed", it)
            if (!targetPackage.isNullOrBlank()) {
                runCatching {
                    context.revokeUriPermission(
                        targetPackage,
                        shareUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
        }.getOrDefault(false)

        return if (committed) {
            RichContentInsertResult.Inserted
        } else {
            RichContentInsertResult.UnsupportedByEditor(
                mimeType = mimeType,
                shareUriString = shareUri.toString(),
                linkUrl = safeLinkUri?.toString(),
                displayTitle = description,
            )
        }
    }
}
