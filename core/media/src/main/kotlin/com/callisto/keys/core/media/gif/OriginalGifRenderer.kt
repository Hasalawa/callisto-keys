package com.callisto.keys.core.media.gif

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.media.cache.MediaCacheManager
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.withContext

private const val TAG = "OriginalGifRenderer"
private const val PREVIEW_WIDTH = 180
private const val PREVIEW_HEIGHT = 135
private const val GIF_WIDTH = 160
private const val GIF_HEIGHT = 120
private const val GIF_FRAME_COUNT = 8
private const val GIF_FRAME_DELAY_MS = 130

/**
 * Generates memory-cached still thumbnails and looping multi-frame GIF89a files for
 * Callisto Keys' built-in reaction GIF catalog using confined app-private storage.
 */
@Singleton
class OriginalGifRenderer @Inject constructor(
    private val cacheManager: MediaCacheManager,
    private val dispatchers: DispatcherProvider,
    private val logger: CallistoLogger,
) {
    suspend fun loadPreviewBitmap(gifId: String): Bitmap? = withContext(dispatchers.io) {
        val spec = BuiltInGifCatalog.findSpec(gifId) ?: return@withContext null
        val cacheKey = "builtin_gif_$gifId"
        cacheManager.getBitmap(cacheKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val bitmap = Bitmap.createBitmap(PREVIEW_WIDTH, PREVIEW_HEIGHT, Bitmap.Config.ARGB_8888)
        drawFrame(
            bitmap = bitmap,
            spec = spec,
            frameIndex = 1,
            totalFrames = GIF_FRAME_COUNT,
        )
        cacheManager.putBitmap(cacheKey, bitmap)
        bitmap
    }

    suspend fun ensureGifFile(gifId: String): File? = withContext(dispatchers.io) {
        val spec = BuiltInGifCatalog.findSpec(gifId) ?: return@withContext null
        val target = File(cacheManager.gifCacheDir, "builtin_${spec.id}.gif")
        if (!cacheManager.isPathInsideApprovedRoots(target)) return@withContext null
        if (target.exists() && target.length() > 0L) return@withContext target

        val frameBitmap = Bitmap.createBitmap(GIF_WIDTH, GIF_HEIGHT, Bitmap.Config.ARGB_8888)
        val pixelCount = GIF_WIDTH * GIF_HEIGHT
        val frames = ArrayList<IntArray>(GIF_FRAME_COUNT)
        try {
            for (frameIdx in 0 until GIF_FRAME_COUNT) {
                drawFrame(
                    bitmap = frameBitmap,
                    spec = spec,
                    frameIndex = frameIdx,
                    totalFrames = GIF_FRAME_COUNT,
                )
                val pixels = IntArray(pixelCount)
                frameBitmap.getPixels(pixels, 0, GIF_WIDTH, 0, 0, GIF_WIDTH, GIF_HEIGHT)
                frames.add(pixels)
            }

            val tempFile = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tempFile).use { out ->
                Gif89aEncoder.encode(
                    width = GIF_WIDTH,
                    height = GIF_HEIGHT,
                    frames = frames,
                    delayMs = GIF_FRAME_DELAY_MS,
                    output = out,
                )
            }
            if (!tempFile.renameTo(target)) {
                tempFile.copyTo(target, overwrite = true)
                tempFile.delete()
            }
            cacheManager.pruneExpiredAndEnforceCap()
            if (target.exists() && target.length() > 0L) target else null
        } catch (t: Throwable) {
            logger.warn(TAG, "Failed generating built-in GIF file for ${spec.id}", t)
            null
        } finally {
            frameBitmap.recycle()
        }
    }

    private fun drawFrame(
        bitmap: Bitmap,
        spec: BuiltInGifSpec,
        frameIndex: Int,
        totalFrames: Int,
    ) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val phase = (frameIndex.toFloat() / totalFrames.toFloat()) * (2f * PI.toFloat())

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                w,
                h,
                spec.bgStartArgb,
                spec.bgEndArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Subtle animated glow halo behind centerpiece
        val pulse = 0.85f + 0.15f * sin(phase)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accentColorArgb
            alpha = (46 + 24 * sin(phase)).toInt().coerceIn(20, 90)
        }
        canvas.drawCircle(w * 0.5f, h * 0.43f, minOf(w, h) * 0.30f * pulse, haloPaint)

        // Border frame accent
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.5f, w * 0.014f)
            color = spec.accentColorArgb
            alpha = 140
        }
        val inset = w * 0.03f
        canvas.drawRoundRect(
            RectF(inset, inset, w - inset, h - inset),
            w * 0.09f,
            w * 0.09f,
            strokePaint,
        )

        // Motion-specific background particles
        drawParticles(canvas, w, h, spec, phase)

        // Animated primary emoji/glyph
        val offsetX: Float
        val offsetY: Float
        val scaleFactor: Float
        val rotationDeg: Float
        when (spec.motionStyle) {
            BuiltInGifMotionStyle.BOUNCE -> {
                offsetX = 0f
                offsetY = -kotlin.math.abs(sin(phase)) * (h * 0.10f)
                scaleFactor = 1f + 0.08f * cos(phase)
                rotationDeg = 0f
            }
            BuiltInGifMotionStyle.PULSE -> {
                offsetX = 0f
                offsetY = 0f
                scaleFactor = 0.94f + 0.14f * (0.5f + 0.5f * sin(phase))
                rotationDeg = 0f
            }
            BuiltInGifMotionStyle.CONFETTI -> {
                offsetX = sin(phase) * (w * 0.03f)
                offsetY = cos(phase) * (h * 0.04f)
                scaleFactor = 1.02f + 0.06f * sin(phase)
                rotationDeg = sin(phase) * 8f
            }
            BuiltInGifMotionStyle.FLOAT_HEARTS -> {
                offsetX = 0f
                offsetY = sin(phase) * (h * 0.05f)
                scaleFactor = 0.96f + 0.12f * (0.5f + 0.5f * cos(phase))
                rotationDeg = sin(phase) * 5f
            }
            BuiltInGifMotionStyle.WAVE -> {
                offsetX = sin(phase) * (w * 0.035f)
                offsetY = 0f
                scaleFactor = 1f
                rotationDeg = sin(phase) * 14f
            }
            BuiltInGifMotionStyle.SPIN_STARS -> {
                offsetX = 0f
                offsetY = sin(phase) * (h * 0.03f)
                scaleFactor = 0.96f + 0.10f * sin(phase)
                rotationDeg = cos(phase) * 10f
            }
        }

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = h * 0.38f * scaleFactor
            color = Color.WHITE
        }
        canvas.save()
        canvas.rotate(rotationDeg, w * 0.5f + offsetX, h * 0.44f + offsetY)
        val gFm = glyphPaint.fontMetrics
        val glyphBaseline = (h * 0.44f + offsetY) - (gFm.ascent + gFm.descent) * 0.5f
        canvas.drawText(spec.primaryGlyph, w * 0.5f + offsetX, glyphBaseline, glyphPaint)
        canvas.restore()

        // Title + Sinhala subtitle pill band
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = h * 0.135f
            color = Color.WHITE
        }
        val subText = if (spec.subtitle.isNotBlank()) "${spec.title} · ${spec.subtitle}" else spec.title
        val sFm = subPaint.fontMetrics
        val subBaseline = h * 0.84f - (sFm.ascent + sFm.descent) * 0.5f
        canvas.drawText(subText, w * 0.5f, subBaseline, subPaint)
    }

    private fun drawParticles(
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: BuiltInGifSpec,
        phase: Float,
    ) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val count = 6
        for (i in 0 until count) {
            val angle = phase + (i * (2f * PI.toFloat() / count))
            val radiusX = w * 0.34f
            val radiusY = h * 0.27f
            val cx = w * 0.5f + cos(angle) * radiusX
            val cy = when (spec.motionStyle) {
                BuiltInGifMotionStyle.CONFETTI -> ((h * 0.15f) + ((angle / (2f * PI.toFloat())) * h * 0.7f)) % (h * 0.75f)
                BuiltInGifMotionStyle.FLOAT_HEARTS -> h * 0.45f - ((i * 15f + sin(angle) * h * 0.15f) % (h * 0.35f))
                else -> h * 0.43f + sin(angle) * radiusY
            }
            dotPaint.color = if (i % 2 == 0) spec.accentColorArgb else spec.secondaryColorArgb
            dotPaint.alpha = 185
            val r = w * (0.018f + (i % 3) * 0.006f)
            canvas.drawCircle(cx, cy, r, dotPaint)
        }
    }
}
