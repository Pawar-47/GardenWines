package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.bloombound.R
import com.bloombound.audio.SoundManager
import com.bloombound.board.GridPoint
import com.bloombound.drawing.LoopValidationResult
import com.bloombound.game.GameSession
import com.bloombound.gameplay.Booster
import com.bloombound.gameplay.ObjectiveManager

class GameplayView(
    context: Context,
    soundManager: SoundManager,
    private val onPauseClick: () -> Unit,
    private val onGuideClick: () -> Unit,
    private val onUndoClick: () -> Unit,
    private val onRestartClick: () -> Unit,
    private val onLoopSubmitted: (List<GridPoint>) -> LoopValidationResult,
    private val onBooster: (Booster) -> Unit
) : LinearLayout(context) {

    private val levelSubtitle: TextView
    private val levelTitle: TextView
    private val bloomCountText: TextView
    private val bloomProgress: ProgressBar
    private val boardCanvas: BotanicalCanvasView
    private lateinit var feedbackText: TextView
    private val loopsText: TextView
    private lateinit var vineText: TextView
    private val undoButton: Button
    private lateinit var objectiveText: TextView
    private lateinit var secondaryText: TextView
    private lateinit var pollenBar: ProgressBar
    private lateinit var chargesText: TextView
    private val boosterButtons = ArrayList<Button>()
    private val hintButton: ImageButton

    private var currentSession: GameSession? = null
    private var showHint = false

    var hapticsEnabled: Boolean
        get() = boardCanvas.hapticsEnabled
        set(value) {
            boardCanvas.hapticsEnabled = value
        }

    init {
        orientation = VERTICAL
        background = GardenBackdropDrawable(context, 3)

        val dp = resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        // Top section
        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(16), d(12), d(16), d(8))
        }

        val titleCol = LinearLayout(context).apply { orientation = VERTICAL }
        levelSubtitle = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#556E5C"))
            typeface = Typeface.DEFAULT_BOLD
        }
        levelTitle = TextView(context).apply {
            textSize = 20f
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(Color.parseColor("#1B3724"))
        }
        titleCol.addView(levelSubtitle)
        titleCol.addView(levelTitle)
        topRow.addView(titleCol, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val guideBtn = ImageButton(context).apply {
            setImageResource(R.drawable.ic_help)
            setBackgroundResource(R.drawable.bg_button_secondary)
            contentDescription = "Field Guide"
            setPadding(d(10), d(10), d(10), d(10))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { onGuideClick() }
        }
        topRow.addView(guideBtn, LayoutParams(d(44), d(44)).apply { marginEnd = d(8) })

        hintButton = ImageButton(context).apply {
            setImageResource(R.drawable.ic_lightbulb)
            setBackgroundResource(R.drawable.bg_button_secondary)
            contentDescription = "Hint"
            setPadding(d(10), d(10), d(10), d(10))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                showHint = !showHint
                updateHintButtonVisual()
                updateHintDisplay()
            }
        }
        topRow.addView(hintButton, LayoutParams(d(44), d(44)).apply { marginEnd = d(8) })

        val pauseBtn = ImageButton(context).apply {
            setImageResource(R.drawable.ic_pause)
            setBackgroundResource(R.drawable.bg_button_secondary)
            contentDescription = "Pause"
            setPadding(d(10), d(10), d(10), d(10))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { onPauseClick() }
        }
        topRow.addView(pauseBtn, LayoutParams(d(44), d(44)))
        addView(topRow)

        // Objective bar
        val objCard = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            elevation = d(2).toFloat()
            setPadding(d(16), d(10), d(16), d(10))
        }
        bloomCountText = TextView(context).apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#1B3724"))
        }
        objCard.addView(bloomCountText, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bloomProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable = context.getDrawable(R.drawable.bg_progress_bloom)
        }
        objCard.addView(bloomProgress, LayoutParams(d(140), d(10)))
        addView(objCard, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = d(16)
            marginEnd = d(16)
            bottomMargin = d(4)
        })

        // Objective panel: the garden's goal and its optional bonus goal
        val objectiveCard = LinearLayout(context).apply {
            orientation = VERTICAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            elevation = d(2).toFloat()
            setPadding(d(16), d(6), d(16), d(6))
        }
        objectiveText = TextView(context).apply {
            textSize = 12.5f
            typeface = Style.strong(context)
            setTextColor(Color.parseColor("#2E6B40"))
        }
        objectiveCard.addView(objectiveText)
        secondaryText = TextView(context).apply {
            textSize = 11.5f
            typeface = Style.body(context)
            setTextColor(Color.parseColor("#5A7060"))
            visibility = android.view.View.GONE
        }
        objectiveCard.addView(secondaryText)
        addView(objectiveCard, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = d(16)
            marginEnd = d(16)
            bottomMargin = d(4)
        })

        // Center Canvas
        boardCanvas = BotanicalCanvasView(context, soundManager).apply {
            onLoopSubmitted = { pts -> this@GameplayView.onLoopSubmitted(pts) }
            onFeedback = { msg, isErr ->
                if (msg != null) {
                    feedbackText.text = msg
                    feedbackText.setTextColor(
                        if (isErr) Color.parseColor("#B54638") else Color.parseColor("#396146")
                    )
                } else {
                    updateHintDisplay()
                }
            }
            onActiveVineChanged = { activeLen ->
                val s = currentSession
                if (s != null) {
                    vineText.text = if (activeLen > 0) {
                        "${s.remainingVine} (-$activeLen)"
                    } else {
                        "${s.remainingVine}"
                    }
                    vineText.setTextColor(
                        if (s.remainingVine - activeLen < 0) Color.parseColor("#B54638")
                        else Color.parseColor("#1B3724")
                    )
                }
            }
        }
        addView(boardCanvas, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Feedback line
        feedbackText = TextView(context).apply {
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#5B7060"))
            setPadding(d(16), d(2), d(16), d(6))
        }
        addView(feedbackText)

        // Pollen meter: fills as the garden blooms, and pays out garden charges
        val pollenRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(18), d(2), d(18), d(2))
        }
        pollenRow.addView(TextView(context).apply {
            text = "Pollen"
            textSize = 11f
            typeface = Style.strong(context)
            setTextColor(Color.parseColor("#7A5E2A"))
        })
        pollenBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable = context.getDrawable(R.drawable.bg_progress_bloom)
        }
        pollenRow.addView(pollenBar, LayoutParams(0, d(8), 1f).apply {
            marginStart = d(8)
            marginEnd = d(8)
        })
        chargesText = TextView(context).apply {
            text = "0"
            textSize = 14f
            typeface = Style.strong(context)
            setTextColor(Color.parseColor("#7A5E2A"))
        }
        pollenRow.addView(chargesText)
        addView(pollenRow, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Garden abilities: earned with pollen, never bought
        val boosterRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(d(12), d(2), d(12), d(2))
        }
        fun addBooster(booster: Booster, label: String) {
            val b = Button(context).apply {
                text = label
                isAllCaps = false
                textSize = 11.5f
                typeface = Style.strong(context)
                setTextColor(Color.parseColor("#24412D"))
                setBackgroundResource(R.drawable.bg_button_secondary)
                setOnClickListener { onBooster(booster) }
            }
            boosterButtons.add(b)
            boosterRow.addView(b, LayoutParams(0, d(36), 1f).apply {
                marginStart = d(4)
                marginEnd = d(4)
            })
        }
        addBooster(Booster.BUTTERFLY_ASSIST, "Assist")
        addBooster(Booster.VINE_EXTENSION, "+Vine")
        addBooster(Booster.FLOWER_BOOST, "Bloom")
        addView(boosterRow, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = d(2)
        })

        // Bottom HUD & Actions
        val bottomCard = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            elevation = d(3).toFloat()
            setPadding(d(14), d(10), d(12), d(10))
        }

        val loopsCol = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(d(4), 0, d(6), 0)
        }
        loopsCol.addView(TextView(context).apply {
            text = "Loops"
            textSize = 11f
            setTextColor(Color.parseColor("#5A7060"))
        })
        loopsText = TextView(context).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextColor(Color.parseColor("#1B3724"))
        }
        loopsCol.addView(loopsText)
        bottomCard.addView(loopsCol, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f))

        bottomCard.addView(android.view.View(context).apply {
            setBackgroundColor(Color.parseColor("#DDD4C1"))
        }, LayoutParams(d(1), d(28)).apply {
            marginStart = d(4)
            marginEnd = d(10)
        })

        val vineCol = LinearLayout(context).apply { orientation = VERTICAL }
        vineCol.addView(TextView(context).apply {
            text = "Vine"
            textSize = 11f
            setTextColor(Color.parseColor("#5A7060"))
        })
        vineText = TextView(context).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextColor(Color.parseColor("#1B3724"))
        }
        vineCol.addView(vineText)
        bottomCard.addView(vineCol, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f))

        undoButton = Button(context).apply {
            text = "Undo"
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#24412D"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener { onUndoClick() }
        }
        bottomCard.addView(undoButton, LayoutParams(d(76), d(44)).apply { marginEnd = d(8) })

        val restartBtn = Button(context).apply {
            text = "Restart"
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#24412D"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener { onRestartClick() }
        }
        bottomCard.addView(restartBtn, LayoutParams(d(82), d(44)))

        addView(bottomCard, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = d(16)
            marginEnd = d(16)
            bottomMargin = d(16)
        })
    }

    fun bindSession(session: GameSession, totalLevels: Int) {
        if (currentSession?.level?.id != session.level.id) {
            showHint = false
            updateHintButtonVisual()
        }
        currentSession = session

        levelSubtitle.text = "Level ${session.level.id} of $totalLevels · ${session.level.chapter}"
        levelTitle.text = session.level.title

        val bloomed = session.board.bloomedCount()
        val req = session.level.requiredFlowerCount
        bloomCountText.text = "Flowers Bloomed: $bloomed / $req"
        bloomProgress.progress = ((bloomed * 100f) / req.coerceAtLeast(1)).toInt()

        val counters = ObjectiveManager.Counters(
            bloomed = bloomed,
            required = req,
            rainbow = session.board.bloomedRainbowCount(),
            golden = session.board.bloomedGoldenCount(),
            sunflowers = session.board.sunflowerCount(),
            sunflowersBloomed = session.board.bloomedSunflowerCount(),
            comboBest = session.comboBest,
            loopsUsed = session.completedLoops.size,
            vineSpent = session.level.vineBudget - session.remainingVine,
            vineBudget = session.level.vineBudget
        )
        val goals = ObjectiveManager.progressList(session.level, counters)
        val primary = goals.firstOrNull()
        objectiveText.text = if (primary == null) {
            ""
        } else {
            val mark = if (primary.done) "Goal complete · " else ""
            "$mark${primary.objective.description}  (${primary.status})"
        }
        objectiveText.setTextColor(
            if (primary?.done == true) Color.parseColor("#2E6B40") else Color.parseColor("#3C5A44")
        )
        val bonus = goals.getOrNull(1)
        if (bonus == null) {
            secondaryText.visibility = android.view.View.GONE
        } else {
            secondaryText.visibility = android.view.View.VISIBLE
            secondaryText.text = if (bonus.done) {
                "Bonus complete · ${bonus.objective.description}"
            } else {
                "Bonus · ${bonus.objective.description} (${bonus.status})"
            }
            secondaryText.setTextColor(
                if (bonus.done) Color.parseColor("#2E6B40") else Color.parseColor("#7A6A48")
            )
        }

        pollenBar.progress = session.pollen
        chargesText.text = "⚘ ${session.charges}"
        val canBoost = session.charges > 0
        for (b in boosterButtons) {
            b.isEnabled = canBoost
            b.alpha = if (canBoost) 1f else 0.45f
        }

        loopsText.text = session.remainingLoops.toString()
        vineText.text = session.remainingVine.toString()
        vineText.setTextColor(Color.parseColor("#1B3724"))

        undoButton.isEnabled = session.undoStack.isNotEmpty()
        undoButton.alpha = if (undoButton.isEnabled) 1f else 0.45f

        boardCanvas.setSession(session)
        updateHintDisplay()
    }

    fun showMessage(text: String, isError: Boolean) {
        feedbackText.text = text
        feedbackText.setTextColor(
            if (isError) Color.parseColor("#B54638") else Color.parseColor("#396146")
        )
    }

    fun highlightHint(coord: com.bloombound.board.CellCoord?) {
        boardCanvas.hintCoord = coord
        boardCanvas.invalidate()
    }

    fun celebrateCombo(label: String?, count: Int) {
        if (label == null) return
        boardCanvas.celebrateCombo(label, count)
    }

    private fun updateHintButtonVisual() {
        if (showHint) {
            hintButton.setBackgroundResource(R.drawable.bg_button_primary)
            hintButton.setColorFilter(Color.WHITE)
        } else {
            hintButton.setBackgroundResource(R.drawable.bg_button_secondary)
            hintButton.clearColorFilter()
        }
    }

    private fun updateHintDisplay() {
        val s = currentSession ?: return
        when {
            showHint -> {
                feedbackText.text = s.level.hint
                feedbackText.setTextColor(Color.parseColor("#2E6B40"))
            }
            s.board.dewdrops.any { !it.collected } -> {
                feedbackText.text = "Loop buds cleanly · enclose +Dewdrops for bonus vine"
                feedbackText.setTextColor(Color.parseColor("#5B7060"))
            }
            s.board.flowers.any { it.requiredGroupSize != null } -> {
                feedbackText.text = "Numbered buds need that exact flower count in their loop"
                feedbackText.setTextColor(Color.parseColor("#5B7060"))
            }
            else -> {
                feedbackText.text = "Drag along grid edges and close a loop around buds"
                feedbackText.setTextColor(Color.parseColor("#5B7060"))
            }
        }
    }
}
