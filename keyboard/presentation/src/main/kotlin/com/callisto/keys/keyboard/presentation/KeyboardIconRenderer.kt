package com.callisto.keys.keyboard.presentation

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.callisto.keys.keyboard.engine.layout.KeyIcon

/**
 * Renders crisp geometric vector icons for special keyboard and toolbar keys without allocating
 * objects during [android.view.View.onDraw].
 */
class KeyboardIconRenderer {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val path = Path()
    private val rect = RectF()

    fun drawIcon(
        canvas: Canvas,
        icon: KeyIcon,
        centerX: Float,
        centerY: Float,
        iconSize: Float,
        colorArgb: Int,
        strokeWidthPx: Float,
    ) {
        strokePaint.color = colorArgb
        strokePaint.strokeWidth = strokeWidthPx
        fillPaint.color = colorArgb

        val half = iconSize * 0.5f
        when (icon) {
            KeyIcon.SHIFT_OFF -> drawShiftArrow(canvas, centerX, centerY, half, filled = false, underline = false, dot = false)
            KeyIcon.SHIFT_ON -> drawShiftArrow(canvas, centerX, centerY, half, filled = true, underline = false, dot = true)
            KeyIcon.CAPS_LOCK -> drawShiftArrow(canvas, centerX, centerY, half, filled = true, underline = true, dot = false)
            KeyIcon.BACKSPACE -> drawBackspace(canvas, centerX, centerY, half)
            KeyIcon.ENTER_NEWLINE -> drawEnterNewline(canvas, centerX, centerY, half)
            KeyIcon.ENTER_SEARCH -> drawSearch(canvas, centerX, centerY, half)
            KeyIcon.ENTER_SEND -> drawSend(canvas, centerX, centerY, half)
            KeyIcon.ENTER_DONE -> drawCheck(canvas, centerX, centerY, half)
            KeyIcon.ENTER_GO,
            KeyIcon.ENTER_NEXT,
            -> drawForwardArrow(canvas, centerX, centerY, half)
            KeyIcon.CURSOR_LEFT -> drawChevron(canvas, centerX, centerY, half, left = true)
            KeyIcon.CURSOR_RIGHT -> drawChevron(canvas, centerX, centerY, half, left = false)
            KeyIcon.MICROPHONE -> drawMicrophone(canvas, centerX, centerY, half)
            KeyIcon.CLIPBOARD -> drawClipboard(canvas, centerX, centerY, half)
            KeyIcon.EMOJI -> drawEmoji(canvas, centerX, centerY, half)
        }
    }

    private fun drawShiftArrow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        h: Float,
        filled: Boolean,
        underline: Boolean,
        dot: Boolean,
    ) {
        val topY = cy - h * 0.85f
        val midY = cy + h * 0.02f
        val bottomY = if (underline || dot) cy + h * 0.54f else cy + h * 0.72f
        val outerW = h * 0.86f
        val stemW = h * 0.38f

        path.reset()
        path.moveTo(cx, topY)
        path.lineTo(cx + outerW, midY)
        path.lineTo(cx + stemW, midY)
        path.lineTo(cx + stemW, bottomY)
        path.lineTo(cx - stemW, bottomY)
        path.lineTo(cx - stemW, midY)
        path.lineTo(cx - outerW, midY)
        path.close()

        canvas.drawPath(path, if (filled) fillPaint else strokePaint)

        if (underline) {
            val lineY = cy + h * 0.86f
            canvas.drawLine(cx - stemW * 1.45f, lineY, cx + stemW * 1.45f, lineY, strokePaint)
        } else if (dot) {
            canvas.drawCircle(cx, cy + h * 0.84f, h * 0.13f, fillPaint)
        }
    }

    private fun drawBackspace(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val left = cx - h * 0.95f
        val right = cx + h * 0.92f
        val top = cy - h * 0.62f
        val bottom = cy + h * 0.62f
        val tipX = left + h * 0.48f

        path.reset()
        path.moveTo(left, cy)
        path.lineTo(tipX, top)
        path.lineTo(right, top)
        path.lineTo(right, bottom)
        path.lineTo(tipX, bottom)
        path.close()
        canvas.drawPath(path, strokePaint)

        val xCenter = (tipX + right) * 0.52f
        val r = h * 0.28f
        canvas.drawLine(xCenter - r, cy - r, xCenter + r, cy + r, strokePaint)
        canvas.drawLine(xCenter + r, cy - r, xCenter - r, cy + r, strokePaint)
    }

    private fun drawEnterNewline(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val right = cx + h * 0.78f
        val left = cx - h * 0.78f
        val top = cy - h * 0.45f
        val bottom = cy + h * 0.35f
        val head = h * 0.32f

        path.reset()
        path.moveTo(right, top)
        path.lineTo(right, bottom)
        path.lineTo(left, bottom)
        canvas.drawPath(path, strokePaint)

        path.reset()
        path.moveTo(left + head, bottom - head)
        path.lineTo(left, bottom)
        path.lineTo(left + head, bottom + head)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawSearch(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val radius = h * 0.52f
        val circleX = cx - h * 0.16f
        val circleY = cy - h * 0.16f
        canvas.drawCircle(circleX, circleY, radius, strokePaint)
        canvas.drawLine(
            circleX + radius * 0.72f,
            circleY + radius * 0.72f,
            cx + h * 0.78f,
            cy + h * 0.78f,
            strokePaint,
        )
    }

    private fun drawSend(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        path.reset()
        path.moveTo(cx - h * 0.80f, cy - h * 0.65f)
        path.lineTo(cx + h * 0.85f, cy)
        path.lineTo(cx - h * 0.80f, cy + h * 0.65f)
        path.lineTo(cx - h * 0.42f, cy)
        path.close()
        canvas.drawPath(path, strokePaint)
    }

    private fun drawCheck(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        path.reset()
        path.moveTo(cx - h * 0.70f, cy + h * 0.05f)
        path.lineTo(cx - h * 0.18f, cy + h * 0.56f)
        path.lineTo(cx + h * 0.76f, cy - h * 0.48f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawForwardArrow(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val left = cx - h * 0.72f
        val right = cx + h * 0.72f
        val head = h * 0.40f
        canvas.drawLine(left, cy, right, cy, strokePaint)
        path.reset()
        path.moveTo(right - head, cy - head)
        path.lineTo(right, cy)
        path.lineTo(right - head, cy + head)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawChevron(canvas: Canvas, cx: Float, cy: Float, h: Float, left: Boolean) {
        val dx = h * 0.42f
        val dy = h * 0.68f
        path.reset()
        if (left) {
            path.moveTo(cx + dx, cy - dy)
            path.lineTo(cx - dx, cy)
            path.lineTo(cx + dx, cy + dy)
        } else {
            path.moveTo(cx - dx, cy - dy)
            path.lineTo(cx + dx, cy)
            path.lineTo(cx - dx, cy + dy)
        }
        canvas.drawPath(path, strokePaint)
    }

    private fun drawMicrophone(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val capW = h * 0.34f
        val capTop = cy - h * 0.84f
        val capBottom = cy + h * 0.14f
        rect.set(cx - capW, capTop, cx + capW, capBottom)
        canvas.drawRoundRect(rect, capW, capW, fillPaint)

        val arcW = h * 0.60f
        rect.set(cx - arcW, cy - h * 0.32f, cx + arcW, cy + h * 0.38f)
        canvas.drawArc(rect, 0f, 180f, false, strokePaint)

        val standTop = cy + h * 0.38f
        val standBottom = cy + h * 0.78f
        canvas.drawLine(cx, standTop, cx, standBottom, strokePaint)
        canvas.drawLine(cx - h * 0.42f, standBottom, cx + h * 0.42f, standBottom, strokePaint)
    }

    private fun drawClipboard(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val boardW = h * 0.72f
        val boardTop = cy - h * 0.60f
        val boardBottom = cy + h * 0.84f
        val corner = h * 0.18f
        rect.set(cx - boardW, boardTop, cx + boardW, boardBottom)
        canvas.drawRoundRect(rect, corner, corner, strokePaint)

        val clipW = h * 0.36f
        val clipTop = cy - h * 0.84f
        val clipBottom = cy - h * 0.46f
        rect.set(cx - clipW, clipTop, cx + clipW, clipBottom)
        canvas.drawRoundRect(rect, corner * 0.7f, corner * 0.7f, fillPaint)

        // Two subtle lines inside the clipboard page
        val lineW = h * 0.42f
        canvas.drawLine(cx - lineW, cy - h * 0.06f, cx + lineW, cy - h * 0.06f, strokePaint)
        canvas.drawLine(cx - lineW, cy + h * 0.34f, cx + lineW * 0.65f, cy + h * 0.34f, strokePaint)
    }

    private fun drawEmoji(canvas: Canvas, cx: Float, cy: Float, h: Float) {
        val radius = h * 0.84f
        canvas.drawCircle(cx, cy, radius, strokePaint)
        val eyeOffsetX = h * 0.30f
        val eyeY = cy - h * 0.22f
        canvas.drawCircle(cx - eyeOffsetX, eyeY, h * 0.11f, fillPaint)
        canvas.drawCircle(cx + eyeOffsetX, eyeY, h * 0.11f, fillPaint)

        val smileR = h * 0.46f
        rect.set(cx - smileR, cy - smileR * 0.4f, cx + smileR, cy + smileR * 0.95f)
        canvas.drawArc(rect, 18f, 144f, false, strokePaint)
    }
}
