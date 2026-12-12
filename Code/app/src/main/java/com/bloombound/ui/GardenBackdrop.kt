package com.bloombound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A hand-painted garden backdrop used behind every screen: warm sky, low sun,
 * rolling hedges, dense flowering borders and drifting petals.
 *
 * Everything is generated procedurally with a fixed seed so the scene is stable
 * between frames, and it re-tessellates only when its bounds change.
 */
class GardenBackdropDrawable(
    private val context: Context,
    private val variant: Int = 0
) : Drawable() {

    private val density = context.resources.displayMetrics.density

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val oval = RectF()

    private var cachedW = 0f
    private var cachedH = 0f

    private class Sprig(
        val x: Float,
        val baseY: Float,
        val height: Float,
        val lean: Float,
        val hue: Int,
        val blossoms: Int
    )

    private class Petal(val x: Float, val y: Float, val r: Float, val color: Int, val spin: Float)

    private val sprigs = ArrayList<Sprig>()
    private val petals = ArrayList<Petal>()

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        super.onBoundsChange(bounds)
        if (bounds.width() != cachedW.toInt() || bounds.height() != cachedH.toInt()) {
            cachedW = bounds.width().toFloat()
            cachedH = bounds.height().toFloat()
            buildScene()
        }
    }

    private fun buildScene() {
        sprigs.clear()
        petals.clear()
        val w = cachedW
        val h = cachedH
        if (w <= 0f || h <= 0f) return

        var seed = 0x5EEDL + variant * 977L
        fun next(): Float {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            return ((seed ushr 33).toFloat() / 2147483647f).coerceIn(0f, 1f)
        }

        val hues = intArrayOf(
            Color.parseColor("#2F7A45"),
            Color.parseColor("#3E9152"),
            Color.parseColor("#57A860"),
            Color.parseColor("#6FBE6C")
        )

        // Dense flowering hedge along the bottom edge.
        val bottomCount = (w / (26f * density)).toInt().coerceIn(10, 34)
        for (i in 0 until bottomCount) {
            val x = (i + next() * 0.9f) / bottomCount * w
            sprigs.add(
                Sprig(
                    x = x,
                    baseY = h + 4f * density,
                    height = (52f + next() * 74f) * density,
                    lean = (next() - 0.5f) * 0.55f,
                    hue = hues[(next() * hues.size).toInt().coerceIn(0, hues.size - 1)],
                    blossoms = 1 + (next() * 3f).toInt()
                )
            )
        }

        // Side clusters framing the play area.
        val sideCount = (h / (120f * density)).toInt().coerceIn(3, 8)
        for (i in 0 until sideCount) {
            val y = (i + next() * 0.7f) / sideCount * h
            sprigs.add(
                Sprig(
                    x = -6f * density,
                    baseY = y,
                    height = (40f + next() * 40f) * density,
                    lean = 0.35f,
                    hue = hues[(next() * hues.size).toInt().coerceIn(0, hues.size - 1)],
                    blossoms = if (next() > 0.55f) 1 else 0
                )
            )
            sprigs.add(
                Sprig(
                    x = w + 6f * density,
                    baseY = y + 18f * density,
                    height = (36f + next() * 44f) * density,
                    lean = -0.35f,
                    hue = hues[(next() * hues.size).toInt().coerceIn(0, hues.size - 1)],
                    blossoms = if (next() > 0.6f) 1 else 0
                )
            )
        }

        // Drifting petals and pollen motes in the light.
        val petalCount = (w * h / (34000f * density)).toInt().coerceIn(8, 26)
        for (i in 0 until petalCount) {
            petals.add(
                Petal(
                    x = next() * w,
                    y = next() * h * 0.82f,
                    r = (2.2f + next() * 4.2f) * density,
                    color = Style.accentFor(i) and 0x00FFFFFF or 0x55000000,
                    spin = next() * 360f
                )
            )
        }
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        if (w != cachedW || h != cachedH) {
            cachedW = w
            cachedH = h
            buildScene()
        }

        canvas.save()
        canvas.clipRect(b)

        // 1. Sky wash
        skyPaint.shader = LinearGradient(
            b.left.toFloat(), b.top.toFloat(), b.left.toFloat(), b.bottom.toFloat(),
            intArrayOf(
                Color.parseColor("#FFF6DF"),
                Color.parseColor("#FBEFD9"),
                Color.parseColor("#EAF2DC"),
                Color.parseColor("#D6EBCF")
            ),
            floatArrayOf(0f, 0.4f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(b, skyPaint)
        skyPaint.shader = null

        // 2. Low sun
        val sunX = b.left + w * 0.5f
        val sunY = b.top + h * 0.24f
        glowPaint.shader = RadialGradient(
            sunX, sunY, h * 0.5f,
            Color.argb(120, 255, 226, 150),
            Color.argb(0, 255, 226, 150),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sunX, sunY, h * 0.5f, glowPaint)
        glowPaint.shader = null

        // 3. Rolling hedges in three depth planes
        drawHill(canvas, b, w, h, 0.72f, 0.055f, Color.parseColor("#B7DCA8"), 0f)
        drawHill(canvas, b, w, h, 0.80f, 0.075f, Color.parseColor("#8FC98A"), 40f)
        drawHill(canvas, b, w, h, 0.88f, 0.05f, Color.parseColor("#6DB474"), 90f)

        // 4. Foliage and blossoms
        for (s in sprigs) {
            drawSprig(canvas, s)
        }

        // 5. Drifting petals
        for (p in petals) {
            petalPaint.shader = null
            petalPaint.color = p.color
            oval.set(p.x - p.r, p.y - p.r * 0.62f, p.x + p.r, p.y + p.r * 0.62f)
            canvas.save()
            canvas.rotate(p.spin, p.x, p.y)
            canvas.drawOval(oval, petalPaint)
            canvas.restore()
        }

        // 6. Warm vignette to settle the composition
        glowPaint.shader = RadialGradient(
            b.left + w * 0.5f, b.top + h * 0.46f, maxOf(w, h) * 0.72f,
            Color.argb(0, 90, 120, 70),
            Color.argb(46, 74, 96, 58),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(b, glowPaint)
        glowPaint.shader = null

        canvas.restore()
    }

    private fun drawHill(
        canvas: Canvas,
        b: android.graphics.Rect,
        w: Float,
        h: Float,
        baseFrac: Float,
        ampFrac: Float,
        color: Int,
        phase: Float
    ) {
        path.reset()
        val baseY = b.top + h * baseFrac
        path.moveTo(b.left.toFloat(), b.bottom.toFloat())
        path.lineTo(b.left.toFloat(), baseY)
        val steps = 24
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = b.left + w * t
            val y = baseY - sin(t * PI * 2.0 + phase * 0.017).toFloat() * h * ampFrac * 0.5f
            path.lineTo(x, y)
        }
        path.lineTo(b.right.toFloat(), b.bottom.toFloat())
        path.close()
        hillPaint.shader = null
        hillPaint.color = color
        canvas.drawPath(path, hillPaint)
    }

    private fun drawSprig(canvas: Canvas, s: Sprig) {
        val topX = s.x + s.lean * s.height
        val topY = s.baseY - s.height

        // Stem
        path.reset()
        path.moveTo(s.x, s.baseY)
        path.quadTo(s.x + s.lean * s.height * 0.4f, s.baseY - s.height * 0.55f, topX, topY)
        leafPaint.shader = null
        leafPaint.style = Paint.Style.STROKE
        leafPaint.strokeCap = Paint.Cap.ROUND
        leafPaint.strokeWidth = 3.1f * density
        leafPaint.color = s.hue
        canvas.drawPath(path, leafPaint)

        // Leaves along the stem
        leafPaint.style = Paint.Style.FILL
        val leaves = 3
        for (i in 1..leaves) {
            val t = i.toFloat() / (leaves + 1)
            val lx = s.x + (topX - s.x) * t
            val ly = s.baseY + (topY - s.baseY) * t
            val side = if (i % 2 == 0) 1f else -1f
            val size = s.height * (0.20f - i * 0.025f)
            drawLeaf(canvas, lx, ly, side * 46f + s.lean * 18f, size, s.hue)
        }

        // Blossoms clustered at the crown
        for (i in 0 until s.blossoms) {
            val angle = (i.toFloat() / maxOf(s.blossoms, 1)) * PI * 1.4 + 0.6
            val bx = topX + cos(angle).toFloat() * 7f * density
            val by = topY + sin(angle).toFloat() * 7f * density
            drawBlossom(canvas, bx, by, (5.4f + i * 0.8f) * density, Style.accentFor(i + variant))
        }
    }

    private fun drawLeaf(canvas: Canvas, x: Float, y: Float, angleDeg: Float, size: Float, color: Int) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        path.reset()
        path.moveTo(0f, 0f)
        path.quadTo(size * 0.6f, -size * 0.55f, size * 1.25f, 0f)
        path.quadTo(size * 0.6f, size * 0.55f, 0f, 0f)
        leafPaint.color = color
        canvas.drawPath(path, leafPaint)
        leafPaint.color = Color.argb(70, 255, 255, 255)
        path.reset()
        path.moveTo(0f, 0f)
        path.quadTo(size * 0.6f, -size * 0.55f, size * 1.25f, 0f)
        path.lineTo(0f, 0f)
        canvas.drawPath(path, leafPaint)
        canvas.restore()
    }

    private fun drawBlossom(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        petalPaint.shader = null
        petalPaint.color = color
        for (p in 0 until 5) {
            val a = p * (2.0 * PI / 5.0)
            canvas.drawCircle(
                x + cos(a).toFloat() * r * 0.72f,
                y + sin(a).toFloat() * r * 0.72f,
                r * 0.56f,
                petalPaint
            )
        }
        petalPaint.color = Color.parseColor("#FFF0B8")
        canvas.drawCircle(x, y, r * 0.42f, petalPaint)
    }

    override fun setAlpha(alpha: Int) {
        skyPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        skyPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
}
