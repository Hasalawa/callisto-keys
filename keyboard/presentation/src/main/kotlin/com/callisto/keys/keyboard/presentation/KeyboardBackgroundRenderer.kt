package com.callisto.keys.keyboard.presentation

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import com.callisto.keys.core.designsystem.KeyboardVisualTokens
import com.callisto.keys.keyboard.theme.model.BackgroundPatternType
import com.callisto.keys.keyboard.theme.model.BackgroundStyleType
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Allocation-free keyboard canvas background renderer supporting solid, gradient, pattern,
 * and downsampled local image backgrounds with contrast-preserving scrim overlays.
 */
internal class KeyboardBackgroundRenderer(
    private val density: Float,
    private val allowedBackgroundDir: File? = null,
) {
    private val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val patternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val scrimPaint = Paint().apply { style = Paint.Style.FILL }
    private val cropMatrix = Matrix()

    private var cachedWidth: Int = 0
    private var cachedHeight: Int = 0
    private var cachedGradStart: Int = 0
    private var cachedGradEnd: Int = 0

    private var loadedImagePath: String? = null
    private var loadedBitmap: Bitmap? = null
    private var imageLoadJob: Job? = null

    fun syncImageBackground(
        imagePath: String?,
        scope: CoroutineScope,
        onBitmapReady: () -> Unit,
    ) {
        if (imagePath.isNullOrBlank()) {
            imageLoadJob?.cancel()
            loadedImagePath = null
            releaseBitmapOnly()
            return
        }
        if (loadedImagePath == imagePath && loadedBitmap != null && loadedBitmap?.isRecycled == false) {
            return
        }

        imageLoadJob?.cancel()
        loadedImagePath = imagePath
        imageLoadJob = scope.launch {
            val decoded = withContext(Dispatchers.IO) { decodeDownsampled(imagePath) }
            if (loadedImagePath == imagePath) {
                releaseBitmapOnly()
                loadedBitmap = decoded
                onBitmapReady()
            } else {
                decoded?.recycle()
            }
        }
    }

    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        tokens: KeyboardVisualTokens?,
    ) {
        val visualTokens = tokens ?: return
        if (width <= 0 || height <= 0) return

        val bmp = loadedBitmap
        when {
            visualTokens.backgroundType == BackgroundStyleType.IMAGE && bmp != null && !bmp.isRecycled -> {
                drawCenterCroppedBitmap(canvas, bmp, width.toFloat(), height.toFloat())
                val scrimAlpha = (visualTokens.backgroundOverlayAlpha.coerceIn(0.10f, 0.90f) * 255f).toInt()
                scrimPaint.color = (scrimAlpha shl 24)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
            }

            visualTokens.backgroundType == BackgroundStyleType.GRADIENT -> {
                ensureGradientShader(
                    width = width,
                    height = height,
                    startArgb = visualTokens.gradientStartArgb,
                    endArgb = visualTokens.gradientEndArgb,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gradientPaint)
            }

            else -> {
                solidPaint.color = visualTokens.keyboardBackgroundArgb
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), solidPaint)
            }
        }

        if (visualTokens.patternType != BackgroundPatternType.NONE) {
            drawPattern(canvas, width.toFloat(), height.toFloat(), visualTokens)
        }
    }

    fun release() {
        imageLoadJob?.cancel()
        imageLoadJob = null
        loadedImagePath = null
        releaseBitmapOnly()
    }

    private fun releaseBitmapOnly() {
        loadedBitmap?.let { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        loadedBitmap = null
    }

    private fun ensureGradientShader(width: Int, height: Int, startArgb: Int, endArgb: Int) {
        if (cachedWidth != width || cachedHeight != height || cachedGradStart != startArgb || cachedGradEnd != endArgb) {
            cachedWidth = width
            cachedHeight = height
            cachedGradStart = startArgb
            cachedGradEnd = endArgb
            gradientPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                startArgb,
                endArgb,
                Shader.TileMode.CLAMP,
            )
        }
    }

    private fun drawCenterCroppedBitmap(canvas: Canvas, bitmap: Bitmap, vw: Float, vh: Float) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = maxOf(vw / bw, vh / bh)
        val dx = (vw - bw * scale) * 0.5f
        val dy = (vh - bh * scale) * 0.5f
        cropMatrix.reset()
        cropMatrix.setScale(scale, scale)
        cropMatrix.postTranslate(dx, dy)
        canvas.drawBitmap(bitmap, cropMatrix, bitmapPaint)
    }

    private fun drawPattern(
        canvas: Canvas,
        width: Float,
        height: Float,
        tokens: KeyboardVisualTokens,
    ) {
        val base = tokens.secondaryTextArgb and 0x00FFFFFF
        patternPaint.color = (0x20 shl 24) or base
        when (tokens.patternType) {
            BackgroundPatternType.DOT_GRID -> {
                patternPaint.style = Paint.Style.FILL
                val step = 18f * density
                val radius = 1.25f * density
                var y = step * 0.5f
                while (y < height) {
                    var x = step * 0.5f
                    while (x < width) {
                        canvas.drawCircle(x, y, radius, patternPaint)
                        x += step
                    }
                    y += step
                }
            }

            BackgroundPatternType.DIAGONAL_LINES -> {
                patternPaint.style = Paint.Style.STROKE
                val step = 22f * density
                var x = -height
                while (x < width + height) {
                    canvas.drawLine(x, 0f, x + height, height, patternPaint)
                    x += step
                }
            }

            BackgroundPatternType.CARBON_WEAVE -> {
                patternPaint.style = Paint.Style.STROKE
                val step = 14f * density
                var y = 0f
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, patternPaint)
                    y += step
                }
            }

            BackgroundPatternType.NONE -> Unit
        }
    }

    private fun decodeDownsampled(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        val approvedDir = allowedBackgroundDir
        if (approvedDir != null) {
            val isConfined = runCatching {
                file.canonicalPath.startsWith(approvedDir.canonicalPath + File.separator)
            }.getOrDefault(false)
            if (!isConfined) return null
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null

        var sample = 1
        while (opts.outWidth / sample > 1080 || opts.outHeight / sample > 720) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching { BitmapFactory.decodeFile(path, decodeOpts) }.getOrNull()
    }
}
