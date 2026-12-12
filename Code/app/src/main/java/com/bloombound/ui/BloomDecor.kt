package com.bloombound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** The white daisy cluster used on the board frame and the play button. */
class DaisyView(context: Context, private val petals: Int = 5) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        val unit = size / 24f
        canvas.save()
        canvas.scale(unit, unit)
        fill.color = Color.WHITE
        stroke.color = Style.PARCHMENT_EDGE
        for (i in 0 until petals) {
            val a = Math.toRadians((i * 360.0 / petals - 90))
            canvas.drawCircle(
                12f + (Math.cos(a) * 5.6).toFloat(),
                12f + (Math.sin(a) * 5.6).toFloat(),
                4.2f,
                fill
            )
            canvas.drawCircle(
                12f + (Math.cos(a) * 5.6).toFloat(),
                12f + (Math.sin(a) * 5.6).toFloat(),
                4.2f,
                stroke
            )
        }
        fill.color = Style.GOLD_SHINE
        canvas.drawCircle(12f, 12f, 3.2f, fill)
        canvas.restore()
    }
}

/** The leafy vine crest that sits over the title plaque. */
class VineCrestView(context: Context) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        canvas.save()
        canvas.scale(w / 160f, h / 56f)

        stroke.color = Style.LEAF_DEEP
        stroke.strokeWidth = 5f
        path.reset()
        path.moveTo(22f, 46f)
        path.cubicTo(40f, 28f, 60f, 22f, 80f, 26f)
        path.cubicTo(100f, 22f, 120f, 28f, 138f, 46f)
        canvas.drawPath(path, stroke)

        stroke.strokeWidth = 2f
        fill.color = Style.LEAF_BRIGHT
        oval.set(33f, 24f, 55f, 36f)
        canvas.save()
        canvas.rotate(-24f, 44f, 30f)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, stroke)
        canvas.restore()
        fill.color = Style.LEAF_GLOW
        oval.set(53f, 19f, 71f, 29f)
        canvas.save()
        canvas.rotate(-12f, 62f, 24f)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, stroke)
        canvas.restore()
        fill.color = Style.LEAF_BRIGHT
        oval.set(105f, 24f, 127f, 36f)
        canvas.save()
        canvas.rotate(24f, 116f, 30f)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, stroke)
        canvas.restore()
        fill.color = Style.LEAF_GLOW
        oval.set(89f, 19f, 107f, 29f)
        canvas.save()
        canvas.rotate(12f, 98f, 24f)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, stroke)
        canvas.restore()

        BloomFlower.drawNode(
            canvas,
            cx = 80f,
            cy = 26f,
            radius = 18f,
            locked = false,
            number = "",
            textPaint = Paint(Paint.ANTI_ALIAS_FLAG),
            starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        )
        canvas.restore()
    }
}

/** The monarch butterfly accent from the home screen. */
class MonarchView(context: Context) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        canvas.save()
        canvas.scale(size / 80f, size / 68f)

        stroke.color = Style.ON_SURFACE
        fill.color = Color.parseColor("#ED9746")
        for (side in 0 until 2) {
            canvas.save()
            if (side == 1) canvas.scale(-1f, 1f, 40f, 34f)
            path.reset()
            path.moveTo(38f, 34f)
            path.cubicTo(24f, 10f, 4f, 8f, 8f, 28f)
            path.cubicTo(10f, 38f, 26f, 40f, 38f, 36f)
            path.close()
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
            fill.color = Style.GOLD_SHINE
            path.reset()
            path.moveTo(38f, 38f)
            path.cubicTo(24f, 40f, 12f, 52f, 22f, 60f)
            path.cubicTo(30f, 65f, 36f, 52f, 38f, 40f)
            path.close()
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
            canvas.restore()
        }
        fill.color = Style.ON_SURFACE
        oval.set(37f, 22f, 43f, 50f)
        canvas.drawOval(oval, fill)
        stroke.strokeWidth = 2f
        path.reset()
        path.moveTo(38f, 22f)
        path.quadTo(32f, 14f, 28f, 15f)
        canvas.drawPath(path, stroke)
        path.reset()
        path.moveTo(42f, 22f)
        path.quadTo(48f, 14f, 52f, 15f)
        canvas.drawPath(path, stroke)
        canvas.restore()
    }
}

/** A gold-filled title with a carved wood outline, as on the design's sign. */
class PlaqueTitleView(context: Context, private val text: String, private val textSizeSp: Float = 32f) : View(context) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Style.GOLD_SHINE
        typeface = Style.display(context)
        textAlign = Paint.Align.CENTER
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Style.WOOD_DARK
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        typeface = Style.display(context)
        textAlign = Paint.Align.CENTER
    }

    init {
        fillPaint.textSize = Style.textSize(context, textSizeSp)
        strokePaint.textSize = fillPaint.textSize
        strokePaint.strokeWidth = Style.dp(context, 3.5f).toFloat()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = (fillPaint.textSize * 1.5f).toInt()
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height)
    }

    override fun onDraw(canvas: Canvas) {
        val y = height * 0.72f
        canvas.drawText(text, width / 2f, y + Style.dp(context, 2f), strokePaint)
        canvas.drawText(text, width / 2f, y, strokePaint)
        canvas.drawText(text, width / 2f, y, fillPaint)
    }
}
