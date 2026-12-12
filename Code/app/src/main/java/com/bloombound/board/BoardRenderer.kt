package com.bloombound.board

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.bloombound.drawing.AppendStepResult
import com.bloombound.drawing.LoopValidator
import com.bloombound.drawing.PolygonGeometry
import com.bloombound.entities.Decoration
import com.bloombound.entities.DecorationKind
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerState
import com.bloombound.entities.FlowerVariety
import com.bloombound.entities.Obstacle
import com.bloombound.game.GameSession
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class BoardMetrics(
    val width: Float,
    val height: Float,
    val boardLeft: Float,
    val boardTop: Float,
    val cellSize: Float
)

data class PollenParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Int,
    var life: Float,
    var maxLife: Float
)

data class FloatingBanner(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Int,
    var life: Float = 0f,
    val maxLife: Float = 1.05f
)

data class FlashStroke(
    val points: List<GridPoint>,
    val isValid: Boolean,
    var progress: Float = 0f
)

class BoardRenderer {

    private val frameShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A4522")
        alpha = 38
    }
    private val frameStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C9B896")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val soilEvenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F2E7CE")
    }
    private val soilOddPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EADCC0")
    }
    private val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(46, 118, 100, 68)
        strokeWidth = 2.0f
    }
    private val meadowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(62, 96, 186, 104)
        style = Paint.Style.FILL
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val bannerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.argb(240, 252, 248, 238)
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(115, 62, 158, 88)
        strokeWidth = 5f
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }
    private val reusableRect = RectF()
    private val reusablePath = Path()
    private val vineMainPath = Path()
    private val vineBraidPath = Path()
    private val vineShadowPath = Path()

    fun computeMetrics(viewWidth: Int, viewHeight: Int, cols: Int, rows: Int): BoardMetrics {
        val size = min(viewWidth, viewHeight).toFloat().coerceAtLeast(200f)
        val padding = (size * 0.055f).coerceAtLeast(20f)
        val usable = size - padding * 2f
        val cellSize = usable / maxOf(cols, rows)
        val boardW = cellSize * cols
        val boardH = cellSize * rows
        return BoardMetrics(
            width = viewWidth.toFloat(),
            height = viewHeight.toFloat(),
            boardLeft = (viewWidth - boardW) / 2f,
            boardTop = (viewHeight - boardH) / 2f,
            cellSize = cellSize
        )
    }

    fun render(
        canvas: Canvas,
        metrics: BoardMetrics,
        session: GameSession,
        activePoints: List<GridPoint>,
        pointerX: Float?,
        pointerY: Float?,
        bloomProgressMap: Map<String, Float>,
        particles: List<PollenParticle>,
        banners: List<FloatingBanner>,
        flash: FlashStroke?
    ) {
        val cols = session.board.cols
        val rows = session.board.rows
        val boardW = metrics.cellSize * cols
        val boardH = metrics.cellSize * rows

        // 1. Warm planter tray
        val framePad = (metrics.cellSize * 0.17f).coerceAtLeast(14f)
        val fx = metrics.boardLeft - framePad
        val fy = metrics.boardTop - framePad
        val fw = boardW + framePad * 2f
        val fh = boardH + framePad * 2f

        reusableRect.set(fx, fy + 12f, fx + fw, fy + fh + 12f)
        canvas.drawRoundRect(reusableRect, 34f, 34f, frameShadowPaint)

        reusableRect.set(fx, fy, fx + fw, fy + fh)
        fillPaint.shader = LinearGradient(
            fx, fy, fx + fw, fy + fh,
            intArrayOf(
                Color.parseColor("#FFF9EC"),
                Color.parseColor("#F3E8D0"),
                Color.parseColor("#E2D3B0")
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(reusableRect, 34f, 34f, fillPaint)
        fillPaint.shader = null
        canvas.drawRoundRect(reusableRect, 34f, 34f, frameStrokePaint)

        // Rim highlight
        strokePaint.strokeWidth = 2f
        strokePaint.color = Color.argb(220, 255, 254, 246)
        reusableRect.set(fx + 2f, fy + 2f, fx + fw - 2f, fy + fh - 2f)
        canvas.drawRoundRect(reusableRect, 32f, 32f, strokePaint)

        // Rivets
        val rivetInset = (framePad * 0.42f).coerceAtLeast(9f)
        val rivets = floatArrayOf(
            fx + rivetInset, fy + rivetInset,
            fx + fw - rivetInset, fy + rivetInset,
            fx + rivetInset, fy + fh - rivetInset,
            fx + fw - rivetInset, fy + fh - rivetInset
        )
        for (idx in 0 until 8 step 2) {
            val rx = rivets[idx]
            val ry = rivets[idx + 1]
            fillPaint.color = Color.argb(100, 148, 128, 92)
            canvas.drawCircle(rx, ry, 4.4f, fillPaint)
            fillPaint.color = Color.argb(200, 255, 251, 238)
            canvas.drawCircle(rx - 1.2f, ry - 1.2f, 1.8f, fillPaint)
        }

        // 2. Soil bed
        canvas.save()
        reusablePath.reset()
        reusableRect.set(
            metrics.boardLeft,
            metrics.boardTop,
            metrics.boardLeft + boardW,
            metrics.boardTop + boardH
        )
        reusablePath.addRoundRect(reusableRect, 20f, 20f, Path.Direction.CW)
        canvas.clipPath(reusablePath)

        canvas.drawRect(
            metrics.boardLeft,
            metrics.boardTop,
            metrics.boardLeft + boardW,
            metrics.boardTop + boardH,
            soilEvenPaint
        )
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if ((c + r) % 2 == 1) {
                    val cx = metrics.boardLeft + c * metrics.cellSize
                    val cy = metrics.boardTop + r * metrics.cellSize
                    canvas.drawRect(cx, cy, cx + metrics.cellSize, cy + metrics.cellSize, soilOddPaint)
                }
            }
        }

        // Fine soil speckle so the ground never reads as flat colour.
        fillPaint.shader = null
        fillPaint.color = Color.argb(26, 122, 100, 62)
        var speckleSeed = 91L
        val speckleCount = (cols * rows * 9).coerceAtMost(420)
        for (i in 0 until speckleCount) {
            speckleSeed = (speckleSeed * 6364136223846793005L + 1442695040888963407L)
            val a = ((speckleSeed ushr 33).toFloat() / 2147483647f).coerceIn(0f, 1f)
            speckleSeed = (speckleSeed * 6364136223846793005L + 1442695040888963407L)
            val b = ((speckleSeed ushr 33).toFloat() / 2147483647f).coerceIn(0f, 1f)
            canvas.drawCircle(
                metrics.boardLeft + a * boardW,
                metrics.boardTop + b * boardH,
                1.1f + (i % 3) * 0.5f,
                fillPaint
            )
        }

        for (c in 1 until cols) {
            val x = metrics.boardLeft + c * metrics.cellSize
            canvas.drawLine(x, metrics.boardTop, x, metrics.boardTop + boardH, gridLinePaint)
        }
        for (r in 1 until rows) {
            val y = metrics.boardTop + r * metrics.cellSize
            canvas.drawLine(metrics.boardLeft, y, metrics.boardLeft + boardW, y, gridLinePaint)
        }

        // Completed loops tint the ground like tended beds
        for (loop in session.completedLoops) {
            if (loop.points.size >= 4) {
                reusablePath.reset()
                loop.points.forEachIndexed { idx, pt ->
                    val px = metrics.boardLeft + pt.x * metrics.cellSize
                    val py = metrics.boardTop + pt.y * metrics.cellSize
                    if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
                }
                reusablePath.close()
                canvas.drawPath(reusablePath, meadowFillPaint)
                strokePaint.strokeWidth = 2.4f
                strokePaint.color = Color.argb(66, 62, 148, 74)
                canvas.drawPath(reusablePath, strokePaint)
            }
        }

        // Recessed lip
        fillPaint.shader = LinearGradient(
            0f, metrics.boardTop, 0f, metrics.boardTop + 14f,
            Color.argb(40, 70, 58, 36),
            Color.argb(0, 70, 58, 36),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(metrics.boardLeft, metrics.boardTop, metrics.boardLeft + boardW, metrics.boardTop + 14f, fillPaint)
        fillPaint.shader = null

        // 3. Scenery: the whole garden is planted before any puzzle piece
        for (decoration in session.board.decorations) {
            drawDecoration(canvas, decoration, metrics)
        }

        // 4. Rocks
        for (obs in session.board.obstacles) {
            drawRock(canvas, obs, metrics)
        }

        // 5. Dewdrops
        for (dew in session.board.dewdrops) {
            if (!dew.collected) {
                drawDewdrop(canvas, dew, metrics)
            }
        }

        // 6. Flowers
        for (flower in session.board.flowers) {
            val p = when (flower.state) {
                FlowerState.BUD -> 0f
                FlowerState.BLOOMED -> 1f
                FlowerState.BLOOMING -> bloomProgressMap[flower.coord.key()] ?: 0f
            }
            drawFlower(canvas, flower, p, metrics)
        }

        strokePaint.strokeWidth = 2.5f
        strokePaint.color = Color.argb(52, 84, 70, 44)
        reusableRect.set(metrics.boardLeft + 1f, metrics.boardTop + 1f, metrics.boardLeft + boardW - 1f, metrics.boardTop + boardH - 1f)
        canvas.drawRoundRect(reusableRect, 20f, 20f, strokePaint)

        canvas.restore()

        // 7. Trellis pegs
        val lastActive = activePoints.lastOrNull()
        val startActive = activePoints.firstOrNull()
        for (gy in 0..rows) {
            for (gx in 0..cols) {
                val px = metrics.boardLeft + gx * metrics.cellSize
                val py = metrics.boardTop + gy * metrics.cellSize
                val pt = GridPoint(gx, gy)
                val isStart = startActive == pt
                val isValidNext = lastActive != null &&
                    PolygonGeometry.isOrthogonallyAdjacent(lastActive, pt) &&
                    LoopValidator.checkAppendPoint(activePoints, pt, cols, rows).let {
                        it == AppendStepResult.ADDED || it == AppendStepResult.CLOSED_LOOP
                    }

                fillPaint.shader = null
                if (isStart) {
                    val ringR = if (activePoints.size >= 4) 22f else 17f
                    fillPaint.shader = RadialGradient(
                        px, py, ringR,
                        Color.argb(120, 62, 168, 92),
                        Color.argb(0, 62, 168, 92),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(px, py, ringR, fillPaint)
                    fillPaint.shader = null
                    if (activePoints.size >= 4) {
                        strokePaint.strokeWidth = 2.6f
                        strokePaint.color = Color.argb(190, 46, 142, 74)
                        canvas.drawCircle(px, py, 14f, strokePaint)
                    }
                } else if (isValidNext) {
                    fillPaint.color = Color.argb(70, 66, 164, 92)
                    canvas.drawCircle(px, py, 12.5f, fillPaint)
                }

                fillPaint.color = Color.argb(52, 66, 56, 36)
                canvas.drawCircle(px + 1f, py + 1.6f, if (isStart) 8.4f else 5.0f, fillPaint)

                fillPaint.color = when {
                    isStart -> Color.parseColor("#1F7A42")
                    isValidNext -> Color.parseColor("#4FA868")
                    else -> Color.parseColor("#A79C80")
                }
                canvas.drawCircle(px, py, if (isStart) 8f else 4.7f, fillPaint)

                fillPaint.color = if (isStart) Color.argb(200, 220, 255, 226) else Color.argb(170, 255, 251, 238)
                canvas.drawCircle(px - 1.6f, py - 1.6f, if (isStart) 2.6f else 1.6f, fillPaint)
            }
        }

        // 8. Vines
        session.completedLoops.forEachIndexed { idx, loop ->
            drawBotanicalVine(canvas, loop.points, metrics, isActive = false, overBudget = false, seedOffset = idx, null, null)
        }

        if (activePoints.isNotEmpty()) {
            val overBudget = (activePoints.size - 1) > session.remainingVine
            drawBotanicalVine(
                canvas,
                activePoints,
                metrics,
                isActive = true,
                overBudget = overBudget,
                seedOffset = session.completedLoops.size,
                pointerX = pointerX,
                pointerY = pointerY
            )
        }

        // 9. Flash
        if (flash != null) {
            val alpha = ((1f - flash.progress) * 180).toInt().coerceIn(0, 255)
            strokePaint.strokeWidth = if (flash.isValid) 15f else 11f
            strokePaint.color = if (flash.isValid) {
                Color.argb(alpha, 120, 224, 138)
            } else {
                Color.argb(alpha, 226, 96, 76)
            }
            reusablePath.reset()
            flash.points.forEachIndexed { idx, pt ->
                val px = metrics.boardLeft + pt.x * metrics.cellSize
                val py = metrics.boardTop + pt.y * metrics.cellSize
                if (idx == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
            }
            canvas.drawPath(reusablePath, strokePaint)
        }

        // 10. Particles
        fillPaint.shader = null
        for (p in particles) {
            val alpha = ((1f - p.life / p.maxLife) * 255f).toInt().coerceIn(0, 255)
            fillPaint.color = Color.argb(
                alpha,
                Color.red(p.color),
                Color.green(p.color),
                Color.blue(p.color)
            )
            canvas.drawCircle(p.x, p.y, p.radius, fillPaint)
        }

        // 11. Banners
        for (b in banners) {
            val t = (b.life / b.maxLife).coerceIn(0f, 1f)
            val yOffset = -t * 44f
            val alpha = ((1f - t.pow(1.6f)) * 255f).toInt().coerceIn(0, 255)
            bannerStrokePaint.textSize = (metrics.cellSize * 0.22f).coerceAtLeast(22f)
            bannerStrokePaint.alpha = alpha
            textPaint.textSize = bannerStrokePaint.textSize
            textPaint.color = Color.argb(alpha, Color.red(b.color), Color.green(b.color), Color.blue(b.color))
            canvas.drawText(b.text, b.x, b.y + yOffset, bannerStrokePaint)
            canvas.drawText(b.text, b.x, b.y + yOffset, textPaint)
        }
    }


    // ---------------------------------------------------------------- scenery

    private fun drawDecoration(canvas: Canvas, deco: Decoration, m: BoardMetrics) {
        val cx = m.boardLeft + (deco.coord.col + 0.5f) * m.cellSize
        val cy = m.boardTop + (deco.coord.row + 0.5f) * m.cellSize
        val s = m.cellSize

        // Ground shadow shared by every decoration
        fillPaint.shader = null
        fillPaint.color = Color.argb(34, 52, 62, 38)
        reusableRect.set(cx - s * 0.26f, cy + s * 0.20f, cx + s * 0.26f, cy + s * 0.33f)
        canvas.drawOval(reusableRect, fillPaint)

        when (deco.kind) {
            DecorationKind.CLOVER -> drawClover(canvas, cx, cy, s, deco)
            DecorationKind.FERN -> drawFern(canvas, cx, cy, s, deco)
            DecorationKind.SHRUB -> drawShrub(canvas, cx, cy, s, deco)
            DecorationKind.GRASS_TUFT -> drawGrassTuft(canvas, cx, cy, s, deco)
            DecorationKind.MUSHROOM -> drawMushroom(canvas, cx, cy, s, deco)
            DecorationKind.PEBBLE -> drawPebble(canvas, cx, cy, s, deco)
            DecorationKind.SEEDLING -> drawSeedling(canvas, cx, cy, s, deco)
            DecorationKind.WILDFLOWER -> drawWildflower(canvas, cx, cy, s, deco)
            DecorationKind.STONE_CLUSTER -> drawStoneCluster(canvas, cx, cy, s, deco)
            DecorationKind.MOSS_PATCH -> drawMossPatch(canvas, cx, cy, s, deco)
        }
    }

    private fun leafBlob(canvas: Canvas, x: Float, y: Float, angle: Float, len: Float, wid: Float, color: Int) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angle)
        reusablePath.reset()
        reusablePath.moveTo(0f, 0f)
        reusablePath.quadTo(len * 0.55f, -wid, len, 0f)
        reusablePath.quadTo(len * 0.55f, wid, 0f, 0f)
        fillPaint.shader = null
        fillPaint.color = color
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.color = Color.argb(64, 255, 255, 255)
        reusablePath.reset()
        reusablePath.moveTo(0f, 0f)
        reusablePath.quadTo(len * 0.55f, -wid, len, 0f)
        reusablePath.lineTo(0f, 0f)
        canvas.drawPath(reusablePath, fillPaint)
        canvas.restore()
    }

    private fun drawClover(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.20f
        val r = s * 0.085f
        val lean = deco.lean * s * 0.07f
        strokePaint.color = Color.parseColor("#4C9A4E")
        strokePaint.strokeWidth = s * 0.028f
        for (i in -1..1) {
            canvas.drawLine(
                cx + i * s * 0.05f, base,
                cx + i * s * 0.09f + lean, base - s * (0.19f - i * 0.02f),
                strokePaint
            )
        }
        for (i in -1..1) {
            val hx = cx + i * s * 0.09f + lean
            val hy = base - s * (0.19f - i * 0.02f)
            fillPaint.color = Color.parseColor(if (i == 0) "#5DB55F" else "#4F9F53")
            canvas.drawCircle(hx - r * 0.7f, hy - r * 0.35f, r * 0.72f, fillPaint)
            canvas.drawCircle(hx + r * 0.7f, hy - r * 0.35f, r * 0.72f, fillPaint)
            canvas.drawCircle(hx, hy + r * 0.5f, r * 0.72f, fillPaint)
            fillPaint.color = Color.parseColor("#84D383")
            canvas.drawCircle(hx - r * 0.85f, hy - r * 0.55f, r * 0.34f, fillPaint)
        }
    }

    private fun drawFern(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.22f
        val lean = deco.lean * s * 0.10f
        val fronds = 5
        for (f in 0 until fronds) {
            val spread = (f - (fronds - 1) / 2f) * s * 0.035f
            val tipX = cx + lean + spread
            val tipY = base - s * (0.34f - kotlin.math.abs(spread) / s * 0.5f)
            strokePaint.color = Color.parseColor(if (f % 2 == 0) "#54A45B" else "#438C4B")
            strokePaint.strokeWidth = s * 0.022f
            reusablePath.reset()
            reusablePath.moveTo(cx + spread * 0.25f, base)
            reusablePath.quadTo(cx + spread * 0.6f + lean * 0.5f, (base + tipY) / 2f, tipX, tipY)
            canvas.drawPath(reusablePath, strokePaint)

            fillPaint.color = Color.parseColor(if (f % 2 == 0) "#6DBF6D" else "#5CAC60")
            val steps = 4
            for (i in 1..steps) {
                val t = i.toFloat() / (steps + 1)
                val lx = cx + (tipX - cx) * t
                val ly = base + (tipY - base) * t
                val rr = s * (0.036f - t * 0.012f)
                canvas.drawCircle(lx - rr * 0.9f, ly, rr, fillPaint)
                canvas.drawCircle(lx + rr * 0.9f, ly, rr, fillPaint)
            }
        }
    }

    private fun drawShrub(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.17f
        val r = s * 0.15f
        fillPaint.color = Color.parseColor("#3E8C4A")
        canvas.drawCircle(cx - r * 0.75f, base - r * 0.55f, r * 0.85f, fillPaint)
        canvas.drawCircle(cx + r * 0.75f, base - r * 0.55f, r * 0.85f, fillPaint)
        canvas.drawCircle(cx, base - r * 1.15f, r * 0.95f, fillPaint)
        fillPaint.color = Color.parseColor("#57A860")
        canvas.drawCircle(cx - r * 0.55f, base - r * 0.95f, r * 0.6f, fillPaint)
        canvas.drawCircle(cx + r * 0.5f, base - r * 0.85f, r * 0.5f, fillPaint)
        fillPaint.color = Color.parseColor("#7BCB7A")
        canvas.drawCircle(cx - r * 0.35f, base - r * 1.35f, r * 0.34f, fillPaint)

        fillPaint.color = deco.accentColor
        canvas.drawCircle(cx + r * 0.75f, base - r * 1.25f, s * 0.024f, fillPaint)
        canvas.drawCircle(cx - r * 1.05f, base - r * 0.85f, s * 0.020f, fillPaint)
    }

    private fun drawGrassTuft(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.21f
        val blades = 6
        for (i in 0 until blades) {
            val t = (i - (blades - 1) / 2f) / ((blades - 1) / 2f)
            val tipX = cx + t * s * 0.14f + deco.lean * s * 0.05f
            val tipY = base - s * (0.22f - kotlin.math.abs(t) * 0.07f)
            strokePaint.color = Color.parseColor(if (i % 2 == 0) "#63B564" else "#4E9F55")
            strokePaint.strokeWidth = s * 0.024f
            reusablePath.reset()
            reusablePath.moveTo(cx + t * s * 0.03f, base)
            reusablePath.quadTo(cx + t * s * 0.09f, (base + tipY) / 2f, tipX, tipY)
            canvas.drawPath(reusablePath, strokePaint)
        }
    }

    private fun drawMushroom(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.19f
        val stemW = s * 0.045f
        val capR = s * 0.085f
        fillPaint.color = Color.parseColor("#FBF3DF")
        reusableRect.set(cx - stemW, base - s * 0.15f, cx + stemW, base)
        canvas.drawRoundRect(reusableRect, stemW, stemW, fillPaint)
        strokePaint.color = Color.parseColor("#DCCEAF")
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(reusableRect, stemW, stemW, strokePaint)

        fillPaint.shader = LinearGradient(
            cx - capR, base - s * 0.26f, cx + capR, base - s * 0.13f,
            Color.parseColor("#F0684F"),
            Color.parseColor("#C4402F"),
            Shader.TileMode.CLAMP
        )
        reusableRect.set(cx - capR, base - s * 0.26f, cx + capR, base - s * 0.115f)
        canvas.drawArc(reusableRect, 180f, 180f, true, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(220, 255, 246, 226)
        canvas.drawCircle(cx - capR * 0.4f, base - s * 0.20f, s * 0.016f, fillPaint)
        canvas.drawCircle(cx + capR * 0.35f, base - s * 0.235f, s * 0.012f, fillPaint)
    }

    private fun drawPebble(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val r = s * 0.10f
        fillPaint.shader = LinearGradient(
            cx - r, cy - r * 0.5f, cx + r, cy + r * 0.8f,
            Color.parseColor("#CFC6AE"),
            Color.parseColor("#A79C82"),
            Shader.TileMode.CLAMP
        )
        reusableRect.set(cx - r, cy - r * 0.55f, cx + r, cy + r * 0.8f)
        canvas.drawOval(reusableRect, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(150, 255, 252, 238)
        reusableRect.set(cx - r * 0.6f, cy - r * 0.4f, cx - r * 0.05f, cy + r * 0.05f)
        canvas.drawOval(reusableRect, fillPaint)
    }

    private fun drawSeedling(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.20f
        strokePaint.color = Color.parseColor("#4A8F4C")
        strokePaint.strokeWidth = s * 0.026f
        reusablePath.reset()
        reusablePath.moveTo(cx, base)
        reusablePath.quadTo(cx + deco.lean * s * 0.05f, base - s * 0.12f, cx + deco.lean * s * 0.10f, base - s * 0.22f)
        canvas.drawPath(reusablePath, strokePaint)

        leafBlob(canvas, cx + deco.lean * s * 0.06f, base - s * 0.15f, -24f, s * 0.13f, s * 0.045f, Color.parseColor("#6BBE69"))
        leafBlob(canvas, cx + deco.lean * s * 0.06f, base - s * 0.18f, -150f, s * 0.11f, s * 0.040f, Color.parseColor("#57AC5C"))

        fillPaint.color = Color.parseColor("#8FD68B")
        canvas.drawCircle(cx + deco.lean * s * 0.10f, base - s * 0.235f, s * 0.028f, fillPaint)
    }

    private fun drawWildflower(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val base = cy + s * 0.21f
        val lean = deco.lean * s * 0.07f
        val stemTop = base - s * 0.24f
        strokePaint.color = Color.parseColor("#4E9A52")
        strokePaint.strokeWidth = s * 0.024f
        reusablePath.reset()
        reusablePath.moveTo(cx, base)
        reusablePath.quadTo(cx + lean * 0.4f, base - s * 0.13f, cx + lean, stemTop)
        canvas.drawPath(reusablePath, strokePaint)

        leafBlob(canvas, cx + lean * 0.3f, base - s * 0.11f, -32f, s * 0.10f, s * 0.036f, Color.parseColor("#63B565"))

        val hx = cx + lean
        val hy = stemTop - s * 0.02f
        val petalR = s * 0.045f
        fillPaint.color = deco.accentColor
        for (p in 0 until 5) {
            val a = p * (2.0 * PI / 5.0) + deco.variant
            canvas.drawCircle(
                hx + cos(a).toFloat() * petalR * 0.85f,
                hy + sin(a).toFloat() * petalR * 0.85f,
                petalR * 0.62f,
                fillPaint
            )
        }
        fillPaint.color = Color.parseColor("#FFF2B0")
        canvas.drawCircle(hx, hy, petalR * 0.46f, fillPaint)
    }

    private fun drawStoneCluster(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        val r = s * 0.115f
        fillPaint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            Color.parseColor("#B8B29C"),
            Color.parseColor("#8E886F"),
            Shader.TileMode.CLAMP
        )
        reusablePath.reset()
        reusablePath.moveTo(cx - r, cy + r * 0.65f)
        reusablePath.quadTo(cx - r * 1.05f, cy - r * 0.5f, cx - r * 0.15f, cy - r * 0.72f)
        reusablePath.quadTo(cx + r * 0.85f, cy - r * 0.6f, cx + r, cy + r * 0.35f)
        reusablePath.quadTo(cx + r * 0.2f, cy + r * 0.85f, cx - r, cy + r * 0.65f)
        reusablePath.close()
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(70, 255, 253, 240)
        reusableRect.set(cx - r * 0.6f, cy - r * 0.55f, cx + r * 0.1f, cy - r * 0.1f)
        canvas.drawOval(reusableRect, fillPaint)

        fillPaint.color = Color.parseColor("#7FBE71")
        canvas.drawCircle(cx + r * 0.8f, cy + r * 0.55f, s * 0.028f, fillPaint)
        canvas.drawCircle(cx - r * 0.85f, cy + r * 0.6f, s * 0.022f, fillPaint)
    }

    private fun drawMossPatch(canvas: Canvas, cx: Float, cy: Float, s: Float, deco: Decoration) {
        fillPaint.shader = RadialGradient(
            cx, cy, s * 0.24f,
            Color.parseColor("#8CC97B"),
            Color.parseColor("#5EA55F"),
            Shader.TileMode.CLAMP
        )
        reusableRect.set(cx - s * 0.22f, cy - s * 0.11f, cx + s * 0.22f, cy + s * 0.15f)
        canvas.drawOval(reusableRect, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(120, 200, 240, 170)
        canvas.drawCircle(cx - s * 0.06f, cy - s * 0.03f, s * 0.035f, fillPaint)

        strokePaint.color = Color.parseColor("#4F9455")
        strokePaint.strokeWidth = s * 0.018f
        for (i in -1..1) {
            canvas.drawLine(
                cx + i * s * 0.07f, cy - s * 0.02f,
                cx + i * s * 0.09f + deco.lean * s * 0.02f, cy - s * 0.11f,
                strokePaint
            )
        }
    }

    // ---------------------------------------------------------------- rocks & dew

    private fun drawRock(canvas: Canvas, obs: Obstacle, m: BoardMetrics) {
        val cx = m.boardLeft + (obs.coord.col + 0.5f) * m.cellSize
        val cy = m.boardTop + (obs.coord.row + 0.5f) * m.cellSize
        val r = m.cellSize * 0.34f

        fillPaint.shader = null
        fillPaint.color = Color.argb(52, 46, 44, 38)
        reusableRect.set(cx - r * 0.9f, cy + r * 0.25f, cx + r * 0.95f, cy + r * 0.85f)
        canvas.drawOval(reusableRect, fillPaint)

        reusablePath.reset()
        reusablePath.moveTo(cx - r * 0.85f, cy + r * 0.35f)
        reusablePath.quadTo(cx - r * 0.92f, cy - r * 0.45f, cx - r * 0.2f, cy - r * 0.72f)
        reusablePath.quadTo(cx + r * 0.65f, cy - r * 0.78f, cx + r * 0.88f, cy - r * 0.05f)
        reusablePath.quadTo(cx + r * 0.92f, cy + r * 0.55f, cx + r * 0.2f, cy + r * 0.62f)
        reusablePath.quadTo(cx - r * 0.55f, cy + r * 0.64f, cx - r * 0.85f, cy + r * 0.35f)
        reusablePath.close()

        fillPaint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(Color.parseColor("#B4B2A7"), Color.parseColor("#918F86"), Color.parseColor("#6F6D64")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.argb(60, 248, 244, 230)
        reusableRect.set(cx - r * 0.56f, cy - r * 0.48f, cx + r * 0.22f, cy - r * 0.08f)
        canvas.drawOval(reusableRect, fillPaint)

        fillPaint.color = Color.argb(70, 64, 60, 54)
        canvas.drawCircle(cx - r * 0.34f, cy + r * 0.18f, 2.2f, fillPaint)
        canvas.drawCircle(cx + r * 0.12f, cy + r * 0.32f, 1.9f, fillPaint)

        fillPaint.color = Color.parseColor("#4E7840")
        canvas.drawCircle(cx + r * 0.34f, cy - r * 0.35f, r * 0.19f, fillPaint)
        canvas.drawCircle(cx + r * 0.51f, cy - r * 0.22f, r * 0.13f, fillPaint)
        fillPaint.color = Color.parseColor("#7FBE71")
        canvas.drawCircle(cx + r * 0.31f, cy - r * 0.38f, r * 0.10f, fillPaint)
        canvas.drawCircle(cx + r * 0.48f, cy - r * 0.25f, r * 0.07f, fillPaint)
        fillPaint.color = Color.parseColor(if (obs.variant % 2 == 0) "#FF8FC2" else "#FFD75C")
        canvas.drawCircle(cx + r * 0.50f, cy - r * 0.36f, r * 0.07f, fillPaint)
    }

    private fun drawDewdrop(canvas: Canvas, dew: Dewdrop, m: BoardMetrics) {
        val cx = m.boardLeft + (dew.coord.col + 0.5f) * m.cellSize
        val cy = m.boardTop + (dew.coord.row + 0.5f) * m.cellSize
        val r = m.cellSize * 0.26f

        fillPaint.shader = RadialGradient(
            cx, cy, r * 1.55f,
            Color.argb(88, 92, 198, 232),
            Color.argb(0, 92, 198, 232),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 1.55f, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.argb(50, 36, 54, 34)
        reusableRect.set(cx - r * 0.96f, cy + r * 0.26f, cx + r * 0.96f, cy + r * 0.98f)
        canvas.drawOval(reusableRect, fillPaint)

        fillPaint.shader = LinearGradient(
            cx - r, cy + r * 0.2f, cx + r, cy + r * 0.8f,
            Color.parseColor("#7BC36F"),
            Color.parseColor("#45894A"),
            Shader.TileMode.CLAMP
        )
        reusableRect.set(cx - r * 0.96f, cy + r * 0.14f, cx + r * 0.96f, cy + r * 0.9f)
        canvas.drawOval(reusableRect, fillPaint)
        fillPaint.shader = null

        reusablePath.reset()
        reusablePath.moveTo(cx, cy - r * 1.04f)
        reusablePath.cubicTo(cx + r * 0.96f, cy - r * 0.15f, cx + r * 0.9f, cy + r * 0.65f, cx, cy + r * 0.65f)
        reusablePath.cubicTo(cx - r * 0.9f, cy + r * 0.65f, cx - r * 0.96f, cy - r * 0.15f, cx, cy - r * 1.04f)
        reusablePath.close()

        fillPaint.shader = LinearGradient(
            cx - r * 0.5f, cy - r, cx + r * 0.5f, cy + r,
            intArrayOf(Color.parseColor("#D6F6FF"), Color.parseColor("#57C6E8"), Color.parseColor("#1E7294")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.argb(120, 198, 246, 255)
        reusableRect.set(cx - r * 0.25f, cy + r * 0.18f, cx + r * 0.5f, cy + r * 0.46f)
        canvas.drawOval(reusableRect, fillPaint)

        fillPaint.color = Color.argb(230, 255, 255, 255)
        reusableRect.set(cx - r * 0.4f, cy - r * 0.42f, cx - r * 0.08f, cy + r * 0.14f)
        canvas.drawOval(reusableRect, fillPaint)

        val pillY = cy + r * 0.86f
        val pillW = (m.cellSize * 0.42f).coerceAtLeast(38f)
        val pillH = (m.cellSize * 0.24f).coerceAtLeast(22f)
        fillPaint.color = Color.argb(46, 22, 68, 86)
        reusableRect.set(cx - pillW / 2f, pillY - pillH / 2f + 3f, cx + pillW / 2f, pillY + pillH / 2f + 3f)
        canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, fillPaint)

        reusableRect.set(cx - pillW / 2f, pillY - pillH / 2f, cx + pillW / 2f, pillY + pillH / 2f)
        fillPaint.color = Color.parseColor("#FCFAF2")
        canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, fillPaint)

        strokePaint.strokeWidth = 2.2f
        strokePaint.color = Color.parseColor("#2B7D9E")
        canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, strokePaint)

        textPaint.textSize = (m.cellSize * 0.17f).coerceAtLeast(16f)
        textPaint.color = Color.parseColor("#155670")
        canvas.drawText("+${dew.vineBonus}", cx, pillY + textPaint.textSize * 0.34f, textPaint)
    }


    // ---------------------------------------------------------------- flowers

    private fun drawFlower(canvas: Canvas, flower: Flower, progress: Float, m: BoardMetrics) {
        val cx = m.boardLeft + (flower.coord.col + 0.5f) * m.cellSize
        val cy = m.boardTop + (flower.coord.row + 0.5f) * m.cellSize
        val maxR = m.cellSize * 0.33f

        // Ground shadow
        fillPaint.shader = null
        fillPaint.color = Color.argb(46, 38, 50, 30)
        reusableRect.set(cx - maxR * 0.74f, cy + maxR * 0.42f, cx + maxR * 0.74f, cy + maxR * 0.98f)
        canvas.drawOval(reusableRect, fillPaint)

        // Two broad basal leaves, richer as the bloom opens
        val leafTone = if (progress > 0.3f) "#4B9A50" else "#6AA662"
        leafBlob(canvas, cx - maxR * 0.10f, cy + maxR * 0.30f, 178f, maxR * 0.86f, maxR * 0.30f, Color.parseColor(leafTone))
        leafBlob(canvas, cx + maxR * 0.10f, cy + maxR * 0.34f, 8f, maxR * 0.78f, maxR * 0.27f, Color.parseColor(if (progress > 0.3f) "#5BA95A" else "#78B46E"))

        // Species stem
        strokePaint.color = Color.parseColor("#4A8A48")
        strokePaint.strokeWidth = (m.cellSize * 0.042f).coerceAtLeast(3.2f)
        canvas.drawLine(cx, cy + maxR * 0.55f, cx, cy + maxR * 0.2f, strokePaint)

        if (progress <= 0.02f) {
            drawBud(canvas, flower, cx, cy, maxR)
        } else {
            // Glow as the blossom opens
            val glowAlpha = if (progress < 1f) {
                ((0.36f * sin(progress * PI).toFloat() + 0.14f) * 255).toInt()
            } else 40
            fillPaint.shader = RadialGradient(
                cx, cy, maxR * 1.35f,
                Color.argb(glowAlpha.coerceIn(0, 255), 255, 238, 168),
                Color.argb(0, 255, 238, 168),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, maxR * 1.35f, fillPaint)
            fillPaint.shader = null

            val scale = 0.55f + 0.45f * easeOutBack(progress)
            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(scale, scale)
            drawBlossom(canvas, flower, maxR, progress)
            canvas.restore()
        }

        // Harmony medallion
        val req = flower.requiredGroupSize
        if (req != null) {
            val badgeR = (m.cellSize * 0.16f).coerceAtLeast(13f)
            val bx = cx + maxR * 0.66f
            val by = cy + maxR * 0.62f
            val isOne = req == 1

            fillPaint.color = Color.argb(56, 30, 44, 28)
            canvas.drawCircle(bx, by + 2.5f, badgeR, fillPaint)

            fillPaint.shader = LinearGradient(
                bx - badgeR, by - badgeR, bx + badgeR, by + badgeR,
                Color.parseColor("#FFFDF4"),
                Color.parseColor(if (progress > 0.5f) "#E9F7E2" else "#F4EAD4"),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, badgeR, fillPaint)
            fillPaint.shader = null

            strokePaint.strokeWidth = 2.5f
            strokePaint.color = if (isOne) Color.parseColor("#C4713C") else Color.parseColor("#3C6E47")
            canvas.drawCircle(bx, by, badgeR, strokePaint)

            textPaint.textSize = (badgeR * 1.2f).coerceAtLeast(14f)
            textPaint.color = if (isOne) Color.parseColor("#8F461B") else Color.parseColor("#1E3F28")
            canvas.drawText(req.toString(), bx, by + textPaint.textSize * 0.35f, textPaint)
        }
    }

    private fun drawBud(canvas: Canvas, flower: Flower, cx: Float, cy: Float, maxR: Float) {
        val budR = maxR * 0.54f
        // Calyx
        fillPaint.color = Color.parseColor("#3F8340")
        reusablePath.reset()
        reusablePath.moveTo(cx - budR * 0.72f, cy - budR * 0.02f)
        reusablePath.quadTo(cx, cy + budR * 0.86f, cx + budR * 0.72f, cy - budR * 0.02f)
        reusablePath.quadTo(cx, cy + budR * 0.38f, cx - budR * 0.72f, cy - budR * 0.02f)
        canvas.drawPath(reusablePath, fillPaint)

        // Closed petals
        fillPaint.shader = LinearGradient(
            cx - budR * 0.4f, cy - budR * 1.05f, cx + budR * 0.4f, cy + budR * 0.45f,
            flower.tipColor,
            flower.petalColor,
            Shader.TileMode.CLAMP
        )
        reusablePath.reset()
        reusablePath.moveTo(cx, cy - budR * 1.12f)
        reusablePath.quadTo(cx + budR * 0.94f, cy - budR * 0.12f, cx, cy + budR * 0.48f)
        reusablePath.quadTo(cx - budR * 0.94f, cy - budR * 0.12f, cx, cy - budR * 1.12f)
        canvas.drawPath(reusablePath, fillPaint)
        fillPaint.shader = null

        // Seam
        strokePaint.strokeWidth = 1.8f
        strokePaint.color = mixWithBlack(flower.petalColor, 0.26f)
        reusablePath.reset()
        reusablePath.moveTo(cx, cy - budR * 0.98f)
        reusablePath.quadTo(cx + budR * 0.16f, cy - budR * 0.25f, cx, cy + budR * 0.2f)
        canvas.drawPath(reusablePath, strokePaint)

        // Highlight
        fillPaint.color = Color.argb(110, 255, 255, 255)
        reusableRect.set(cx - budR * 0.52f, cy - budR * 0.78f, cx - budR * 0.16f, cy - budR * 0.18f)
        canvas.drawOval(reusableRect, fillPaint)
    }

    private fun drawBlossom(canvas: Canvas, flower: Flower, maxR: Float, progress: Float) {
        when (flower.variety) {
            FlowerVariety.DAISY -> blossomDaisy(canvas, flower, maxR)
            FlowerVariety.SUNFLOWER -> blossomSunflower(canvas, flower, maxR)
            FlowerVariety.LAVENDER -> blossomLavender(canvas, flower, maxR)
            FlowerVariety.HYACINTH -> blossomHyacinth(canvas, flower, maxR)
            FlowerVariety.ROSE -> blossomRose(canvas, flower, maxR)
            FlowerVariety.PEONY -> blossomPeony(canvas, flower, maxR)
            FlowerVariety.MARIGOLD -> blossomMarigold(canvas, flower, maxR)
            FlowerVariety.POPPY -> blossomPoppy(canvas, flower, maxR)
            FlowerVariety.TULIP -> blossomTulip(canvas, flower, maxR)
            FlowerVariety.COSMOS -> blossomCosmos(canvas, flower, maxR)
            FlowerVariety.BUTTERCUP -> blossomButtercup(canvas, flower, maxR)
            FlowerVariety.ANEMONE -> blossomAnemone(canvas, flower, maxR)
        }
        if (progress < 1f) {
            // A sparkle at the heart of a freshly opened bloom
            fillPaint.shader = null
            fillPaint.color = Color.argb((90 * (1f - progress)).toInt().coerceIn(0, 255), 255, 255, 255)
            canvas.drawCircle(0f, 0f, maxR * 0.5f, fillPaint)
        }
    }

    private fun petalRing(
        canvas: Canvas,
        count: Int,
        len: Float,
        wid: Float,
        tip: Int,
        base: Int,
        rotation: Float = 0f,
        offsetY: Float = 0f
    ) {
        for (i in 0 until count) {
            canvas.save()
            canvas.rotate(i * 360f / count + rotation)
            fillPaint.shader = LinearGradient(
                0f, -len * 1.15f + offsetY, 0f, offsetY,
                tip,
                base,
                Shader.TileMode.CLAMP
            )
            reusableRect.set(-wid, -len * 1.15f + offsetY, wid, offsetY)
            canvas.drawOval(reusableRect, fillPaint)
            fillPaint.shader = null
            strokePaint.strokeWidth = 1.5f
            strokePaint.color = Color.argb(58, 255, 250, 238)
            canvas.drawLine(0f, -len * 0.28f + offsetY, 0f, -len * 0.88f + offsetY, strokePaint)
            canvas.restore()
        }
    }

    private fun blossomDaisy(canvas: Canvas, flower: Flower, maxR: Float) {
        petalRing(canvas, 9, maxR * 0.95f, maxR * 0.20f, flower.tipColor, flower.petalColor)
        petalRing(canvas, 9, maxR * 0.72f, maxR * 0.17f, flower.tipColor, flower.petalColor, rotation = 20f)
        fillPaint.shader = RadialGradient(
            0f, 0f, maxR * 0.34f,
            flower.centerColor,
            mixWithBlack(flower.centerColor, 0.22f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, 0f, maxR * 0.36f, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(150, 120, 84, 20)
        for (s in 0 until 7) {
            val a = s * PI * 2.0 / 7.0
            canvas.drawCircle(cos(a).toFloat() * maxR * 0.18f, sin(a).toFloat() * maxR * 0.18f, maxR * 0.035f, fillPaint)
        }
    }

    private fun blossomSunflower(canvas: Canvas, flower: Flower, maxR: Float) {
        // Pointed outer petals in two staggered rings
        for (layer in 0..1) {
            val count = 12
            val len = maxR * (if (layer == 0) 1.02f else 0.78f)
            val wid = maxR * 0.18f
            for (i in 0 until count) {
                canvas.save()
                canvas.rotate(i * 360f / count + layer * 15f)
                fillPaint.shader = LinearGradient(
                    0f, -len, 0f, 0f,
                    flower.tipColor, flower.petalColor, Shader.TileMode.CLAMP
                )
                reusablePath.reset()
                reusablePath.moveTo(0f, -len)
                reusablePath.quadTo(wid, -len * 0.45f, wid * 0.4f, 0f)
                reusablePath.lineTo(-wid * 0.4f, 0f)
                reusablePath.quadTo(-wid, -len * 0.45f, 0f, -len)
                canvas.drawPath(reusablePath, fillPaint)
                fillPaint.shader = null
                canvas.restore()
            }
        }
        fillPaint.shader = RadialGradient(
            0f, 0f, maxR * 0.46f,
            flower.centerColor,
            Color.parseColor("#3B210C"),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, 0f, maxR * 0.48f, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(90, 255, 220, 150)
        for (s in 0 until 14) {
            val a = s * PI * 2.0 / 14.0
            val rr = maxR * (0.12f + (s % 3) * 0.11f)
            canvas.drawCircle(cos(a).toFloat() * rr, sin(a).toFloat() * rr, maxR * 0.028f, fillPaint)
        }
    }

    private fun blossomLavender(canvas: Canvas, flower: Flower, maxR: Float) {
        // Spike of florets rising above the stem
        val rows = 5
        for (row in 0 until rows) {
            val t = row / (rows - 1f)
            val y = -maxR * (0.30f + t * 0.85f)
            val count = if (row % 2 == 0) 3 else 2
            for (i in 0 until count) {
                val spread = (i - (count - 1) / 2f) * maxR * 0.26f
                fillPaint.shader = LinearGradient(
                    spread, y - maxR * 0.16f, spread, y + maxR * 0.16f,
                    flower.tipColor, flower.petalColor, Shader.TileMode.CLAMP
                )
                canvas.drawCircle(spread, y, maxR * (0.17f - t * 0.04f), fillPaint)
                fillPaint.shader = null
            }
        }
        fillPaint.color = Color.argb(150, 255, 255, 255)
        canvas.drawCircle(-maxR * 0.16f, -maxR * 1.02f, maxR * 0.07f, fillPaint)
    }

    private fun blossomHyacinth(canvas: Canvas, flower: Flower, maxR: Float) {
        // Dense raceme of tiny star florets
        val rows = 4
        for (row in 0 until rows) {
            val t = row / (rows - 1f)
            val y = -maxR * (0.25f + t * 0.8f)
            val count = 4 - (row % 2)
            for (i in 0 until count) {
                val spread = (i - (count - 1) / 2f) * maxR * 0.30f
                fillPaint.color = flower.petalColor
                for (p in 0 until 4) {
                    val a = p * PI / 2.0
                    canvas.drawCircle(
                        spread + cos(a).toFloat() * maxR * 0.075f,
                        y + sin(a).toFloat() * maxR * 0.075f,
                        maxR * 0.062f,
                        fillPaint
                    )
                }
                fillPaint.color = flower.tipColor
                canvas.drawCircle(spread, y, maxR * 0.045f, fillPaint)
            }
        }
    }

    private fun blossomRose(canvas: Canvas, flower: Flower, maxR: Float) {
        // Overlapping spiralled petals, tightest at the heart
        val rings = 3
        for (ring in rings downTo 0) {
            val t = ring / rings.toFloat()
            val r = maxR * (0.36f + t * 0.62f)
            val count = if (ring == 0) 5 else 6
            for (i in 0 until count) {
                canvas.save()
                canvas.rotate(i * 360f / count + ring * 27f)
                fillPaint.shader = LinearGradient(
                    0f, -r, 0f, r * 0.2f,
                    blend(flower.tipColor, flower.petalColor, t),
                    blend(flower.petalColor, mixWithBlack(flower.petalColor, 0.22f), t * 0.7f),
                    Shader.TileMode.CLAMP
                )
                reusableRect.set(-r * 0.44f, -r, r * 0.44f, r * 0.22f)
                canvas.drawOval(reusableRect, fillPaint)
                fillPaint.shader = null
                canvas.restore()
            }
        }
        fillPaint.color = mixWithBlack(flower.petalColor, 0.3f)
        canvas.drawCircle(0f, 0f, maxR * 0.16f, fillPaint)
    }

    private fun blossomPeony(canvas: Canvas, flower: Flower, maxR: Float) {
        val layers = 3
        for (layer in 0 until layers) {
            val t = layer / (layers - 1f)
            val r = maxR * (1.02f - t * 0.55f)
            val count = 7
            for (i in 0 until count) {
                canvas.save()
                canvas.rotate(i * 360f / count + layer * 24f)
                fillPaint.shader = LinearGradient(
                    -r * 0.5f, -r, r * 0.5f, r * 0.1f,
                    flower.tipColor,
                    blend(flower.petalColor, flower.tipColor, 0.25f),
                    Shader.TileMode.CLAMP
                )
                reusableRect.set(-r * 0.52f, -r, r * 0.52f, r * 0.05f)
                canvas.drawOval(reusableRect, fillPaint)
                fillPaint.shader = null
                canvas.restore()
            }
        }
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, 0f, maxR * 0.22f, fillPaint)
        fillPaint.color = Color.argb(200, 255, 252, 230)
        canvas.drawCircle(-maxR * 0.06f, -maxR * 0.07f, maxR * 0.07f, fillPaint)
    }

    private fun blossomMarigold(canvas: Canvas, flower: Flower, maxR: Float) {
        // Dense ruffled ball: many small petals on concentric rings
        for (layer in 3 downTo 0) {
            val t = layer / 3f
            val r = maxR * (0.30f + t * 0.68f)
            val count = 8 + layer * 3
            for (i in 0 until count) {
                canvas.save()
                canvas.rotate(i * 360f / count + layer * 13f)
                fillPaint.color = blend(flower.tipColor, flower.petalColor, t)
                reusablePath.reset()
                reusablePath.moveTo(0f, -r)
                reusablePath.quadTo(r * 0.26f, -r * 0.55f, 0f, -r * 0.28f)
                reusablePath.quadTo(-r * 0.26f, -r * 0.55f, 0f, -r)
                canvas.drawPath(reusablePath, fillPaint)
                canvas.restore()
            }
        }
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, 0f, maxR * 0.2f, fillPaint)
    }

    private fun blossomPoppy(canvas: Canvas, flower: Flower, maxR: Float) {
        // Four broad, slightly crinkled petals
        for (i in 0 until 4) {
            canvas.save()
            canvas.rotate(i * 90f + 12f)
            fillPaint.shader = RadialGradient(
                0f, -maxR * 0.55f, maxR * 0.95f,
                flower.tipColor,
                flower.petalColor,
                Shader.TileMode.CLAMP
            )
            reusablePath.reset()
            reusablePath.moveTo(0f, 0f)
            reusablePath.cubicTo(
                maxR * 0.85f, -maxR * 0.35f,
                maxR * 0.72f, -maxR * 1.02f,
                0f, -maxR * 0.92f
            )
            reusablePath.cubicTo(
                -maxR * 0.72f, -maxR * 1.02f,
                -maxR * 0.85f, -maxR * 0.35f,
                0f, 0f
            )
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null
            canvas.restore()
        }
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, 0f, maxR * 0.24f, fillPaint)
        fillPaint.color = Color.argb(190, 250, 240, 200)
        for (s in 0 until 8) {
            val a = s * PI / 4.0
            canvas.drawCircle(cos(a).toFloat() * maxR * 0.13f, sin(a).toFloat() * maxR * 0.13f, maxR * 0.026f, fillPaint)
        }
    }

    private fun blossomTulip(canvas: Canvas, flower: Flower, maxR: Float) {
        // Three cupped petals forming a tulip goblet
        for (i in -1..1) {
            canvas.save()
            canvas.rotate(i * 26f)
            fillPaint.shader = LinearGradient(
                -maxR * 0.3f, -maxR * 1.05f, maxR * 0.3f, maxR * 0.15f,
                if (i == 0) flower.tipColor else flower.petalColor,
                mixWithBlack(flower.petalColor, 0.16f),
                Shader.TileMode.CLAMP
            )
            reusablePath.reset()
            reusablePath.moveTo(0f, -maxR * 1.02f)
            reusablePath.quadTo(maxR * 0.46f, -maxR * 0.72f, maxR * 0.34f, maxR * 0.10f)
            reusablePath.quadTo(0f, maxR * 0.24f, -maxR * 0.34f, maxR * 0.10f)
            reusablePath.quadTo(-maxR * 0.46f, -maxR * 0.72f, 0f, -maxR * 1.02f)
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null
            canvas.restore()
        }
        fillPaint.color = Color.argb(120, 255, 255, 255)
        reusableRect.set(-maxR * 0.16f, -maxR * 0.86f, maxR * 0.04f, -maxR * 0.42f)
        canvas.drawOval(reusableRect, fillPaint)
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, maxR * 0.06f, maxR * 0.13f, fillPaint)
    }

    private fun blossomCosmos(canvas: Canvas, flower: Flower, maxR: Float) {
        // Eight petals with a notched tip
        for (i in 0 until 8) {
            canvas.save()
            canvas.rotate(i * 45f)
            fillPaint.shader = LinearGradient(
                0f, -maxR, 0f, 0f,
                flower.tipColor,
                flower.petalColor,
                Shader.TileMode.CLAMP
            )
            reusablePath.reset()
            reusablePath.moveTo(0f, -maxR * 1.0f)
            reusablePath.quadTo(maxR * 0.30f, -maxR * 0.72f, maxR * 0.22f, -maxR * 0.1f)
            reusablePath.lineTo(-maxR * 0.22f, -maxR * 0.1f)
            reusablePath.quadTo(-maxR * 0.30f, -maxR * 0.72f, 0f, -maxR * 1.0f)
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null
            strokePaint.strokeWidth = 1.2f
            strokePaint.color = Color.argb(70, 255, 255, 255)
            canvas.drawLine(0f, -maxR * 0.2f, 0f, -maxR * 0.88f, strokePaint)
            canvas.restore()
        }
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, 0f, maxR * 0.24f, fillPaint)
        fillPaint.color = Color.argb(160, 255, 240, 170)
        canvas.drawCircle(-maxR * 0.05f, -maxR * 0.05f, maxR * 0.09f, fillPaint)
    }

    private fun blossomButtercup(canvas: Canvas, flower: Flower, maxR: Float) {
        petalRing(canvas, 5, maxR * 0.92f, maxR * 0.42f, flower.tipColor, flower.petalColor)
        fillPaint.shader = RadialGradient(
            0f, 0f, maxR * 0.3f,
            flower.centerColor,
            mixWithBlack(flower.centerColor, 0.2f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, 0f, maxR * 0.30f, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(170, 255, 250, 200)
        for (s in 0 until 5) {
            val a = s * PI * 2.0 / 5.0
            canvas.drawCircle(cos(a).toFloat() * maxR * 0.15f, sin(a).toFloat() * maxR * 0.15f, maxR * 0.03f, fillPaint)
        }
    }

    private fun blossomAnemone(canvas: Canvas, flower: Flower, maxR: Float) {
        petalRing(canvas, 6, maxR * 1.0f, maxR * 0.40f, flower.tipColor, flower.petalColor)
        petalRing(canvas, 6, maxR * 0.74f, maxR * 0.34f, flower.tipColor, flower.petalColor, rotation = 30f)
        fillPaint.color = flower.centerColor
        canvas.drawCircle(0f, 0f, maxR * 0.32f, fillPaint)
        fillPaint.color = Color.argb(170, 255, 236, 170)
        for (s in 0 until 9) {
            val a = s * PI * 2.0 / 9.0
            canvas.drawCircle(cos(a).toFloat() * maxR * 0.17f, sin(a).toFloat() * maxR * 0.17f, maxR * 0.032f, fillPaint)
        }
    }

    // ---------------------------------------------------------------- vines

    private fun drawBotanicalVine(
        canvas: Canvas,
        points: List<GridPoint>,
        m: BoardMetrics,
        isActive: Boolean,
        overBudget: Boolean,
        seedOffset: Int,
        pointerX: Float?,
        pointerY: Float?
    ) {
        if (points.isEmpty()) return
        val baseWidth = (m.cellSize * 0.088f).coerceAtLeast(5.5f)
        val waveAmp = m.cellSize * 0.042f
        val braidAmp = m.cellSize * 0.062f
        val subSteps = 6

        if (points.size >= 2) {
            vineMainPath.reset()
            vineBraidPath.reset()
            vineShadowPath.reset()

            var firstPointAdded = false
            for (i in 0 until points.size - 1) {
                val a = points[i]
                val b = points[i + 1]
                val ax = m.boardLeft + a.x * m.cellSize
                val ay = m.boardTop + a.y * m.cellSize
                val bx = m.boardLeft + b.x * m.cellSize
                val by = m.boardTop + b.y * m.cellSize

                val len = hypot(bx - ax, by - ay).coerceAtLeast(1f)
                val nx = -(by - ay) / len
                val ny = (bx - ax) / len

                val startS = if (i == 0) 0 else 1
                val sign = if ((i + seedOffset) % 2 == 0) 1f else -1f

                for (s in startS..subSteps) {
                    val t = s.toFloat() / subSteps
                    val px = ax + (bx - ax) * t
                    val py = ay + (by - ay) * t
                    val mainOff = sin(t * PI).toFloat() * waveAmp * sign
                    val braidOff = sin(t * PI * 2.0).toFloat() * braidAmp * -sign

                    val mx = px + nx * mainOff
                    val my = py + ny * mainOff
                    val rx = px + nx * braidOff
                    val ry = py + ny * braidOff

                    if (!firstPointAdded) {
                        vineMainPath.moveTo(mx, my)
                        vineShadowPath.moveTo(mx, my + 3f)
                        vineBraidPath.moveTo(rx, ry)
                        firstPointAdded = true
                    } else {
                        vineMainPath.lineTo(mx, my)
                        vineShadowPath.lineTo(mx, my + 3f)
                        vineBraidPath.lineTo(rx, ry)
                    }
                }
            }

            strokePaint.strokeWidth = baseWidth + 3f
            strokePaint.color = Color.argb(52, 26, 48, 28)
            canvas.drawPath(vineShadowPath, strokePaint)

            strokePaint.strokeWidth = baseWidth
            strokePaint.color = when {
                overBudget -> Color.parseColor("#C24A38")
                isActive -> Color.parseColor("#2F8F49")
                else -> Color.parseColor("#256B3A")
            }
            canvas.drawPath(vineMainPath, strokePaint)

            strokePaint.strokeWidth = (baseWidth * 0.36f).coerceAtLeast(2.2f)
            strokePaint.color = when {
                overBudget -> Color.parseColor("#E89080")
                isActive -> Color.parseColor("#6CCB72")
                else -> Color.parseColor("#4E9A5C")
            }
            canvas.drawPath(vineMainPath, strokePaint)

            strokePaint.strokeWidth = (baseWidth * 0.42f).coerceAtLeast(2.4f)
            strokePaint.color = when {
                overBudget -> Color.argb(215, 226, 140, 124)
                isActive -> Color.argb(232, 132, 214, 120)
                else -> Color.argb(226, 100, 178, 104)
            }
            canvas.drawPath(vineBraidPath, strokePaint)

            for (i in 0 until points.size - 1) {
                val a = points[i]
                val b = points[i + 1]
                val ax = m.boardLeft + a.x * m.cellSize
                val ay = m.boardTop + a.y * m.cellSize
                val bx = m.boardLeft + b.x * m.cellSize
                val by = m.boardTop + b.y * m.cellSize
                val angleDeg = Math.toDegrees(atan2((by - ay).toDouble(), (bx - ax).toDouble())).toFloat()
                val side = if ((i + seedOffset) % 2 == 0) 1f else -1f

                drawVeinedLeaf(
                    canvas,
                    ax + (bx - ax) * 0.34f,
                    ay + (by - ay) * 0.34f,
                    angleDeg + side * 47f,
                    baseWidth * 1.5f,
                    overBudget
                )
                if (!isActive || i % 2 == 0) {
                    drawVeinedLeaf(
                        canvas,
                        ax + (bx - ax) * 0.72f,
                        ay + (by - ay) * 0.72f,
                        angleDeg - side * 50f,
                        baseWidth * 1.3f,
                        overBudget
                    )
                }

                if (i > 0) {
                    val prev = points[i - 1]
                    val prevDx = a.x - prev.x
                    val prevDy = a.y - prev.y
                    val curDx = b.x - a.x
                    val curDy = b.y - a.y
                    if (prevDx != curDx || prevDy != curDy) {
                        val outAngleDeg = Math.toDegrees(
                            atan2((-(prevDy + curDy)).toDouble(), (-(prevDx + curDx)).toDouble())
                        ).toFloat()
                        drawSpiralTendril(
                            canvas,
                            ax,
                            ay,
                            outAngleDeg,
                            m.cellSize * 0.13f,
                            if (overBudget) Color.parseColor("#DA8574") else Color.parseColor("#62B26A")
                        )
                    }
                }

                if (!isActive && (i + seedOffset) % 3 == 1) {
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val fx = (ax + bx) * 0.5f + cos(angleRad + PI / 2.0).toFloat() * (baseWidth * 0.8f)
                    val fy = (ay + by) * 0.5f + sin(angleRad + PI / 2.0).toFloat() * (baseWidth * 0.8f)
                    drawTinyVineBlossom(canvas, fx, fy, (baseWidth * 0.58f).coerceAtLeast(3.8f), seedOffset + i)
                }
            }
        }

        if (isActive && pointerX != null && pointerY != null) {
            val last = points.last()
            val lx = m.boardLeft + last.x * m.cellSize
            val ly = m.boardTop + last.y * m.cellSize
            val dist = hypot(pointerX - lx, pointerY - ly)
            if (dist > 6f && dist < m.cellSize * 1.4f) {
                canvas.drawLine(lx, ly, pointerX, pointerY, dashPaint)
            }
        }
    }

    private fun drawVeinedLeaf(
        canvas: Canvas,
        x: Float,
        y: Float,
        angleDeg: Float,
        size: Float,
        isWarn: Boolean
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)

        fillPaint.shader = null
        fillPaint.color = if (isWarn) Color.parseColor("#DE8070") else Color.parseColor("#55A95F")
        reusablePath.reset()
        reusablePath.moveTo(0f, 0f)
        reusablePath.quadTo(size * 0.55f, -size * 0.52f, size * 1.12f, 0f)
        reusablePath.quadTo(size * 0.55f, size * 0.52f, 0f, 0f)
        canvas.drawPath(reusablePath, fillPaint)

        fillPaint.color = if (isWarn) Color.parseColor("#EEA79A") else Color.parseColor("#7ACC7C")
        reusablePath.reset()
        reusablePath.moveTo(0f, 0f)
        reusablePath.quadTo(size * 0.55f, -size * 0.52f, size * 1.12f, 0f)
        reusablePath.lineTo(0f, 0f)
        canvas.drawPath(reusablePath, fillPaint)

        strokePaint.strokeWidth = 1.4f
        strokePaint.color = if (isWarn) Color.parseColor("#A64D40") else Color.parseColor("#2C7040")
        canvas.drawLine(size * 0.08f, 0f, size * 0.9f, 0f, strokePaint)

        canvas.restore()
    }

    private fun drawSpiralTendril(
        canvas: Canvas,
        x: Float,
        y: Float,
        angleDeg: Float,
        maxR: Float,
        color: Int
    ) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        strokePaint.color = color
        strokePaint.strokeWidth = 2.2f
        reusablePath.reset()
        val turns = 1.45f
        val steps = 16
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val theta = t * turns * PI * 2.0
            val r = maxR * (0.25f + 0.75f * t) * (1f - 0.55f * t * t)
            val px = maxR * 0.55f * t + cos(theta).toFloat() * r
            val py = sin(theta).toFloat() * r
            if (i == 0) reusablePath.moveTo(0f, 0f) else reusablePath.lineTo(px, py)
        }
        canvas.drawPath(reusablePath, strokePaint)
        canvas.restore()
    }

    private fun drawTinyVineBlossom(canvas: Canvas, x: Float, y: Float, r: Float, seed: Int) {
        fillPaint.shader = null
        fillPaint.color = Color.parseColor("#FFF9EA")
        for (p in 0 until 4) {
            val a = p * PI / 2.0
            canvas.drawCircle(
                x + cos(a).toFloat() * r * 0.65f,
                y + sin(a).toFloat() * r * 0.65f,
                r * 0.48f,
                fillPaint
            )
        }
        fillPaint.color = if (seed % 3 == 0) Color.parseColor("#FFB8D2") else Color.parseColor("#F5C743")
        canvas.drawCircle(x, y, r * 0.42f, fillPaint)
    }

    // ---------------------------------------------------------------- colour

    private fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
    }

    private fun mixWithBlack(color: Int, amount: Float): Int {
        val r = (Color.red(color) * (1f - amount)).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * (1f - amount)).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * (1f - amount)).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt().coerceIn(0, 255),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt().coerceIn(0, 255),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt().coerceIn(0, 255)
        )
    }
}
