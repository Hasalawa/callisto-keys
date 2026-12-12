package com.callisto.keys.keyboard.presentation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, zero-allocation falling flower overlay drawn above the keyboard grid while typing.
 * Toggles strictly between [INVISIBLE] and [VISIBLE] (never [GONE]) so spawning or clearing petals
 * never requests an IME window relayout.
 */
class FallingFlowerOverlayView(context: Context) : View(context) {

    private class Petal {
        var active: Boolean = false
        var x: Float = 0f
        var y: Float = 0f
        var vx: Float = 0f
        var vy: Float = 0f
        var sizePx: Float = 0f
        var rotationDeg: Float = 0f
        var rotationSpeedDeg: Float = 0f
        var swayPhase: Float = 0f
        var swayAmpPx: Float = 0f
        var swayFreqRadPerSec: Float = 0f
        var lifeSec: Float = 0f
        var maxLifeSec: Float = 1f
        var colorArgb: Int = 0
        var isFullBlossom: Boolean = false
    }

    private val density = resources.displayMetrics.density
    private val petals = Array(MAX_PETALS) { Petal() }
    private val random = Random(System.nanoTime())

    private val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val petalPath = Path()
    private val scratchRect = RectF()

    private val floralPalette = intArrayOf(
        0xFFFF8FB1.toInt(), // Sakura rose
        0xFFFFC2D4.toInt(), // Soft blush petal
        0xFFFFD6A5.toInt(), // Peach blossom
        0xFFD8B4FE.toInt(), // Lavender petal
        0xFFFFF0F5.toInt(), // Light blossom white
    )

    private var effectEnabled: Boolean = true
    private var isAnimating: Boolean = false
    private var lastFrameNs: Long = 0L
    private var nextSlotIndex: Int = 0

    val activePetalCount: Int
        get() {
            var count = 0
            for (petal in petals) {
                if (petal.active) count++
            }
            return count
        }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!isAnimating) return
            val nowNs = System.nanoTime()
            val rawDt = if (lastFrameNs == 0L) 0.016f else (nowNs - lastFrameNs) / 1_000_000_000f
            lastFrameNs = nowNs
            val dt = rawDt.coerceIn(0.001f, 0.05f)

            val viewHeight = height.toFloat()
            val gravity = 210f * density
            var remainingActive = 0

            for (petal in petals) {
                if (!petal.active) continue
                petal.lifeSec += dt
                if (petal.lifeSec >= petal.maxLifeSec || petal.y > viewHeight + petal.sizePx * 2f) {
                    petal.active = false
                    continue
                }
                petal.vy = (petal.vy + gravity * dt).coerceAtMost(240f * density)
                val swayVx = cos(petal.swayPhase + petal.lifeSec * petal.swayFreqRadPerSec) * petal.swayAmpPx
                petal.x += (petal.vx + swayVx) * dt
                petal.y += petal.vy * dt
                petal.rotationDeg = (petal.rotationDeg + petal.rotationSpeedDeg * dt) % 360f
                remainingActive++
            }

            if (remainingActive > 0) {
                invalidate()
                postOnAnimation(this)
            } else {
                isAnimating = false
                lastFrameNs = 0L
                if (visibility != INVISIBLE) {
                    visibility = INVISIBLE
                }
                invalidate()
            }
        }
    }

    init {
        visibility = INVISIBLE
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    fun setEffectEnabled(enabled: Boolean) {
        if (effectEnabled == enabled) return
        effectEnabled = enabled
        if (!enabled) {
            clearAndStop()
        }
    }

    fun spawnFromKey(originX: Float, originY: Float) {
        if (!effectEnabled || width <= 0 || height <= 0) return

        val clampedX = originX.coerceIn(0f, width.toFloat())
        val clampedY = originY.coerceIn(0f, height.toFloat())

        // 2 petals bloom from the pressed key with a gentle lift then flutter down.
        spawnSinglePetal(
            startX = clampedX + randomRange(-12f, 12f) * density,
            startY = clampedY + randomRange(-8f, 6f) * density,
            vx = randomRange(-44f, 44f) * density,
            vy = randomRange(-95f, -35f) * density,
            sizePx = randomRange(5.5f, 9.0f) * density,
            maxLifeSec = randomRange(1.05f, 1.55f),
            isFullBlossom = random.nextFloat() < 0.30f,
        )
        spawnSinglePetal(
            startX = clampedX + randomRange(-16f, 16f) * density,
            startY = clampedY + randomRange(-6f, 8f) * density,
            vx = randomRange(-36f, 36f) * density,
            vy = randomRange(-55f, 15f) * density,
            sizePx = randomRange(5.0f, 8.0f) * density,
            maxLifeSec = randomRange(1.00f, 1.45f),
            isFullBlossom = false,
        )

        // 1 overhead petal drifts smoothly from above so rapid typing feels like a flower shower.
        val overheadX = (clampedX + randomRange(-90f, 90f) * density)
            .coerceIn(8f * density, (width - 8f * density).coerceAtLeast(8f * density))
        spawnSinglePetal(
            startX = overheadX,
            startY = -8f * density,
            vx = randomRange(-24f, 24f) * density,
            vy = randomRange(55f, 115f) * density,
            sizePx = randomRange(6.0f, 9.5f) * density,
            maxLifeSec = randomRange(1.30f, 1.85f),
            isFullBlossom = random.nextFloat() < 0.25f,
        )

        if (visibility != VISIBLE) {
            visibility = VISIBLE
        }
        if (!isAnimating) {
            isAnimating = true
            lastFrameNs = System.nanoTime()
            postOnAnimation(frameRunnable)
        }
        invalidate()
    }

    fun clearAndStop() {
        isAnimating = false
        lastFrameNs = 0L
        removeCallbacks(frameRunnable)
        var hadAny = false
        for (petal in petals) {
            if (petal.active) {
                petal.active = false
                hadAny = true
            }
        }
        if (visibility != INVISIBLE) {
            visibility = INVISIBLE
        }
        if (hadAny) {
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        clearAndStop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        if (!isAnimating && activePetalCount == 0) return

        for (petal in petals) {
            if (!petal.active) continue
            val progress = (petal.lifeSec / petal.maxLifeSec).coerceIn(0f, 1f)
            val fadeAlpha = if (progress <= 0.70f) {
                1f
            } else {
                ((1f - progress) / 0.30f).coerceIn(0f, 1f)
            }
            val alpha = (fadeAlpha * 230f).toInt().coerceIn(0, 255)
            if (alpha <= 0) continue

            petalPaint.color = petal.colorArgb
            petalPaint.alpha = alpha

            canvas.save()
            canvas.translate(petal.x, petal.y)
            canvas.rotate(petal.rotationDeg)
            if (petal.isFullBlossom) {
                drawBlossom(canvas, petal.sizePx, alpha)
            } else {
                drawSinglePetal(canvas, petal.sizePx)
            }
            canvas.restore()
        }
    }

    private fun drawSinglePetal(canvas: Canvas, size: Float) {
        petalPath.reset()
        petalPath.moveTo(0f, -size)
        petalPath.cubicTo(
            size * 0.75f,
            -size * 0.45f,
            size * 0.70f,
            size * 0.55f,
            0f,
            size * 0.85f,
        )
        petalPath.cubicTo(
            -size * 0.70f,
            size * 0.55f,
            -size * 0.75f,
            -size * 0.45f,
            0f,
            -size,
        )
        petalPath.close()
        canvas.drawPath(petalPath, petalPaint)
    }

    private fun drawBlossom(canvas: Canvas, size: Float, alpha: Int) {
        val lobeRadius = size * 0.42f
        val orbit = size * 0.44f
        for (i in 0 until 5) {
            val angle = (i * 72.0) * (PI / 180.0)
            val px = (cos(angle) * orbit).toFloat()
            val py = (sin(angle) * orbit).toFloat()
            scratchRect.set(
                px - lobeRadius,
                py - lobeRadius * 0.78f,
                px + lobeRadius,
                py + lobeRadius * 0.78f,
            )
            canvas.drawOval(scratchRect, petalPaint)
        }
        centerDotPaint.color = Color.argb(alpha, 255, 224, 130)
        canvas.drawCircle(0f, 0f, size * 0.22f, centerDotPaint)
    }

    private fun spawnSinglePetal(
        startX: Float,
        startY: Float,
        vx: Float,
        vy: Float,
        sizePx: Float,
        maxLifeSec: Float,
        isFullBlossom: Boolean,
    ) {
        val slot = findAvailableSlot()
        slot.active = true
        slot.x = startX
        slot.y = startY
        slot.vx = vx
        slot.vy = vy
        slot.sizePx = sizePx
        slot.rotationDeg = randomRange(0f, 360f)
        slot.rotationSpeedDeg = randomRange(-115f, 115f)
        slot.swayPhase = randomRange(0f, (PI * 2.0).toFloat())
        slot.swayAmpPx = randomRange(18f, 42f) * density
        slot.swayFreqRadPerSec = randomRange(2.4f, 4.6f)
        slot.lifeSec = 0f
        slot.maxLifeSec = maxLifeSec
        slot.colorArgb = floralPalette[random.nextInt(floralPalette.size)]
        slot.isFullBlossom = isFullBlossom
    }

    private fun findAvailableSlot(): Petal {
        for (i in petals.indices) {
            val idx = (nextSlotIndex + i) % petals.size
            if (!petals[idx].active) {
                nextSlotIndex = (idx + 1) % petals.size
                return petals[idx]
            }
        }
        val reused = petals[nextSlotIndex]
        nextSlotIndex = (nextSlotIndex + 1) % petals.size
        return reused
    }

    private fun randomRange(min: Float, max: Float): Float =
        min + random.nextFloat() * (max - min)

    private companion object {
        const val MAX_PETALS = 36
    }
}
