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
import com.bloombound.ui.BloomFlower
import com.bloombound.ui.Style
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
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
 * The garden board from bloombound_level_1.html: a 5x5 grid of soil tiles, one
 * tulip on every tile, and the drawn vine above them.
 */
class BoardRenderer {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val path = Path()
    private val rect = RectF()

    private var soilTile: android.graphics.Bitmap? = null
    private var soilTileSize = 0

    private val soilLight = Color.parseColor("#9B6734")
    private val soilMid = Color.parseColor("#754920")
    private val soilDark = Color.parseColor("#5C3818")
    private val soilGap = Color.parseColor("#4A2C11")

    private val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5f
        color = Color.argb(120, 24, 110, 0)
        pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    fun computeMetrics(viewWidth: Int, viewHeight: Int, cols: Int, rows: Int): BoardMetrics {
        val size = min(viewWidth, viewHeight).toFloat().coerceAtLeast(200f)
        val padding = (size * 0.05f).coerceAtLeast(16f)
        val usable = size - padding * 2f
        val cell = usable / maxOf(cols, rows)
        return BoardMetrics(
            width = viewWidth.toFloat(),
            height = viewHeight.toFloat(),
            boardLeft = (viewWidth - cell * cols) / 2f,
            boardTop = (viewHeight - cell * rows) / 2f,
            cellSize = cell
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
        val cell = metrics.cellSize
        val left = metrics.boardLeft
        val top = metrics.boardTop
        val gap = (cell * 0.035f).coerceIn(1.5f, 5f)

        // The whole bed is turned earth, so no gap ever shows the frame behind it
        rect.set(left, top, left + cols * cell, top + rows * cell)
        fill.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(soilLight, soilMid, soilDark),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cell * 0.16f, cell * 0.16f, fill)
        fill.shader = null
        stroke.strokeWidth = 2f
        stroke.color = soilGap
        canvas.drawRoundRect(rect, cell * 0.16f, cell * 0.16f, stroke)

        // Soil tiles, drawn from one cached bitmap so a frame allocates nothing
        val tile = tileBitmap(cell)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                canvas.drawBitmap(
                    tile,
                    left + c * cell + (cell - tile.width) / 2f,
                    top + r * cell + (cell - tile.height) / 2f,
                    null
                )
            }
        }

        // Enclosed blocks glow with bloom
        for (loop in session.completedLoops) {
            if (loop.points.size < 4) continue
            path.reset()
            loop.points.forEachIndexed { index, point ->
                val px = left + point.x * cell
                val py = top + point.y * cell
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            // Only the vine and its blooms colour the board; the soil stays soil
        }

        // Rocks
        for (obstacle in session.board.obstacles) {
            drawRock(canvas, obstacle, metrics)
        }

        // Dewdrops
        for (dew in session.board.dewdrops) {
            if (!dew.collected) drawDewdrop(canvas, dew, metrics)
        }

        // Flowers
        for (flower in session.board.flowers) {
            val open = when (flower.state) {
                FlowerState.BUD -> 0f
                FlowerState.PARTIAL -> 0.45f
                FlowerState.BLOOMED -> 1f
                FlowerState.BLOOMING -> bloomProgressMap[flower.coord.key()] ?: 0f
            }
            val cx = left + (flower.coord.col + 0.5f) * cell
            val cy = top + (flower.coord.row + 0.58f) * cell
            val bloomed = flower.state == FlowerState.BLOOMED || flower.state == FlowerState.BLOOMING
            BloomFlower.draw(
                canvas = canvas,
                cx = cx,
                cy = cy,
                size = cell * if (flower.kind == FlowerKind.SUNFLOWER) 0.98f else 0.88f,
                palette = paletteFor(flower),
                open = open,
                glow = bloomed && flower.state == FlowerState.BLOOMED
            )
            if (flower.requiredGroupSize != null) {
                val badgeR = (cell * 0.13f).coerceAtLeast(9f)
                val bx = left + (flower.coord.col + 0.84f) * cell
                val by = top + (flower.coord.row + 0.2f) * cell
                fill.shader = null
                fill.color = Color.parseColor("#FBF0D9")
                canvas.drawCircle(bx, by, badgeR, fill)
                stroke.strokeWidth = 2f
                stroke.color = Style.LEAF_DEEP
                canvas.drawCircle(bx, by, badgeR, stroke)
                text.textSize = badgeR * 1.2f
                text.color = Style.PARCHMENT_INK
                text.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText(
                    flower.requiredGroupSize.toString(),
                    bx,
                    by + text.textSize * 0.34f,
                    text
                )
            }
        }

        // Hint ring
        if (hintCoord != null) {
            val hx = left + (hintCoord.col + 0.5f) * cell
            val hy = top + (hintCoord.row + 0.5f) * cell
            fill.shader = RadialGradient(
                hx, hy, cell * 0.7f,
                Color.argb(70, 255, 216, 77),
                Color.argb(0, 255, 216, 77),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(hx, hy, cell * 0.7f, fill)
            fill.shader = null
            stroke.strokeWidth = 3f
            stroke.color = Style.GOLD_DEEP
            canvas.drawCircle(hx, hy, cell * 0.44f, stroke)
        }

        // Vines
        session.completedLoops.forEach { loop ->
            drawVine(canvas, loop.points, metrics, Color.parseColor("#2E8F12"), Color.parseColor("#176B00"))
        }
        if (activePoints.isNotEmpty()) {
            val over = (activePoints.size - 1) > session.remainingVine
            drawVine(
                canvas,
                activePoints,
                metrics,
                if (over) Color.parseColor("#C24A38") else Color.parseColor("#3E9E24"),
                if (over) Color.parseColor("#8E2416") else Color.parseColor("#186E00")
            )
            if (pointerX != null && pointerY != null) {
                val last = activePoints.last()
                canvas.drawLine(
                    left + last.x * cell,
                    top + last.y * cell,
                    pointerX,
                    pointerY,
                    dash
                )
            }
        }

        // Flash on a rejected or accepted stroke
        if (flash != null) {
            val alpha = ((1f - flash.progress) * 190).toInt().coerceIn(0, 255)
            stroke.strokeWidth = 12f
            stroke.color = Color.argb(
                alpha,
                if (flash.isValid) 96 else 186,
                if (flash.isValid) 192 else 74,
                if (flash.isValid) 60 else 56
            )
            path.reset()
            flash.points.forEachIndexed { index, point ->
                val px = left + point.x * cell
                val py = top + point.y * cell
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, stroke)
        }

        // Pollen particles
        for (p in particles) {
            val alpha = ((1f - p.life / p.maxLife) * 255f).toInt().coerceIn(0, 255)
            fill.color = Color.argb(
                alpha,
                Color.red(p.color),
                Color.green(p.color),
                Color.blue(p.color)
            )
            fill.shader = null
            canvas.drawCircle(p.x, p.y, p.radius, fill)
        }

        // Reward labels
        for (banner in banners) {
            val t = (banner.life / banner.maxLife).coerceIn(0f, 1f)
            val alpha = ((1f - t) * 255f).toInt().coerceIn(0, 255)
            text.textSize = (cell * 0.2f).coerceAtLeast(20f)
            text.typeface = Typeface.DEFAULT_BOLD
            text.color = Color.argb(alpha, Color.red(banner.color), Color.green(banner.color), Color.blue(banner.color))
            stroke.strokeWidth = 6f
            stroke.color = Color.argb(alpha, 251, 240, 217)
            canvas.drawText(banner.text, banner.x, banner.y - t * 44f, stroke)
            canvas.drawText(banner.text, banner.x, banner.y - t * 44f, text)
        }
    }

    private fun paletteFor(flower: Flower): BloomFlower.Palette = when (flower.variety) {
        FlowerVariety.TULIP -> BloomFlower.PINK
        FlowerVariety.ANEMONE -> BloomFlower.MAGENTA
        FlowerVariety.BUTTERCUP -> BloomFlower.YELLOW
        FlowerVariety.DAISY -> BloomFlower.BLUE
        FlowerVariety.LAVENDER -> BloomFlower.PURPLE
        FlowerVariety.ROSE -> BloomFlower.PINK
        FlowerVariety.SUNFLOWER -> BloomFlower.YELLOW
        FlowerVariety.COSMOS -> BloomFlower.MAGENTA
        FlowerVariety.PEONY -> BloomFlower.PINK
        FlowerVariety.POPPY -> BloomFlower.MAGENTA
        FlowerVariety.MARIGOLD -> BloomFlower.YELLOW
        FlowerVariety.HYACINTH -> BloomFlower.BLUE
    }

    private fun drawVine(
        canvas: Canvas,
        points: List<GridPoint>,
        metrics: BoardMetrics,
        green: Int,
        shadow: Int
    ) {
        if (points.size < 2) return
        val cell = metrics.cellSize
        path.reset()
        points.forEachIndexed { index, point ->
            val px = metrics.boardLeft + point.x * cell
            val py = metrics.boardTop + point.y * cell
            if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }

        stroke.pathEffect = null
        stroke.strokeWidth = (cell * 0.085f).coerceAtLeast(5f)
        stroke.color = Color.argb(60, 37, 25, 15)
        canvas.save()
        canvas.translate(0f, cell * 0.025f)
        canvas.drawPath(path, stroke)
        canvas.restore()

        stroke.strokeWidth = (cell * 0.10f).coerceAtLeast(4.5f)
        stroke.color = shadow
        canvas.drawPath(path, stroke)

        stroke.strokeWidth = (cell * 0.062f).coerceAtLeast(3f)
        stroke.color = green
        canvas.drawPath(path, stroke)

        stroke.strokeWidth = (cell * 0.026f).coerceAtLeast(1.4f)
        stroke.color = Style.LEAF_GLOW
        canvas.drawPath(path, stroke)

        // Leaves along the vine
        for (index in 0 until points.size - 1) {
            val a = points[index]
            val b = points[index + 1]
            val ax = metrics.boardLeft + a.x * cell
            val ay = metrics.boardTop + a.y * cell
            val bx = metrics.boardLeft + b.x * cell
            val by = metrics.boardTop + b.y * cell
            val angle = Math.toDegrees(atan2((by - ay).toDouble(), (bx - ax).toDouble())).toFloat()
            val side = if (index % 2 == 0) 1f else -1f
            leaf(canvas, ax + (bx - ax) * 0.5f, ay + (by - ay) * 0.5f, angle + side * 52f, cell * 0.17f)
        }
    }

    private fun tileBitmap(cell: Float): android.graphics.Bitmap {
        val size = cell.toInt().coerceAtLeast(8)
        val cached = soilTile
        if (cached != null && soilTileSize == size) return cached

        val image = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val inset = (size * 0.03f).coerceAtLeast(1f)
        val box = RectF(inset, inset, size - inset, size - inset)
        val tile = Paint(Paint.ANTI_ALIAS_FLAG)
        tile.shader = RadialGradient(
            size / 2f,
            size * 0.35f,
            size * 0.85f,
            intArrayOf(soilLight, soilMid, soilDark),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(box, size * 0.12f, size * 0.12f, tile)
        tile.shader = null
        tile.style = Paint.Style.STROKE
        tile.strokeWidth = 1.5f
        tile.color = soilGap
        canvas.drawRoundRect(box, size * 0.12f, size * 0.12f, tile)
        soilTile = image
        soilTileSize = size
        return image
    }

    private fun leaf(canvas: Canvas, x: Float, y: Float, angleDeg: Float, size: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angleDeg)
        path.reset()
        path.moveTo(0f, 0f)
        path.quadTo(size * 0.6f, -size * 0.55f, size * 1.15f, 0f)
        path.quadTo(size * 0.6f, size * 0.55f, 0f, 0f)
        fill.shader = null
        fill.color = Style.LEAF_BRIGHT
        canvas.drawPath(path, fill)
        stroke.strokeWidth = 1.4f
        stroke.color = Style.LEAF_DEEP
        canvas.drawPath(path, stroke)
        canvas.restore()
    }

    private fun drawRock(canvas: Canvas, obstacle: Obstacle, metrics: BoardMetrics) {
        val cx = metrics.boardLeft + (obstacle.coord.col + 0.5f) * metrics.cellSize
        val cy = metrics.boardTop + (obstacle.coord.row + 0.5f) * metrics.cellSize
        val r = metrics.cellSize * 0.3f

        fill.shader = null
        fill.color = Color.argb(55, 37, 25, 15)
        rect.set(cx - r, cy + r * 0.35f, cx + r, cy + r * 0.9f)
        canvas.drawOval(rect, fill)

        path.reset()
        path.moveTo(cx - r * 0.86f, cy + r * 0.3f)
        path.quadTo(cx - r * 0.9f, cy - r * 0.5f, cx - r * 0.2f, cy - r * 0.7f)
        path.quadTo(cx + r * 0.6f, cy - r * 0.8f, cx + r * 0.86f, cy - r * 0.05f)
        path.quadTo(cx + r * 0.9f, cy + r * 0.5f, cx + r * 0.15f, cy + r * 0.6f)
        path.quadTo(cx - r * 0.55f, cy + r * 0.62f, cx - r * 0.86f, cy + r * 0.3f)
        path.close()
        fill.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(Color.parseColor("#BFCAB5"), Color.parseColor("#899481"), Color.parseColor("#6F7A68")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, fill)
        fill.shader = null
    }

    private fun drawDewdrop(canvas: Canvas, dew: Dewdrop, metrics: BoardMetrics) {
        val cx = metrics.boardLeft + (dew.coord.col + 0.5f) * metrics.cellSize
        val cy = metrics.boardTop + (dew.coord.row + 0.5f) * metrics.cellSize
        val r = metrics.cellSize * 0.16f

        fill.shader = RadialGradient(
            cx, cy, r * 1.6f,
            Color.argb(80, 124, 198, 254),
            Color.argb(0, 124, 198, 254),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 1.6f, fill)
        fill.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(Color.parseColor("#D6F6FF"), Color.parseColor("#7CC6FE"), Color.parseColor("#1B6CA8")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, fill)
        fill.shader = null
        text.textSize = (metrics.cellSize * 0.14f).coerceAtLeast(11f)
        text.typeface = Typeface.DEFAULT_BOLD
        text.color = Color.parseColor("#155670")
        canvas.drawText("+${dew.vineBonus}", cx, cy + r + text.textSize, text)
    }
}
