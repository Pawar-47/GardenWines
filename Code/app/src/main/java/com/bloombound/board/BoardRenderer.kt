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
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerKind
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

/**
 * Shape of a radially opening blossom. Every bud on the board is one of these,
 * so the whole puzzle grid is a field of blooms that open as the vine closes around them.
 */
private class BloomSpec(
    val petals: Int,
    val length: Float,
    val width: Float,
    val layers: Int,
    val pointed: Boolean = false,
    val notched: Boolean = false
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
        flash: FlashStroke?,
        hintCoord: CellCoord? = null
    ) {
        val cols = session.board.cols
        val rows = session.board.rows
        val boardW = metrics.cellSize * cols
        val boardH = metrics.cellSize * rows

        // 1. Planter tray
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

        // 2. Soil bed, clipped to its rounded outline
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
        for (c in 1 until cols) {
            val x = metrics.boardLeft + c * metrics.cellSize
            canvas.drawLine(x, metrics.boardTop, x, metrics.boardTop + boardH, gridLinePaint)
        }
        for (r in 1 until rows) {
            val y = metrics.boardTop + r * metrics.cellSize
            canvas.drawLine(metrics.boardLeft, y, metrics.boardLeft + boardW, y, gridLinePaint)
        }

        // Completed loops tint the ground they enclose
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

        // 3. Rocks, dewdrops and every bud on the board
        for (obs in session.board.obstacles) {
            drawRock(canvas, obs, metrics)
        }
        for (dew in session.board.dewdrops) {
            if (!dew.collected) {
                drawDewdrop(canvas, dew, metrics)
            }
        }
        for (flower in session.board.flowers) {
            val p = when (flower.state) {
                FlowerState.BUD -> 0f
                FlowerState.PARTIAL -> 0.32f
                FlowerState.BLOOMED -> 1f
                FlowerState.BLOOMING -> bloomProgressMap[flower.coord.key()] ?: 0f
            }
            drawFlower(canvas, flower, p, metrics)
        }

        // A helpful butterfly circle around the suggested group
        if (hintCoord != null) {
            val hx = metrics.boardLeft + (hintCoord.col + 0.5f) * metrics.cellSize
            val hy = metrics.boardTop + (hintCoord.row + 0.5f) * metrics.cellSize
            val hr = metrics.cellSize * 0.46f
            fillPaint.shader = RadialGradient(
                hx, hy, hr * 1.7f,
                Color.argb(64, 178, 142, 240),
                Color.argb(0, 178, 142, 240),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(hx, hy, hr * 1.7f, fillPaint)
            fillPaint.shader = null
            strokePaint.strokeWidth = 3f
            strokePaint.color = Color.argb(165, 142, 104, 220)
            canvas.drawCircle(hx, hy, hr, strokePaint)
        }

        strokePaint.strokeWidth = 2.5f
        strokePaint.color = Color.argb(52, 84, 70, 44)
        reusableRect.set(metrics.boardLeft + 1f, metrics.boardTop + 1f, metrics.boardLeft + boardW - 1f, metrics.boardTop + boardH - 1f)
        canvas.drawRoundRect(reusableRect, 20f, 20f, strokePaint)

        canvas.restore()

        // 4. Trellis pegs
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
            }
        }

        // 5. Vines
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

        // 6. Flash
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

        // 7. Particles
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

        // 8. Banners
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

        // Moss clinging to the stone
        fillPaint.color = Color.parseColor("#4E7840")
        canvas.drawCircle(cx + r * 0.34f, cy - r * 0.35f, r * 0.19f, fillPaint)
        canvas.drawCircle(cx + r * 0.51f, cy - r * 0.22f, r * 0.13f, fillPaint)
        fillPaint.color = Color.parseColor("#7FBE71")
        canvas.drawCircle(cx + r * 0.31f, cy - r * 0.38f, r * 0.10f, fillPaint)
        canvas.drawCircle(cx + r * 0.48f, cy - r * 0.25f, r * 0.07f, fillPaint)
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

    /**
     * One puzzle bud. A bud is a closed bloom: as its progress rises the sepals release,
     * the bud shrinks away and the petals unfold outward from the centre. There is no
     * gloss or highlight; colour comes from the petals themselves.
     */
    private fun drawFlower(canvas: Canvas, flower: Flower, progress: Float, m: BoardMetrics) {
        val cx = m.boardLeft + (flower.coord.col + 0.5f) * m.cellSize
        val cy = m.boardTop + (flower.coord.row + 0.5f) * m.cellSize
        val maxR = m.cellSize * 0.34f
        val p = progress.coerceIn(0f, 1f)

        // Ground shadow
        fillPaint.shader = null
        fillPaint.color = Color.argb(46, 38, 50, 30)
        reusableRect.set(cx - maxR * 0.74f, cy + maxR * 0.42f, cx + maxR * 0.74f, cy + maxR * 0.98f)
        canvas.drawOval(reusableRect, fillPaint)

        // Stem and two basal leaves, which grow as the bloom opens
        strokePaint.color = Color.parseColor("#4A8A48")
        strokePaint.strokeWidth = (m.cellSize * 0.042f).coerceAtLeast(3.2f)
        canvas.drawLine(cx, cy + maxR * 0.55f, cx, cy + maxR * 0.2f, strokePaint)
        val leafGrow = 0.75f + 0.25f * p
        leafBlob(canvas, cx - maxR * 0.10f, cy + maxR * 0.34f, 180f, maxR * 0.90f * leafGrow, maxR * 0.30f, Color.parseColor("#4B9A50"))
        leafBlob(canvas, cx + maxR * 0.10f, cy + maxR * 0.38f, 0f, maxR * 0.82f * leafGrow, maxR * 0.27f, Color.parseColor("#5BA95A"))

        // The bud fades out as the petals take over
        val budWeight = (1f - p / 0.45f).coerceIn(0f, 1f)
        if (budWeight > 0f) {
            drawBud(canvas, flower, cx, cy, maxR * budWeight)
        }
        if (p > 0f) {
            drawBloom(canvas, flower, cx, cy, maxR, easeOutCubic(p))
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

            fillPaint.color = if (p > 0.5f) Color.parseColor("#E9F7E2") else Color.parseColor("#FCF8EE")
            canvas.drawCircle(bx, by, badgeR, fillPaint)

            strokePaint.strokeWidth = 2.5f
            strokePaint.color = if (isOne) Color.parseColor("#C4713C") else Color.parseColor("#3C6E47")
            canvas.drawCircle(bx, by, badgeR, strokePaint)

            textPaint.textSize = (badgeR * 1.2f).coerceAtLeast(14f)
            textPaint.color = if (isOne) Color.parseColor("#8F461B") else Color.parseColor("#1E3F28")
            canvas.drawText(req.toString(), bx, by + textPaint.textSize * 0.35f, textPaint)
        }
    }

    private fun drawBud(canvas: Canvas, flower: Flower, cx: Float, cy: Float, size: Float) {
        val budR = size * 0.54f
        if (budR < 0.5f) return

        // Sepals cupping the bud
        fillPaint.shader = null
        fillPaint.color = Color.parseColor("#3F8340")
        reusablePath.reset()
        reusablePath.moveTo(cx - budR * 0.72f, cy - budR * 0.02f)
        reusablePath.quadTo(cx, cy + budR * 0.86f, cx + budR * 0.72f, cy - budR * 0.02f)
        reusablePath.quadTo(cx, cy + budR * 0.38f, cx - budR * 0.72f, cy - budR * 0.02f)
        canvas.drawPath(reusablePath, fillPaint)

        // Closed petals, coloured from tip to base
        fillPaint.shader = LinearGradient(
            cx, cy - budR * 1.12f, cx, cy + budR * 0.48f,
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

        // Seam where the petals meet
        strokePaint.strokeWidth = 1.6f
        strokePaint.color = mixWithBlack(flower.petalColor, 0.26f)
        reusablePath.reset()
        reusablePath.moveTo(cx, cy - budR * 0.98f)
        reusablePath.quadTo(cx + budR * 0.16f, cy - budR * 0.25f, cx, cy + budR * 0.2f)
        canvas.drawPath(reusablePath, strokePaint)
    }

    /** o runs from 0 (closed) to 1 (fully open). */
    private fun drawBloom(canvas: Canvas, flower: Flower, cx: Float, cy: Float, maxR: Float, o: Float) {
        when (flower.variety) {
            FlowerVariety.LAVENDER -> drawSpike(canvas, flower, cx, cy, maxR, o, lavender = true)
            FlowerVariety.HYACINTH -> drawSpike(canvas, flower, cx, cy, maxR, o, lavender = false)
            else -> drawRadialBloom(canvas, flower, cx, cy, maxR, o, specFor(flower.variety))
        }
    }

    private fun specFor(variety: FlowerVariety): BloomSpec = when (variety) {
        FlowerVariety.DAISY -> BloomSpec(14, 1.00f, 0.14f, 1)
        FlowerVariety.SUNFLOWER -> BloomSpec(16, 1.05f, 0.15f, 2, pointed = true)
        FlowerVariety.COSMOS -> BloomSpec(8, 1.00f, 0.22f, 1, notched = true)
        FlowerVariety.BUTTERCUP -> BloomSpec(5, 0.92f, 0.38f, 1)
        FlowerVariety.ANEMONE -> BloomSpec(6, 1.00f, 0.30f, 2)
        FlowerVariety.POPPY -> BloomSpec(4, 0.98f, 0.48f, 1)
        FlowerVariety.PEONY -> BloomSpec(9, 0.94f, 0.30f, 3)
        FlowerVariety.ROSE -> BloomSpec(6, 0.88f, 0.36f, 3)
        FlowerVariety.MARIGOLD -> BloomSpec(14, 0.66f, 0.22f, 3)
        FlowerVariety.TULIP -> BloomSpec(3, 1.04f, 0.42f, 1, pointed = true)
        FlowerVariety.LAVENDER, FlowerVariety.HYACINTH -> BloomSpec(0, 0f, 0f, 0)
    }

    /**
     * Petals on each layer start folded close to the centre and short, then swing out and
     * lengthen with o. Outer layers open first in time and sit beneath the inner ones.
     */
    private fun drawRadialBloom(
        canvas: Canvas,
        flower: Flower,
        cx: Float,
        cy: Float,
        maxR: Float,
        o: Float,
        spec: BloomSpec
    ) {
        val twist = ((flower.coord.col * 7 + flower.coord.row * 11) % 13) * 2.5f
        val petalBase = mixWithBlack(flower.petalColor, 0.10f)
        val rainbow = flower.kind == FlowerKind.RAINBOW
        val golden = flower.kind == FlowerKind.GOLDEN

        for (layer in spec.layers - 1 downTo 0) {
            val depth = if (spec.layers <= 1) 0f else layer / (spec.layers - 1f)
            val scale = if (spec.layers <= 1) 1f else 0.70f + 0.30f * depth
            val stagger = layer * 180f / spec.petals

            for (i in 0 until spec.petals) {
                // Deterministic per-petal variation keeps the bloom organic rather than stamped
                val jitter = (sin(i * 12.9898 + layer * 78.233 + flower.coord.row * 3.7) * 0.5 + 0.5).toFloat()
                val len = maxR * spec.length * scale * (0.92f + 0.16f * jitter) * (0.30f + 0.70f * o)
                val wid = maxR * spec.width * scale * (0.40f + 0.60f * o)
                val angle = i * 360f / spec.petals + stagger + twist + (1f - o) * 10f

                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(angle)
                petalShape(reusablePath, len, wid, spec.pointed, spec.notched)
                val tipColor = when {
                    rainbow -> Flower.RAINBOW[(i + layer) % Flower.RAINBOW.size]
                    golden -> Color.parseColor("#FFE9A0")
                    else -> flower.tipColor
                }
                val baseColor = when {
                    rainbow -> mixWithBlack(tipColor, 0.12f)
                    golden -> Color.parseColor("#E4A81C")
                    else -> petalBase
                }
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, -len,
                    baseColor,
                    tipColor,
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(reusablePath, fillPaint)
                fillPaint.shader = null

                // A fine vein in the petal's own hue
                strokePaint.strokeWidth = (wid * 0.10f).coerceIn(0.8f, 2.2f)
                strokePaint.color = mixWithBlack(baseColor, 0.16f)
                canvas.drawLine(0f, -len * 0.14f, 0f, -len * 0.78f, strokePaint)
                canvas.restore()
            }
        }

        // Centre grows as the flower opens
        val centerR = maxR * (0.18f + 0.08f * o)
        fillPaint.shader = RadialGradient(
            cx, cy, centerR,
            flower.centerColor,
            mixWithBlack(flower.centerColor, 0.30f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, centerR, fillPaint)
        fillPaint.shader = null

        fillPaint.color = mixWithBlack(flower.centerColor, 0.40f)
        for (s in 0 until 9) {
            val a = s * 2.0 * PI / 9.0
            canvas.drawCircle(
                cx + cos(a).toFloat() * centerR * 0.62f,
                cy + sin(a).toFloat() * centerR * 0.62f,
                maxR * 0.032f,
                fillPaint
            )
        }

        // Golden flowers scatter a few grains of pollen light
        if (golden && o > 0.7f) {
            fillPaint.color = Color.argb(220, 255, 230, 140)
            for (s in 0 until 6) {
                val a = s * 2.0 * PI / 6.0 + 0.5
                val rr = maxR * (0.62f + 0.10f * (s % 3))
                canvas.drawCircle(
                    cx + cos(a).toFloat() * rr,
                    cy + sin(a).toFloat() * rr,
                    maxR * 0.045f,
                    fillPaint
                )
            }
        }
    }

    /** Lavender and hyacinth open floret by floret, from the base of the spike upward. */
    private fun drawSpike(
        canvas: Canvas,
        flower: Flower,
        cx: Float,
        cy: Float,
        maxR: Float,
        o: Float,
        lavender: Boolean
    ) {
        val rows = if (lavender) 6 else 4
        for (row in 0 until rows) {
            val t = row / (rows - 1f)
            val local = ((o - t * 0.45f) / 0.55f).coerceIn(0f, 1f)
            if (local <= 0f) continue

            val y = cy + maxR * (0.22f - t * 0.95f)
            val perRow = if (lavender) (if (row % 2 == 0) 3 else 2) else 4 - (row % 2)
            val r = maxR * (if (lavender) 0.17f else 0.075f) * local
            val spacing = maxR * (if (lavender) 0.27f else 0.30f) * local

            for (i in 0 until perRow) {
                val x = cx + (i - (perRow - 1) / 2f) * spacing
                if (lavender) {
                    fillPaint.color = flower.petalColor
                    canvas.drawCircle(x, y, r, fillPaint)
                    fillPaint.color = flower.tipColor
                    canvas.drawCircle(x - r * 0.25f, y - r * 0.3f, r * 0.45f, fillPaint)
                } else {
                    fillPaint.color = flower.petalColor
                    for (p in 0 until 4) {
                        val a = p * PI / 2.0
                        canvas.drawCircle(x + cos(a).toFloat() * r, y + sin(a).toFloat() * r, r * 0.8f, fillPaint)
                    }
                    fillPaint.color = flower.tipColor
                    canvas.drawCircle(x, y, r * 0.5f, fillPaint)
                }
            }
        }
    }

    private fun petalShape(path: Path, len: Float, wid: Float, pointed: Boolean, notched: Boolean) {
        path.reset()
        path.moveTo(0f, 0f)
        when {
            pointed -> {
                path.quadTo(wid * 1.1f, -len * 0.45f, 0f, -len)
                path.quadTo(-wid * 1.1f, -len * 0.45f, 0f, 0f)
            }
            notched -> {
                path.cubicTo(wid, -len * 0.25f, wid * 1.1f, -len * 0.9f, wid * 0.35f, -len)
                path.quadTo(0f, -len * 0.82f, -wid * 0.35f, -len)
                path.cubicTo(-wid * 1.1f, -len * 0.9f, -wid, -len * 0.25f, 0f, 0f)
            }
            else -> {
                path.cubicTo(wid * 1.15f, -len * 0.22f, wid * 1.05f, -len * 0.98f, 0f, -len)
                path.cubicTo(-wid * 1.05f, -len * 0.98f, -wid * 1.15f, -len * 0.22f, 0f, 0f)
            }
        }
        path.close()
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
        canvas.restore()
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

    private fun easeOutCubic(t: Float): Float = 1f - (1f - t).pow(3)

    private fun mixWithWhite(color: Int, amount: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * amount).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * amount).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun mixWithBlack(color: Int, amount: Float): Int {
        val r = (Color.red(color) * (1f - amount)).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * (1f - amount)).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * (1f - amount)).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
