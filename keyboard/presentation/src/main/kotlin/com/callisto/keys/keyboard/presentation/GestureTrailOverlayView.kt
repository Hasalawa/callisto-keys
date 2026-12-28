package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import com.callisto.keys.core.designsystem.KeyboardVisualTokens

/**
 * Lightweight, allocation-free Canvas overlay rendering a smooth fading gesture trail
 * tinted with the active Callisto Keys theme accent color.
 */
class GestureTrailOverlayView(context: Context) : View(context) {

    private val density = resources.displayMetrics.density
    private val maxPoints = 64
    private val xs = FloatArray(maxPoints)
    private val ys = FloatArray(maxPoints)
    private var pointCount: Int = 0

    private var trailEnabled: Boolean = true
    private var accentColorArgb: Int = 0xFF4D8DFF.toInt()
    private var isFadingOut: Boolean = false
    private var fadeStartMs: Long = 0L

    private val path = Path()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 9.5f * density
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 3.8f * density
    }
    private val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
    }

    fun applyTokens(tokens: KeyboardVisualTokens) {
        if (accentColorArgb != tokens.accentArgb) {
            accentColorArgb = tokens.accentArgb
            if (pointCount > 0) invalidate()
        }
    }

    fun setTrailEnabled(enabled: Boolean) {
        trailEnabled = enabled
        if (!enabled) {
            clearImmediately()
        }
    }

    fun startTrail(x: Float, y: Float) {
        if (!trailEnabled) return
        isFadingOut = false
        pointCount = 1
        xs[0] = x
        ys[0] = y
        invalidate()
    }

    fun addTrailPoint(x: Float, y: Float) {
        if (!trailEnabled) return
        isFadingOut = false
        if (pointCount == 0) {
            startTrail(x, y)
            return
        }
        val prevX = xs[pointCount - 1]
        val prevY = ys[pointCount - 1]
        val dx = x - prevX
        val dy = y - prevY
        if (dx * dx + dy * dy < 9f) return

        if (pointCount < maxPoints) {
            xs[pointCount] = x
            ys[pointCount] = y
            pointCount++
        } else {
            System.arraycopy(xs, 1, xs, 0, maxPoints - 1)
            System.arraycopy(ys, 1, ys, 0, maxPoints - 1)
            xs[maxPoints - 1] = x
            ys[maxPoints - 1] = y
        }
        invalidate()
    }

    fun finishTrail() {
        if (pointCount == 0) return
        isFadingOut = true
        fadeStartMs = SystemClock.uptimeMillis()
        postInvalidateOnAnimation()
    }

    fun clearImmediately() {
        isFadingOut = false
        if (pointCount != 0) {
            pointCount = 0
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!trailEnabled || pointCount < 2) return

        val fadeAlpha = if (isFadingOut) {
            val elapsed = (SystemClock.uptimeMillis() - fadeStartMs).coerceAtLeast(0L)
            val progress = (elapsed.toFloat() / FADE_DURATION_MS).coerceIn(0f, 1f)
            if (progress >= 1f) {
                pointCount = 0
                isFadingOut = false
                return
            }
            1f - progress
        } else {
            1f
        }

        path.rewind()
        path.moveTo(xs[0], ys[0])
        for (i in 1 until pointCount - 1) {
            val midX = (xs[i] + xs[i + 1]) * 0.5f
            val midY = (ys[i] + ys[i + 1]) * 0.5f
            path.quadTo(xs[i], ys[i], midX, midY)
        }
        path.lineTo(xs[pointCount - 1], ys[pointCount - 1])

        val r = Color.red(accentColorArgb)
        val g = Color.green(accentColorArgb)
        val b = Color.blue(accentColorArgb)

        glowPaint.color = Color.argb((68f * fadeAlpha).toInt().coerceIn(0, 255), r, g, b)
        canvas.drawPath(path, glowPaint)

        corePaint.color = Color.argb((215f * fadeAlpha).toInt().coerceIn(0, 255), r, g, b)
        canvas.drawPath(path, corePaint)

        tipPaint.color = Color.argb((235f * fadeAlpha).toInt().coerceIn(0, 255), r, g, b)
        canvas.drawCircle(xs[pointCount - 1], ys[pointCount - 1], 4.8f * density * fadeAlpha, tipPaint)

        if (isFadingOut) {
            postInvalidateOnAnimation()
        }
    }

    private companion object {
        const val FADE_DURATION_MS = 180L
    }
}
