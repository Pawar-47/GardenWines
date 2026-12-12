package com.bloombound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** Material-style icons from the design, drawn on canvas so no icon assets are needed. */
class BloomIconView(
    context: Context,
    private val kind: Kind,
    color: Int = Style.PARCHMENT_INK
) : View(context) {

    enum class Kind {
        HOME, PAUSE, PLAY, GRID, FLOWER, GEAR, HELP, LOOP, LEAF, BULB,
        SEARCH, UNDO, REFRESH, LOCK, STAR, FORWARD, ADD
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val oval = RectF()

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        val unit = size / 24f
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(unit, unit)
        paint.strokeWidth = 2f
        when (kind) {
            Kind.HOME -> drawHome(canvas)
            Kind.PAUSE -> drawPause(canvas)
            Kind.PLAY -> drawPlay(canvas)
            Kind.GRID -> drawGrid(canvas)
            Kind.FLOWER -> drawFlower(canvas)
            Kind.GEAR -> drawGear(canvas)
            Kind.HELP -> drawHelp(canvas)
            Kind.LOOP -> drawLoop(canvas)
            Kind.LEAF -> drawLeaf(canvas)
            Kind.BULB -> drawBulb(canvas)
            Kind.SEARCH -> drawSearch(canvas)
            Kind.UNDO -> drawUndo(canvas, mirror = false)
            Kind.REFRESH -> drawUndo(canvas, mirror = true)
            Kind.LOCK -> drawLock(canvas)
            Kind.STAR -> drawStar(canvas)
            Kind.FORWARD -> drawForward(canvas)
            Kind.ADD -> drawAdd(canvas)
        }
        canvas.restore()
    }

    private fun drawHome(canvas: Canvas) {
        path.reset()
        path.moveTo(3f, 11f)
        path.lineTo(12f, 3.5f)
        path.lineTo(21f, 11f)
        canvas.drawPath(path, paint)
        oval.set(6f, 11f, 18f, 21f)
        canvas.drawRoundRect(oval, 1.5f, 1.5f, paint)
        canvas.drawRect(10.5f, 15.5f, 13.5f, 21f, paint)
    }

    private fun drawPause(canvas: Canvas) {
        fill.color = paint.color
        oval.set(7.5f, 5f, 10.5f, 19f)
        canvas.drawRoundRect(oval, 1.2f, 1.2f, fill)
        oval.set(13.5f, 5f, 16.5f, 19f)
        canvas.drawRoundRect(oval, 1.2f, 1.2f, fill)
    }

    private fun drawPlay(canvas: Canvas) {
        fill.color = paint.color
        path.reset()
        path.moveTo(8f, 5f)
        path.lineTo(19f, 12f)
        path.lineTo(8f, 19f)
        path.close()
        canvas.drawPath(path, fill)
    }

    private fun drawGrid(canvas: Canvas) {
        fill.color = paint.color
        for (row in 0 until 2) {
            for (col in 0 until 2) {
                oval.set(4f + col * 9f, 4f + row * 9f, 11f + col * 9f, 11f + row * 9f)
                canvas.drawRoundRect(oval, 1.8f, 1.8f, fill)
            }
        }
    }

    private fun drawFlower(canvas: Canvas) {
        fill.color = paint.color
        for (i in 0 until 5) {
            val a = Math.toRadians((i * 72 - 90).toDouble())
            canvas.drawCircle(
                12f + (Math.cos(a) * 6.4).toFloat(),
                12f + (Math.sin(a) * 6.4).toFloat(),
                4.6f,
                fill
            )
        }
        fill.color = Style.GOLD_SHINE
        canvas.drawCircle(12f, 12f, 3.2f, fill)
    }

    private fun drawGear(canvas: Canvas) {
        for (i in 0 until 6) {
            canvas.save()
            canvas.rotate(i * 60f, 12f, 12f)
            oval.set(10.4f, 2.4f, 13.6f, 6.4f)
            canvas.drawRoundRect(oval, 1f, 1f, fill.apply { color = paint.color })
            canvas.restore()
        }
        canvas.drawCircle(12f, 12f, 7.4f, paint)
        fill.color = Style.PARCHMENT
        canvas.drawCircle(12f, 12f, 3f, fill)
    }

    private fun drawHelp(canvas: Canvas) {
        canvas.drawCircle(12f, 12f, 9f, paint)
        path.reset()
        path.moveTo(9f, 9.6f)
        path.cubicTo(9f, 6.6f, 15f, 6.4f, 15f, 10.2f)
        path.cubicTo(15f, 12.6f, 12f, 12.4f, 12f, 14.6f)
        canvas.drawPath(path, paint)
        fill.color = paint.color
        canvas.drawCircle(12f, 17.6f, 1.2f, fill)
    }

    private fun drawLoop(canvas: Canvas) {
        oval.set(4f, 4f, 20f, 20f)
        canvas.drawArc(oval, 40f, 280f, false, paint)
        fill.color = paint.color
        path.reset()
        path.moveTo(18.6f, 3.4f)
        path.lineTo(21.6f, 8.2f)
        path.lineTo(16.2f, 8.6f)
        path.close()
        canvas.drawPath(path, fill)
    }

    private fun drawLeaf(canvas: Canvas) {
        path.reset()
        path.moveTo(4f, 19f)
        path.cubicTo(4f, 9f, 12f, 4f, 20f, 4f)
        path.cubicTo(20f, 14f, 12f, 19f, 4f, 19f)
        path.close()
        fill.color = paint.color
        canvas.drawPath(path, fill)
        paint.color = Style.PARCHMENT
        path.reset()
        path.moveTo(5f, 19f)
        path.lineTo(18f, 6f)
        canvas.drawPath(path, paint)
    }

    private fun drawBulb(canvas: Canvas) {
        oval.set(8f, 8f, 16f, 17f)
        canvas.drawOval(oval, paint)
        canvas.drawLine(9f, 16f, 9f, 20f, paint)
        canvas.drawLine(12f, 17f, 12f, 21f, paint)
        canvas.drawLine(15f, 16f, 15f, 20f, paint)
        canvas.drawLine(8f, 20f, 16f, 20f, paint)
        canvas.drawLine(12f, 8f, 12f, 3.5f, paint)
    }

    private fun drawSearch(canvas: Canvas) {
        canvas.drawCircle(10.5f, 10.5f, 6.4f, paint)
        canvas.drawLine(15.2f, 15.2f, 20.5f, 20.5f, paint)
    }

    private fun drawUndo(canvas: Canvas, mirror: Boolean) {
        canvas.save()
        if (mirror) {
            canvas.scale(-1f, 1f, 12f, 12f)
        }
        oval.set(5f, 5f, 19f, 19f)
        canvas.drawArc(oval, 200f, 220f, false, paint)
        fill.color = paint.color
        path.reset()
        path.moveTo(4.6f, 12.4f)
        path.lineTo(9.4f, 9.4f)
        path.lineTo(9.6f, 14.8f)
        path.close()
        canvas.drawPath(path, fill)
        canvas.restore()
    }

    private fun drawLock(canvas: Canvas) {
        oval.set(7.5f, 4f, 16.5f, 14f)
        canvas.drawArc(oval, 180f, 180f, false, paint)
        fill.color = paint.color
        oval.set(5.5f, 11f, 18.5f, 21f)
        canvas.drawRoundRect(oval, 2f, 2f, fill)
    }

    private fun drawStar(canvas: Canvas) {
        fill.color = paint.color
        path.reset()
        for (i in 0 until 10) {
            val a = Math.toRadians((i * 36 - 90).toDouble())
            val r = if (i % 2 == 0) 9.4f else 4.2f
            val px = 12f + (Math.cos(a) * r).toFloat()
            val py = 12f + (Math.sin(a) * r).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, fill)
    }

    private fun drawForward(canvas: Canvas) {
        paint.strokeWidth = 2.2f
        canvas.drawLine(4f, 12f, 19f, 12f, paint)
        path.reset()
        path.moveTo(13f, 5.5f)
        path.lineTo(20f, 12f)
        path.lineTo(13f, 18.5f)
        canvas.drawPath(path, paint)
    }

    private fun drawAdd(canvas: Canvas) {
        paint.strokeWidth = 2.4f
        canvas.drawLine(12f, 5f, 12f, 19f, paint)
        canvas.drawLine(5f, 12f, 19f, 12f, paint)
    }

    fun tint(color: Int) {
        paint.color = color
        invalidate()
    }
}
