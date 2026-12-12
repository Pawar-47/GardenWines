package com.bloombound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.bloombound.audio.SoundManager
import com.bloombound.board.BoardMetrics
import com.bloombound.board.CellCoord
import com.bloombound.board.BoardRenderer
import com.bloombound.board.FlashStroke
import com.bloombound.board.FloatingBanner
import com.bloombound.board.GridPoint
import com.bloombound.board.PollenParticle
import com.bloombound.drawing.AppendStepResult
import com.bloombound.drawing.LoopValidationResult
import com.bloombound.drawing.VineInputHandler
import com.bloombound.entities.FlowerState
import com.bloombound.game.GameSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BotanicalCanvasView(
    context: Context,
    private val soundManager: SoundManager
) : View(context) {

    var onLoopSubmitted: ((List<GridPoint>) -> LoopValidationResult)? = null
    var onFeedback: ((String?, Boolean) -> Unit)? = null
    var onActiveVineChanged: ((Int) -> Unit)? = null
    var hapticsEnabled: Boolean = true
    var hintCoord: CellCoord? = null

    private val renderer = BoardRenderer()
    private var inputHandler = VineInputHandler(5, 5)
    private var metrics = BoardMetrics(400f, 400f, 20f, 20f, 70f)
    private var session: GameSession? = null

    private var pointerX: Float? = null
    private var pointerY: Float? = null

    private val bloomProgressMap = mutableMapOf<String, Float>()
    private val prevCollectedDewKeys = mutableSetOf<String>()
    private val particles = mutableListOf<PollenParticle>()
    private val banners = mutableListOf<FloatingBanner>()
    private var flash: FlashStroke? = null

    private var isAnimating = false
    private var lastFrameMs = 0L

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!isAnimating) return
            val now = System.currentTimeMillis()
            val dt = if (lastFrameMs == 0L) 0.016f else ((now - lastFrameMs) / 1000f).coerceAtMost(0.05f)
            lastFrameMs = now

            var stillNeedsFrame = false

            val s = session
            if (s != null) {
                for (f in s.board.flowers) {
                    if (f.state == FlowerState.BLOOMING) {
                        val key = f.coord.key()
                        val next = ((bloomProgressMap[key] ?: 0f) + dt * 2.1f).coerceAtMost(1f)
                        bloomProgressMap[key] = next
                        if (next < 1f) stillNeedsFrame = true
                    }
                }
            }

            val currentFlash = flash
            if (currentFlash != null) {
                currentFlash.progress += dt * 3.1f
                if (currentFlash.progress >= 1f) {
                    flash = null
                } else {
                    stillNeedsFrame = true
                }
            }

            if (particles.isNotEmpty()) {
                val iter = particles.iterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.life += dt
                    if (p.life >= p.maxLife) {
                        iter.remove()
                    } else {
                        p.x += p.vx * dt
                        p.y += p.vy * dt
                        p.vy += 36f * dt
                    }
                }
                if (particles.isNotEmpty()) stillNeedsFrame = true
            }

            if (banners.isNotEmpty()) {
                val iter = banners.iterator()
                while (iter.hasNext()) {
                    val b = iter.next()
                    b.life += dt
                    if (b.life >= b.maxLife) {
                        iter.remove()
                    }
                }
                if (banners.isNotEmpty()) stillNeedsFrame = true
            }

            invalidate()

            if (stillNeedsFrame) {
                postOnAnimation(this)
            } else {
                isAnimating = false
                lastFrameMs = 0L
            }
        }
    }

    fun setSession(newSession: GameSession) {
        val prev = session
        session = newSession

        if (prev == null ||
            prev.level.id != newSession.level.id ||
            newSession.completedLoops.size < prev.completedLoops.size
        ) {
            inputHandler = VineInputHandler(newSession.board.cols, newSession.board.rows)
            bloomProgressMap.clear()
            particles.clear()
            banners.clear()
            flash = null
            prevCollectedDewKeys.clear()
            newSession.board.dewdrops.filter { it.collected }.forEach {
                prevCollectedDewKeys.add(it.coord.key())
            }
            onActiveVineChanged?.invoke(0)
        }

        for (f in newSession.board.flowers) {
            val key = f.coord.key()
            if (f.state == FlowerState.BLOOMING && !bloomProgressMap.containsKey(key)) {
                bloomProgressMap[key] = 0f
                spawnPollen(f.coord.col, f.coord.row, f.petalColor)
                startAnimationLoop()
            } else if (f.state == FlowerState.BUD) {
                bloomProgressMap.remove(key)
            }
        }

        for (d in newSession.board.dewdrops) {
            val key = d.coord.key()
            if (d.collected && prevCollectedDewKeys.add(key)) {
                spawnDewSplash(d.coord.col, d.coord.row, d.vineBonus)
                startAnimationLoop()
            }
        }

        invalidate()
    }

    private fun spawnPollen(col: Int, row: Int, petalColor: Int) {
        val cx = metrics.boardLeft + (col + 0.5f) * metrics.cellSize
        val cy = metrics.boardTop + (row + 0.5f) * metrics.cellSize
        val colors = intArrayOf(
            petalColor,
            Color.parseColor("#F8DF7B"),
            Color.WHITE,
            Color.parseColor("#A3D977")
        )
        for (i in 0 until 12) {
            val angle = (2.0 * PI * i) / 12.0 + (i % 3) * 0.2
            val speed = 42f + (i % 4) * 20f
            particles.add(
                PollenParticle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 24f,
                    radius = 3.5f + (i % 3) * 1.5f,
                    color = colors[i % colors.size],
                    life = 0f,
                    maxLife = 0.65f + (i % 3) * 0.14f
                )
            )
        }
    }

    private fun spawnDewSplash(col: Int, row: Int, vineBonus: Int) {
        val cx = metrics.boardLeft + (col + 0.5f) * metrics.cellSize
        val cy = metrics.boardTop + (row + 0.5f) * metrics.cellSize
        val aqua = intArrayOf(
            Color.parseColor("#4FB4D8"),
            Color.parseColor("#89D8F2"),
            Color.parseColor("#E2F8FF"),
            Color.parseColor("#58C4A0")
        )
        for (i in 0 until 10) {
            val angle = (2.0 * PI * i) / 10.0
            val speed = 36f + (i % 3) * 18f
            particles.add(
                PollenParticle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 20f,
                    radius = 3.0f + (i % 2) * 1.6f,
                    color = aqua[i % aqua.size],
                    life = 0f,
                    maxLife = 0.55f + (i % 3) * 0.12f
                )
            )
        }
        banners.add(
            FloatingBanner(
                x = cx,
                y = cy - metrics.cellSize * 0.15f,
                text = "+$vineBonus Vine",
                color = Color.parseColor("#196F8C")
            )
        )
    }

    private fun startAnimationLoop() {
        if (!isAnimating) {
            isAnimating = true
            lastFrameMs = 0L
            postOnAnimation(frameRunnable)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cols = session?.board?.cols ?: 5
        val rows = session?.board?.rows ?: 5
        metrics = renderer.computeMetrics(w, h, cols, rows)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = session ?: return
        renderer.render(
            canvas = canvas,
            metrics = metrics,
            session = s,
            activePoints = inputHandler.activePoints,
            pointerX = pointerX,
            pointerY = pointerY,
            bloomProgressMap = bloomProgressMap,
            particles = particles,
            banners = banners,
            flash = flash,
            hintCoord = hintCoord
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val s = session ?: return false
        if (s.status != GameSession.SessionOutcome.ACTIVE) return false

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val pt = inputHandler.findNearestIntersection(event.x, event.y, metrics, 0.45f)
                if (pt != null) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                    inputHandler.startPath(pt)
                    pointerX = event.x
                    pointerY = event.y
                    onActiveVineChanged?.invoke(0)
                    onFeedback?.invoke(null, false)
                    soundManager.playStartVine()
                    triggerHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!inputHandler.isDrawing) return false
                pointerX = event.x
                pointerY = event.y
                val nearest = inputHandler.findNearestIntersection(event.x, event.y, metrics, 0.48f)
                if (nearest != null) {
                    when (val res = inputHandler.stepToward(nearest, event.x, event.y, metrics)) {
                        is VineInputHandler.MoveResult.Progressed -> {
                            onActiveVineChanged?.invoke(res.edgeCount)
                            soundManager.playDrawSegment(res.edgeCount)
                            triggerHaptic(HapticFeedbackConstants.CLOCK_TICK)
                            if (res.edgeCount > s.remainingVine) {
                                onFeedback?.invoke(
                                    "Vine budget exceeded (${res.edgeCount}/${s.remainingVine}).",
                                    true
                                )
                            } else {
                                onFeedback?.invoke(null, false)
                            }
                        }
                        is VineInputHandler.MoveResult.RejectedStep -> {
                            val msg = when (res.reason) {
                                AppendStepResult.REPEATED_EDGE -> "Cannot trace over the same vine edge."
                                AppendStepResult.SELF_INTERSECTING -> "Vine paths cannot cross themselves."
                                else -> null
                            }
                            if (msg != null) onFeedback?.invoke(msg, true)
                        }
                        is VineInputHandler.MoveResult.Closed -> {
                            pointerX = null
                            pointerY = null
                            onActiveVineChanged?.invoke(0)
                            val outcome = onLoopSubmitted?.invoke(res.loopPoints)
                            if (outcome != null) {
                                flash = FlashStroke(res.loopPoints, outcome.valid)
                                startAnimationLoop()
                                if (!outcome.valid) {
                                    soundManager.playInvalidPath()
                                    val rejectConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        HapticFeedbackConstants.REJECT
                                    } else {
                                        HapticFeedbackConstants.LONG_PRESS
                                    }
                                    triggerHaptic(rejectConst)
                                    onFeedback?.invoke(outcome.message, true)
                                } else {
                                    val confirmConst = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        HapticFeedbackConstants.CONTEXT_CLICK
                                    } else {
                                        HapticFeedbackConstants.VIRTUAL_KEY
                                    }
                                    triggerHaptic(confirmConst)
                                    onFeedback?.invoke(null, false)
                                }
                            }
                        }
                        VineInputHandler.MoveResult.Ignored -> Unit
                    }
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!inputHandler.isDrawing) return false
                pointerX = null
                pointerY = null
                val len = inputHandler.cancelPath()
                onActiveVineChanged?.invoke(0)
                if (len >= 3) {
                    onFeedback?.invoke("Return to the starting dot to close the loop.", false)
                }
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /** A short burst of petals and a label in the middle of the garden. */
    fun celebrateCombo(text: String, rank: Int) {
        val s = session ?: return
        val cx = metrics.boardLeft + s.board.cols * metrics.cellSize / 2f
        val cy = metrics.boardTop + s.board.rows * metrics.cellSize / 2f
        val color = when {
            rank >= 4 -> Color.parseColor("#8E5CE0")
            rank == 3 -> Color.parseColor("#E0559A")
            rank == 2 -> Color.parseColor("#F09A2A")
            else -> Color.parseColor("#3E9E5C")
        }
        banners.add(FloatingBanner(x = cx, y = cy, text = text, color = color))
        val burst = 10 + rank * 8
        for (i in 0 until burst) {
            val angle = (2.0 * PI * i) / burst
            val speed = 70f + (i % 4) * 34f
            particles.add(
                PollenParticle(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 30f,
                    radius = 3.2f + (i % 3) * 1.6f,
                    color = if (i % 2 == 0) color else Color.parseColor("#FFF0A8"),
                    life = 0f,
                    maxLife = 0.8f + (i % 3) * 0.15f
                )
            )
        }
        startAnimationLoop()
    }

    private fun triggerHaptic(constant: Int) {
        if (hapticsEnabled) {
            performHapticFeedback(constant)
        }
    }
}
