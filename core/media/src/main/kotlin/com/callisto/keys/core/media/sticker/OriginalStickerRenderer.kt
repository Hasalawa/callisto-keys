package com.callisto.keys.core.media.sticker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.media.cache.MediaCacheManager
import com.callisto.keys.core.media.model.Sticker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

private const val TAG = "StickerRenderer"
private const val STICKER_CANVAS_PX = 512
private const val MAX_IMPORTED_BYTES = 1024 * 1024 // 1 MB cap

/**
 * Generates crisp transparent PNG assets for Callisto Keys' original built-in sticker packs
 * and safely imports user-selected custom sticker images into confined app-private storage.
 */
@Singleton
class OriginalStickerRenderer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cacheManager: MediaCacheManager,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    suspend fun ensureStickerFile(sticker: Sticker): File? = withContext(dispatchers.io) {
        if (sticker.localFilePath.isNotBlank()) {
            val existing = File(sticker.localFilePath)
            if (existing.exists() && cacheManager.isPathInsideApprovedRoots(existing)) {
                return@withContext existing
            }
        }

        val target = File(cacheManager.stickerCacheDir, "${sticker.id}.png")
        if (!cacheManager.isPathInsideApprovedRoots(target)) return@withContext null
        if (target.exists() && target.length() > 0L) return@withContext target

        val bitmap = renderBuiltInStickerBitmap(sticker)
        try {
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            target
        } catch (t: Throwable) {
            logger.warn(TAG, "Failed writing built-in sticker PNG", t)
            null
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun ensureStickerFileForMimeType(
        sticker: Sticker,
        mimeType: String,
    ): File? = withContext(dispatchers.io) {
        val normalizedMime = mimeType.trim().lowercase()
        if (normalizedMime == "image/png") {
            return@withContext ensureStickerFile(sticker)
        }
        val sourcePng = ensureStickerFile(sticker) ?: return@withContext null
        val (ext, targetMime) = when (normalizedMime) {
            "image/webp" -> "webp" to "image/webp"
            "image/jpeg", "image/jpg" -> "jpg" to "image/jpeg"
            else -> return@withContext sourcePng
        }
        val target = File(cacheManager.stickerCacheDir, "${sticker.id}.$ext")
        if (!cacheManager.isPathInsideApprovedRoots(target)) return@withContext null
        if (target.exists() && target.length() > 0L) return@withContext target

        val decoded = BitmapFactory.decodeFile(sourcePng.absolutePath) ?: return@withContext sourcePng
        var outputBitmap: Bitmap = decoded
        try {
            val format = when (targetMime) {
                "image/webp" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                }
                else -> {
                    val opaque = Bitmap.createBitmap(
                        decoded.width.coerceAtLeast(1),
                        decoded.height.coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    )
                    val canvas = Canvas(opaque)
                    canvas.drawColor(0xFF171B24.toInt())
                    canvas.drawBitmap(decoded, 0f, 0f, null)
                    outputBitmap = opaque
                    Bitmap.CompressFormat.JPEG
                }
            }
            val quality = if (targetMime == "image/webp") 90 else 92
            FileOutputStream(target).use { out ->
                outputBitmap.compress(format, quality, out)
            }
            if (target.exists() && target.length() > 0L) target else sourcePng
        } catch (t: Throwable) {
            logger.warn(TAG, "Failed transcoding sticker to $targetMime", t)
            sourcePng
        } finally {
            if (outputBitmap !== decoded) {
                outputBitmap.recycle()
            }
            decoded.recycle()
        }
    }

    suspend fun loadPreviewBitmap(sticker: Sticker): Bitmap? = withContext(dispatchers.io) {
        val cacheKey = "sticker_${sticker.id}"
        cacheManager.getBitmap(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val file = ensureStickerFile(sticker) ?: return@withContext null
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 } // 256px crisp grid thumbnail
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
        cacheManager.putBitmap(cacheKey, bmp)
        bmp
    }

    suspend fun importCustomStickerFromUri(
        uriString: String,
        displayName: String,
    ): Sticker? = withContext(dispatchers.io) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
        val safeTitle = displayName.trim().ifEmpty { "My Sticker" }.take(32)
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val outFile = File(cacheManager.importedStickersDir, "$id.png")
        if (!cacheManager.isPathInsideApprovedRoots(outFile)) return@withContext null

        return@withContext runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > STICKER_CANVAS_PX) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleToMaxDimension(decoded, STICKER_CANVAS_PX)
            if (scaled !== decoded) decoded.recycle()

            try {
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            } finally {
                scaled.recycle()
            }

            if (outFile.length() > MAX_IMPORTED_BYTES) {
                outFile.delete()
                return@withContext null
            }

            Sticker(
                id = id,
                packId = BuiltInStickerCatalog.CUSTOM_PACK_ID,
                displayName = safeTitle,
                subtitle = "Custom sticker",
                accentHex = 0xFF4C8DFFL,
                badgeEmoji = "🖼️",
                mimeType = "image/png",
                localFilePath = outFile.absolutePath,
                thumbnailPath = outFile.absolutePath,
                fileSizeBytes = outFile.length(),
            )
        }.onFailure {
            logger.warn(TAG, "Failed importing custom sticker", it)
        }.getOrNull()
    }

    private fun scaleToMaxDimension(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun renderBuiltInStickerBitmap(sticker: Sticker): Bitmap {
        val bitmap = Bitmap.createBitmap(STICKER_CANVAS_PX, STICKER_CANVAS_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val size = STICKER_CANVAS_PX.toFloat()
        val accent = sticker.accentHex.toInt()

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF171B24.toInt()
            style = Paint.Style.FILL
        }
        val glowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            alpha = 46
            style = Paint.Style.FILL
        }
        val rect = RectF(28f, 36f, size - 28f, size - 36f)
        canvas.drawRoundRect(rect, 76f, 76f, cardBgPaint)
        canvas.drawRoundRect(rect, 76f, 76f, glowRingPaint)

        val pillRect = RectF(74f, 64f, size - 74f, 270f)
        canvas.drawRoundRect(pillRect, 48f, 48f, pillPaint)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 148f
            color = Color.WHITE
        }
        val emojiFm = emojiPaint.fontMetrics
        val emojiY = pillRect.centerY() - (emojiFm.ascent + emojiFm.descent) * 0.5f
        canvas.drawText(sticker.badgeEmoji, size * 0.5f, emojiY, emojiPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            color = 0xFFF4F6FA.toInt()
            textSize = if (sticker.displayName.length > 10) 44f else 54f
        }
        canvas.drawText(sticker.displayName, size * 0.5f, 355f, titlePaint)

        if (sticker.subtitle.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                color = accent
                textSize = 30f
            }
            canvas.drawText(sticker.subtitle, size * 0.5f, 415f, subPaint)
        }
        return bitmap
    }
}
