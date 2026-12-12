package com.bloombound.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * The BloomBound flower: a stem with two lush leaves, two back petals, the tulip
 * cup and its gold core, drawn exactly as the design's 48x48 flower.
 */
object BloomFlower {

    data class Palette(val main: Int, val light: Int, val dark: Int, val core: Int)

    val PINK = Palette(0xFFF55690.toInt(), 0xFFFF84AA.toInt(), 0xFFAF1C5B.toInt(), 0xFFFFD84D.toInt())
    val PURPLE = Palette(0xFF9B4DCA.toInt(), 0xFFC77DFF.toInt(), 0xFF5A189A.toInt(), 0xFFFFD84D.toInt())
    val YELLOW = Palette(0xFFED9746.toInt(), 0xFFFFD84D.toInt(), 0xFFAF6515.toInt(), 0xFFFFF8F5.toInt())
    val BLUE = Palette(0xFF38A3F1.toInt(), 0xFF7CC6FE.toInt(), 0xFF1B6CA8.toInt(), 0xFFFFD84D.toInt())
    val MAGENTA = Palette(0xFFE03E8C.toInt(), 0xFFFF84AA.toInt(), 0xFF8E0046.toInt(), 0xFFFFD84D.toInt())

    val ALL = listOf(PINK, PURPLE, YELLOW, BLUE, MAGENTA)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    /**
     * Draws one blossom centred at (cx, cy). The design box is 48 units, so [size]
     * is the height of a fully bloomed flower.
     */
    fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        palette: Palette,
        open: Float,
        glow: Boolean = false
    ) {
        val o = open.coerceIn(0f, 1f)
        val unit = size / 48f
        val scale = 0.78f + 0.36f * o

        if (glow) {
            fill.shader = null
            fill.color = Color.argb(90, Color.red(Style.GOLD_SHINE), Color.green(Style.GOLD_SHINE), Color.blue(Style.GOLD_SHINE))
            canvas.drawCircle(cx, cy, size * 0.62f, fill)
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(unit * scale, unit * scale)
        canvas.translate(-24f, -24f)

        // Stem and lush leaves
        stroke.color = Style.LEAF_DEEP
        stroke.strokeWidth = 3.5f
        canvas.drawLine(24f, 31f, 24f, 44f, stroke)
        fill.color = Style.LEAF_BRIGHT
        stroke.strokeWidth = 1.5f
        leaf(canvas, 14f, 38f, -28f)
        leaf(canvas, 34f, 38f, 28f)

        if (o < 0.35f) {
            // A closed bud: a narrow green cup with a blush of petal colour
            fill.color = Style.LEAF_BRIGHT
            stroke.color = Style.LEAF_DEEP
            stroke.strokeWidth = 1.6f
            path.reset()
            path.moveTo(24f, 12f)
            path.cubicTo(18f, 18f, 17f, 27f, 22f, 33f)
            path.lineTo(26f, 33f)
            path.cubicTo(31f, 27f, 30f, 18f, 24f, 12f)
            path.close()
            canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)

            fill.color = palette.main
            path.reset()
            path.moveTo(24f, 15f)
            path.cubicTo(21f, 20f, 21f, 26f, 24f, 30f)
            path.cubicTo(27f, 26f, 27f, 20f, 24f, 15f)
            path.close()
            canvas.drawPath(path, fill)
            canvas.restore()
            return
        }

        // Back petals
        fill.color = palette.light
        stroke.color = palette.dark
        stroke.strokeWidth = 1.5f
        backPetal(canvas, left = true)
        backPetal(canvas, left = false)

        // Main cup
        fill.color = palette.main
        stroke.strokeWidth = 1.6f
        path.reset()
        path.moveTo(24f, 5f)
        path.cubicTo(15f, 11f, 12f, 22f, 18f, 31f)
        path.lineTo(24f, 33f)
        path.lineTo(30f, 31f)
        path.cubicTo(36f, 22f, 33f, 11f, 24f, 5f)
        path.close()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)

        // Specular highlight
        fill.color = Color.argb(
            180,
            Color.red(palette.light),
            Color.green(palette.light),
            Color.blue(palette.light)
        )
        canvas.save()
        canvas.translate(21f, 16f)
        canvas.rotate(-12f)
        oval.set(-2.5f, -5f, 2.5f, 5f)
        canvas.drawOval(oval, fill)
        canvas.restore()

        // Core
        fill.color = palette.core
        stroke.strokeWidth = 1f
        canvas.drawCircle(24f, 19f, 3.8f, fill)
        canvas.drawCircle(24f, 19f, 3.8f, stroke)

        canvas.restore()
    }

    /** The five-petal blossom used for map nodes and the objective banner. */
    fun drawNode(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        locked: Boolean,
        number: String,
        textPaint: Paint,
        starPaint: Paint
    ) {
        val petal = if (locked) Style.OUTLINE_VARIANT else Style.BLOSSOM_PINK
        val petalLight = if (locked) Style.OUTLINE_VARIANT else Style.BLOSSOM_LIGHT
        val petalDark = if (locked) Style.OUTLINE else Style.BLOSSOM_DARK
        val core = if (locked) Style.LOCKED else Color.parseColor("#D03974")

        fill.shader = null
        stroke.strokeWidth = radius * 0.14f
        stroke.color = petalDark
        val r = radius * 0.62f
        for (i in 0 until 5) {
            val a = Math.toRadians((i * 72 - 90).toDouble())
            val px = cx + (Math.cos(a) * radius * 0.42).toFloat()
            val py = cy + (Math.sin(a) * radius * 0.42).toFloat()
            fill.color = if (i % 2 == 0) petal else petalLight
            canvas.drawCircle(px, py, r, fill)
            canvas.drawCircle(px, py, r, stroke)
        }
        fill.color = core
        stroke.color = if (locked) Style.OUTLINE_VARIANT else Style.SURFACE
        canvas.drawCircle(cx, cy, radius * 0.46f, fill)
        canvas.drawCircle(cx, cy, radius * 0.46f, stroke)

        if (!locked) {
            textPaint.textSize = radius * 0.62f
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.typeface = TypefaceHolder.display
            canvas.drawText(number, cx, cy + radius * 0.23f, textPaint)
        } else {
            drawLock(canvas, cx, cy, radius * 0.34f)
        }
    }

    fun drawStars(canvas: Canvas, cx: Float, cy: Float, radius: Float, stars: Int, paint: Paint) {
        paint.color = Style.GOLD_SHINE
        paint.style = Paint.Style.FILL
        for (i in 0 until 3) {
            val px = cx + (i - 1) * radius * 0.34f
            val filled = i < stars
            paint.color = if (filled) Style.GOLD_SHINE else Color.argb(120, 255, 216, 77)
            drawStar(canvas, px, cy, radius * 0.15f, paint)
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        path.reset()
        for (i in 0 until 10) {
            val a = Math.toRadians((i * 36 - 90).toDouble())
            val rad = if (i % 2 == 0) r else r * 0.45f
            val px = cx + (Math.cos(a) * rad).toFloat()
            val py = cy + (Math.sin(a) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        paint.style = Paint.Style.FILL
        canvas.drawPath(path, paint)
    }

    private fun drawLock(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = Style.ON_SURFACE
        stroke.strokeWidth = r * 0.34f
        val shackle = RectF(cx - r * 0.55f, cy - r, cx + r * 0.55f, cy)
        canvas.drawArc(shackle, 180f, 180f, false, stroke)
        fill.color = Style.ON_SURFACE
        val body = RectF(cx - r * 0.8f, cy - r * 0.25f, cx + r * 0.8f, cy + r * 0.85f)
        canvas.drawRoundRect(body, r * 0.2f, r * 0.2f, fill)
    }

    private fun leaf(canvas: Canvas, x: Float, y: Float, angle: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angle)
        oval.set(-9f, -4.5f, 9f, 4.5f)
        canvas.drawOval(oval, fill)
        canvas.drawOval(oval, stroke)
        canvas.restore()
    }

    private fun backPetal(canvas: Canvas, left: Boolean) {
        path.reset()
        if (left) {
            path.moveTo(13f, 14f)
            path.cubicTo(8f, 19f, 10f, 29f, 19f, 32f)
            path.lineTo(24f, 27f)
            path.cubicTo(19f, 20f, 17f, 16f, 13f, 14f)
        } else {
            path.moveTo(35f, 14f)
            path.cubicTo(40f, 19f, 38f, 29f, 29f, 32f)
            path.lineTo(24f, 27f)
            path.cubicTo(29f, 20f, 31f, 16f, 35f, 14f)
        }
        path.close()
        canvas.drawPath(path, fill)
        canvas.drawPath(path, stroke)
    }

    /** The display face, set once by the first screen that needs it. */
    object TypefaceHolder {
        var display: android.graphics.Typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
}
