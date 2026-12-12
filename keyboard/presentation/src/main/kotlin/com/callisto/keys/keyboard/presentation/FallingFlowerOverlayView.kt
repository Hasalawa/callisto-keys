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
 * Lightweight, zero-allocation falling flower & heart overlay drawn above the screen and keyboard
 * while typing. Toggles strictly between [INVISIBLE] and [VISIBLE] (never [GONE]) so spawning or
 * clearing particles never requests an IME window relayout.
 */
class FallingFlowerOverlayView(context: Context) : View(context) {

    private class Particle {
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
        var shapeKind: Int = SHAPE_PETAL
    }

    private val density = resources.displayMetrics.density
    private val particles = Array(MAX_PARTICLES) { Particle() }
    private val random = Random(System.nanoTime())

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.85f * density
    }
    private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val shapePath = Path()
    private val scratchRect = RectF()

    private val floralPalette = intArrayOf(
        0xFFFF8FB1.toInt(), // Sakura rose
        0xFFFF6B9D.toInt(), // Deep sakura pink
        0xFFFFC2D4.toInt(), // Soft blush petal
        0xFFFFB77B.toInt(), // Warm peach blossom
        0xFFC084FC.toInt(), // Violet blossom
    )

    private val heartPalette = intArrayOf(
        0xFFFF4D6D.toInt(), // Vivid rose red
        0xFFFF758F.toInt(), // Warm coral pink
        0xFFFF8FA3.toInt(), // Soft heart pink
        0xFFE63946.toInt(), // Crimson heart
        0xFFFFB3C1.toInt(), // Pastel heart pink
    )

    private var flowersEnabled: Boolean = true
    private var heartsEnabled: Boolean = true
    private var isAnimating: Boolean = false
    private var lastFrameNs: Long = 0L
    private var nextSlotIndex: Int = 0
    private var alternateHeartNext: Boolean = false
    private var currentGravityDp: Float = 165f
    private var maxFallSpeedDp: Float = 265f

    val activeFlowerCount: Int
        get() {
            var count = 0
            for (particle in particles) {
                if (particle.active && particle.shapeKind != SHAPE_HEART) count++
            }
            return count
        }

    val activeHeartCount: Int
        get() {
            var count = 0
            for (particle in particles) {
                if (particle.active && particle.shapeKind == SHAPE_HEART) count++
            }
            return count
        }

    val activePetalCount: Int
        get() {
            var count = 0
            for (particle in particles) {
                if (particle.active) count++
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
            val gravity = currentGravityDp * density
            val maxVy = maxFallSpeedDp * density
            var remainingActive = 0

            for (particle in particles) {
                if (!particle.active) continue
                particle.lifeSec += dt
                if (particle.lifeSec >= particle.maxLifeSec || particle.y > viewHeight + particle.sizePx * 2f) {
                    particle.active = false
                    continue
                }
                particle.vy = (particle.vy + gravity * dt).coerceAtMost(maxVy)
                val swayVx = cos(particle.swayPhase + particle.lifeSec * particle.swayFreqRadPerSec) *
                    particle.swayAmpPx
                particle.x += (particle.vx + swayVx) * dt
                particle.y += particle.vy * dt
                particle.rotationDeg = (particle.rotationDeg + particle.rotationSpeedDeg * dt) % 360f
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
        setEffectsEnabled(flowers = enabled, hearts = heartsEnabled)
    }

    fun setEffectsEnabled(flowers: Boolean, hearts: Boolean) {
        if (flowersEnabled == flowers && heartsEnabled == hearts) return
        flowersEnabled = flowers
        heartsEnabled = hearts

        if (!flowers && !hearts) {
            clearAndStop()
            return
        }

        var changed = false
        var remaining = 0
        for (particle in particles) {
            if (!particle.active) continue
            val isHeart = particle.shapeKind == SHAPE_HEART
            if ((isHeart && !hearts) || (!isHeart && !flowers)) {
                particle.active = false
                changed = true
            } else {
                remaining++
            }
        }

        if (remaining == 0) {
            isAnimating = false
            lastFrameNs = 0L
            removeCallbacks(frameRunnable)
            if (visibility != INVISIBLE) {
                visibility = INVISIBLE
            }
        }
        if (changed) {
            invalidate()
        }
    }

    fun spawnFromKey(originX: Float, originY: Float, fullScreenSky: Boolean = false) {
        if ((!flowersEnabled && !heartsEnabled) || width <= 0 || height <= 0) return

        val clampedX = originX.coerceIn(0f, width.toFloat())
        val clampedY = originY.coerceIn(0f, height.toFloat())
        val edgePad = 14f * density
        val maxW = (width - edgePad).coerceAtLeast(edgePad)

        if (fullScreenSky) {
            currentGravityDp = 145f
            maxFallSpeedDp = 285f

            val columnTopX = (clampedX + randomRange(-85f, 85f) * density).coerceIn(edgePad, maxW)

            when {
                flowersEnabled && heartsEnabled -> {
                    // Mix flowers and hearts falling from the top of the screen
                    spawnOverheadFlower(columnTopX)
                    spawnOverheadHeart(randomRange(edgePad, maxW))
                    spawnOverheadFlower(randomRange(edgePad, maxW))
                    spawnOverheadHeart(randomRange(edgePad, maxW))

                    val burstShape = if (alternateHeartNext) {
                        SHAPE_HEART
                    } else if (random.nextFloat() < 0.35f) {
                        SHAPE_BLOSSOM
                    } else {
                        SHAPE_PETAL
                    }
                    alternateHeartNext = !alternateHeartNext
                    spawnKeyBurstParticle(clampedX, clampedY, burstShape, fullScreenScale = true)
                }

                flowersEnabled -> {
                    spawnOverheadFlower(columnTopX)
                    repeat(2) { spawnOverheadFlower(randomRange(edgePad, maxW)) }
                    val burstShape = if (random.nextFloat() < 0.30f) SHAPE_BLOSSOM else SHAPE_PETAL
                    spawnKeyBurstParticle(clampedX, clampedY, burstShape, fullScreenScale = true)
                }

                heartsEnabled -> {
                    spawnOverheadHeart(columnTopX)
                    repeat(2) { spawnOverheadHeart(randomRange(edgePad, maxW)) }
                    spawnKeyBurstParticle(clampedX, clampedY, SHAPE_HEART, fullScreenScale = true)
                }
            }
        } else {
            currentGravityDp = 210f
            maxFallSpeedDp = 240f
            val overheadX = (clampedX + randomRange(-90f, 90f) * density).coerceIn(edgePad, maxW)

            when {
                flowersEnabled && heartsEnabled -> {
                    spawnCompactFlower(clampedX, clampedY)
                    spawnCompactHeart(clampedX, clampedY)
                    spawnCompactOverhead(overheadX, SHAPE_PETAL)
                    spawnCompactOverhead(randomRange(edgePad, maxW), SHAPE_HEART)
                }

                flowersEnabled -> {
                    spawnCompactFlower(clampedX, clampedY)
                    spawnCompactFlower(clampedX, clampedY)
                    spawnCompactOverhead(overheadX, if (random.nextFloat() < 0.25f) SHAPE_BLOSSOM else SHAPE_PETAL)
                }

                heartsEnabled -> {
                    spawnCompactHeart(clampedX, clampedY)
                    spawnCompactHeart(clampedX, clampedY)
                    spawnCompactOverhead(overheadX, SHAPE_HEART)
                }
            }
        }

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

    private fun spawnOverheadFlower(startX: Float) {
        val shape = if (random.nextFloat() < 0.35f) SHAPE_BLOSSOM else SHAPE_PETAL
        spawnSingleParticle(
            startX = startX,
            startY = randomRange(-16f, 12f) * density,
            vx = randomRange(-24f, 24f) * density,
            vy = randomRange(100f, 185f) * density,
            sizePx = randomRange(7.5f, 13.0f) * density,
            maxLifeSec = randomRange(3.1f, 4.6f),
            shapeKind = shape,
        )
    }

    private fun spawnOverheadHeart(startX: Float) {
        spawnSingleParticle(
            startX = startX,
            startY = randomRange(-16f, 12f) * density,
            vx = randomRange(-22f, 22f) * density,
            vy = randomRange(95f, 175f) * density,
            sizePx = randomRange(8.5f, 13.5f) * density,
            maxLifeSec = randomRange(3.2f, 4.7f),
            shapeKind = SHAPE_HEART,
        )
    }

    private fun spawnKeyBurstParticle(
        clampedX: Float,
        clampedY: Float,
        shapeKind: Int,
        fullScreenScale: Boolean,
    ) {
        spawnSingleParticle(
            startX = clampedX + randomRange(-12f, 12f) * density,
            startY = clampedY + randomRange(-8f, 6f) * density,
            vx = randomRange(-40f, 40f) * density,
            vy = randomRange(-85f, -30f) * density,
            sizePx = if (fullScreenScale) randomRange(7.0f, 10.0f) * density else randomRange(5.5f, 9.0f) * density,
            maxLifeSec = randomRange(1.15f, 1.65f),
            shapeKind = shapeKind,
        )
    }

    private fun spawnCompactFlower(clampedX: Float, clampedY: Float) {
        spawnSingleParticle(
            startX = clampedX + randomRange(-14f, 14f) * density,
            startY = clampedY + randomRange(-8f, 8f) * density,
            vx = randomRange(-40f, 40f) * density,
            vy = randomRange(-85f, -20f) * density,
            sizePx = randomRange(5.2f, 8.8f) * density,
            maxLifeSec = randomRange(1.05f, 1.50f),
            shapeKind = if (random.nextFloat() < 0.30f) SHAPE_BLOSSOM else SHAPE_PETAL,
        )
    }

    private fun spawnCompactHeart(clampedX: Float, clampedY: Float) {
        spawnSingleParticle(
            startX = clampedX + randomRange(-14f, 14f) * density,
            startY = clampedY + randomRange(-8f, 8f) * density,
            vx = randomRange(-36f, 36f) * density,
            vy = randomRange(-80f, -15f) * density,
            sizePx = randomRange(6.0f, 9.5f) * density,
            maxLifeSec = randomRange(1.10f, 1.55f),
            shapeKind = SHAPE_HEART,
        )
    }

    private fun spawnCompactOverhead(startX: Float, shapeKind: Int) {
        spawnSingleParticle(
            startX = startX,
            startY = -8f * density,
            vx = randomRange(-24f, 24f) * density,
            vy = randomRange(55f, 115f) * density,
            sizePx = randomRange(6.0f, 9.5f) * density,
            maxLifeSec = randomRange(1.30f, 1.85f),
            shapeKind = shapeKind,
        )
    }

    fun clearAndStop() {
        isAnimating = false
        lastFrameNs = 0L
        removeCallbacks(frameRunnable)
        var hadAny = false
        for (particle in particles) {
            if (particle.active) {
                particle.active = false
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

        for (particle in particles) {
            if (!particle.active) continue
            val progress = (particle.lifeSec / particle.maxLifeSec).coerceIn(0f, 1f)
            val fadeAlpha = if (progress <= 0.72f) {
                1f
            } else {
                ((1f - progress) / 0.28f).coerceIn(0f, 1f)
            }
            val alpha = (fadeAlpha * 235f).toInt().coerceIn(0, 255)
            if (alpha <= 0) continue

            fillPaint.color = particle.colorArgb
            fillPaint.alpha = alpha
            strokePaint.color = if (particle.shapeKind == SHAPE_HEART) {
                Color.argb((alpha * 0.30f).toInt(), 110, 12, 36)
            } else {
                Color.argb((alpha * 0.28f).toInt(), 90, 24, 52)
            }

            canvas.save()
            canvas.translate(particle.x, particle.y)
            canvas.rotate(particle.rotationDeg)
            when (particle.shapeKind) {
                SHAPE_BLOSSOM -> drawBlossom(canvas, particle.sizePx, alpha)
                SHAPE_HEART -> drawHeart(canvas, particle.sizePx, alpha)
                else -> drawSinglePetal(canvas, particle.sizePx)
            }
            canvas.restore()
        }
    }

    private fun drawSinglePetal(canvas: Canvas, size: Float) {
        shapePath.reset()
        shapePath.moveTo(0f, -size)
        shapePath.cubicTo(
            size * 0.78f,
            -size * 0.45f,
            size * 0.72f,
            size * 0.55f,
            0f,
            size * 0.88f,
        )
        shapePath.cubicTo(
            -size * 0.72f,
            size * 0.55f,
            -size * 0.78f,
            -size * 0.45f,
            0f,
            -size,
        )
        shapePath.close()
        canvas.drawPath(shapePath, fillPaint)
        canvas.drawPath(shapePath, strokePaint)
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
            canvas.drawOval(scratchRect, fillPaint)
            canvas.drawOval(scratchRect, strokePaint)
        }
        centerDotPaint.color = Color.argb(alpha, 255, 224, 130)
        canvas.drawCircle(0f, 0f, size * 0.22f, centerDotPaint)
    }

    private fun drawHeart(canvas: Canvas, size: Float, alpha: Int) {
        shapePath.reset()
        val topY = -size * 0.28f
        val bottomY = size * 0.90f
        shapePath.moveTo(0f, topY)
        shapePath.cubicTo(
            size * 0.55f,
            -size * 0.98f,
            size * 1.18f,
            -size * 0.08f,
            0f,
            bottomY,
        )
        shapePath.cubicTo(
            -size * 1.18f,
            -size * 0.08f,
            -size * 0.55f,
            -size * 0.98f,
            0f,
            topY,
        )
        shapePath.close()
        canvas.drawPath(shapePath, fillPaint)
        canvas.drawPath(shapePath, strokePaint)

        centerDotPaint.color = Color.argb((alpha * 0.45f).toInt(), 255, 255, 255)
        canvas.drawCircle(-size * 0.32f, -size * 0.34f, size * 0.14f, centerDotPaint)
    }

    private fun spawnSingleParticle(
        startX: Float,
        startY: Float,
        vx: Float,
        vy: Float,
        sizePx: Float,
        maxLifeSec: Float,
        shapeKind: Int,
    ) {
        val slot = findAvailableSlot()
        slot.active = true
        slot.x = startX
        slot.y = startY
        slot.vx = vx
        slot.vy = vy
        slot.sizePx = sizePx
        slot.rotationDeg = if (shapeKind == SHAPE_HEART) {
            randomRange(-26f, 26f)
        } else {
            randomRange(0f, 360f)
        }
        slot.rotationSpeedDeg = if (shapeKind == SHAPE_HEART) {
            randomRange(-42f, 42f)
        } else {
            randomRange(-115f, 115f)
        }
        slot.swayPhase = randomRange(0f, (PI * 2.0).toFloat())
        slot.swayAmpPx = randomRange(18f, 44f) * density
        slot.swayFreqRadPerSec = randomRange(2.1f, 4.2f)
        slot.lifeSec = 0f
        slot.maxLifeSec = maxLifeSec
        slot.shapeKind = shapeKind
        slot.colorArgb = if (shapeKind == SHAPE_HEART) {
            heartPalette[random.nextInt(heartPalette.size)]
        } else {
            floralPalette[random.nextInt(floralPalette.size)]
        }
    }

    private fun findAvailableSlot(): Particle {
        for (i in particles.indices) {
            val idx = (nextSlotIndex + i) % particles.size
            if (!particles[idx].active) {
                nextSlotIndex = (idx + 1) % particles.size
                return particles[idx]
            }
        }
        val reused = particles[nextSlotIndex]
        nextSlotIndex = (nextSlotIndex + 1) % particles.size
        return reused
    }

    private fun randomRange(min: Float, max: Float): Float =
        min + random.nextFloat() * (max - min)

    private companion object {
        const val MAX_PARTICLES = 64
        const val SHAPE_PETAL = 0
        const val SHAPE_BLOSSOM = 1
        const val SHAPE_HEART = 2
    }
}
