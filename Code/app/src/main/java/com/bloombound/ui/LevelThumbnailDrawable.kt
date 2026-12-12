package com.bloombound.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.bloombound.entities.Flower
import com.bloombound.levels.LevelData
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A painted picture of a level's real board, shown on the map in place of its number.
 * The bed colour follows the chapter, so the map reads at a glance.
 */
class LevelThumbnailDrawable(private val level: LevelData) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()
    private val rockKeys = level.obstacles.map { it.key() }.toHashSet()
    private val harmonyKeys = HashSet<String>()
    private val petalByKey = HashMap<String, Int>()
    private val centerByKey = HashMap<String, Int>()
    private val bedColor = when (level.chapter) {
        "First Sprouts" -> Color.parseColor("#DDEBC8")
        "Harmony Buds" -> Color.parseColor("#F6DDE6")
        "Stony Ground" -> Color.parseColor("#E4E0D4")
        "Tangled Trellis" -> Color.parseColor("#CFE6D2")
        else -> Color.parseColor("#F5E7B8")
    }

    init {
        level.flowers.forEachIndexed { idx, spec ->
            val flower: Flower = Flower.create(spec.coord, level.id, idx, spec.requiredGroupSize)
            val key = spec.coord.key()
            petalByKey[key] = flower.petalColor
            centerByKey[key] = flower.centerColor
            if (spec.requiredGroupSize != null) harmonyKeys.add(key)
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val pad = w * 0.07f

        paint.color = bedColor
        oval.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        canvas.drawRoundRect(oval, w * 0.12f, w * 0.12f, paint)

        val cell = min((w - pad * 2f) / level.cols, (h - pad * 2f) / level.rows)
        val left = b.left + (w - cell * level.cols) / 2f
        val top = b.top + (h - cell * level.rows) / 2f
        val half = cell * 0.46f

        for (r in 0 until level.rows) {
            for (c in 0 until level.cols) {
                val key = "$c,$r"
                val cx = left + (c + 0.5f) * cell
                val cy = top + (r + 0.5f) * cell

                if (rockKeys.contains(key)) {
                    drawBlob(canvas, cx, cy, half, Color.parseColor("#8B8880"))
                    drawBlob(canvas, cx - half * 0.15f, cy - half * 0.2f, half * 0.55f, Color.parseColor("#A9A69C"))
                } else {
                    val petal = petalByKey[key] ?: Color.WHITE
                    paint.color = petal
                    for (p in 0 until 5) {
                        val a = p * 2.0 * PI / 5.0
                        canvas.drawCircle(
                            cx + cos(a).toFloat() * half * 0.55f,
                            cy + sin(a).toFloat() * half * 0.55f,
                            half * 0.48f,
                            paint
                        )
                    }
                    paint.color = centerByKey[key] ?: petal
                    canvas.drawCircle(cx, cy, half * 0.30f, paint)
                    if (harmonyKeys.contains(key)) {
                        paint.color = Color.WHITE
                        canvas.drawCircle(cx + half * 0.8f, cy + half * 0.8f, half * 0.26f, paint)
                    }
                }
            }
        }
    }

    private fun drawBlob(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        paint.color = color
        oval.set(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.8f)
        canvas.drawOval(oval, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
