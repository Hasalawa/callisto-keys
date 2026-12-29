package com.callisto.keys.core.media.insertion

import android.net.Uri
import com.callisto.keys.core.common.security.SecureConfigurationValidator
import com.callisto.keys.core.common.security.SecurityPolicy
import com.callisto.keys.core.media.cache.MediaCacheManager
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Validates rich-content local files, MIME types, sticker identifiers, and FileProvider URIs
 * before issuing temporary read permission grants to host editors or share choosers.
 */
@Singleton
class ContentUriValidator @Inject constructor(
    private val cacheManager: MediaCacheManager,
) {
    fun isValidLocalMediaFile(localFile: File, mimeType: String): Boolean {
        if (!SecureConfigurationValidator.isAllowedMediaMimeType(mimeType)) return false
        if (!localFile.exists() || !localFile.isFile) return false
        val len = localFile.length()
        if (len !in 1L..SecurityPolicy.MAX_MEDIA_FILE_BYTES) return false
        return cacheManager.isPathInsideApprovedRoots(localFile)
    }

    fun isValidStickerId(stickerId: String?): Boolean =
        stickerId != null && SecureConfigurationValidator.isSafeIdentifier(stickerId)

    fun isOwnedFileProviderUri(uri: Uri?, expectedAuthority: String): Boolean {
        if (uri == null) return false
        if (!"content".equals(uri.scheme, ignoreCase = true)) return false
        if (expectedAuthority.isBlank()) return false
        return uri.authority == expectedAuthority
    }
}
