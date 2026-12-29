package com.callisto.keys.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.callisto.keys.core.common.AppResult
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.keyboard.theme.repository.BackgroundImageImporter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

private const val TAG = "BgImageStorage"
private const val MAX_DECODE_WIDTH = 1080
private const val MAX_DECODE_HEIGHT = 640

/**
 * Safely copies & downsamples user-picked images from Android Photo Picker URIs
 * into internal private storage (`files/backgrounds`) without requesting any storage permissions.
 */
@Singleton
class KeyboardBackgroundImageStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) : BackgroundImageImporter {

    private val backgroundDir: File
        get() = File(context.filesDir, "backgrounds").apply { mkdirs() }

    override suspend fun importFromUri(uriString: String): AppResult<String> = withContext(dispatchers.io) {
        try {
            val uri = Uri.parse(uriString)
            if (!"content".equals(uri.scheme, ignoreCase = true)) {
                return@withContext AppResult.Failure("Only system photo picker content URIs are allowed")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext AppResult.Failure("Unable to read selected image")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext AppResult.Failure("Selected file is not a valid image")
            }

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }

            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext AppResult.Failure("Failed to decode selected image")

            val targetFile = File(backgroundDir, "kb_bg_${System.currentTimeMillis()}.jpg")
            try {
                FileOutputStream(targetFile).use { out ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            } finally {
                decoded.recycle()
            }

            AppResult.Success(targetFile.absolutePath)
        } catch (t: Throwable) {
            logger.warn(TAG, "Background image import failed", t)
            AppResult.Failure("Could not import selected background image", t)
        }
    }

    override suspend fun deleteImportedImage(path: String?): AppResult<Unit> = withContext(dispatchers.io) {
        if (path.isNullOrBlank()) return@withContext AppResult.Success(Unit)
        try {
            val file = File(path)
            val approvedRoot = backgroundDir.canonicalPath + File.separator
            if (file.canonicalPath.startsWith(approvedRoot) && file.exists()) {
                file.delete()
            }
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.warn(TAG, "Failed cleaning up old background image", t)
            AppResult.Failure("Unable to remove background image", t)
        }
    }

    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int): Int {
        var inSampleSize = 1
        while ((srcWidth / inSampleSize) > MAX_DECODE_WIDTH * 2 ||
            (srcHeight / inSampleSize) > MAX_DECODE_HEIGHT * 2
        ) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
