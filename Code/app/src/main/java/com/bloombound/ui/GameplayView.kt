package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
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

/**
 * Gameplay screen from bloombound_level_1.html: home/level/pause header, objective
 * banner, the soil board in its vine frame, the hint ribbon, the loops/vine/pollen bar
 * and the five-button action dock.
 */
class GameplayView(
    context: Context,
    soundManager: SoundManager,
    private val onPauseClick: () -> Unit,
    private val onGuideClick: () -> Unit,
    private val onUndoClick: () -> Unit,
    private val onRestartClick: () -> Unit,
    private val onLoopSubmitted: (List<GridPoint>) -> LoopValidationResult,
    private val onBooster: (Booster) -> Unit,
    private val onHomeClick: () -> Unit = onPauseClick
) : LinearLayout(context) {

    private val levelTitle: TextView
    private val bloomCounter: TextView
    private val objectiveText: TextView
    private val feedbackText: TextView
    private val loopsValue: TextView
    private val vineValue: TextView
    private val pollenBar: ProgressBar
    private val boardCanvas: BotanicalCanvasView
    private val boostCounts = ArrayList<TextView>()
    private val hintCounts = ArrayList<TextView>()

    private fun d(value: Float): Int = Style.dp(context, value)

    init {
        orientation = VERTICAL
        background = MeadowDrawable(context, veil = 70)
        setPadding(d(16f), d(14f), d(16f), d(14f))

        // ---- Header: home, level plaque, pause
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(roundButton(BloomIconView.Kind.HOME, onHomeClick))

        val plaque = FrameLayout(context).apply { setBackgroundResource(R.drawable.bg_plaque_level) }
        levelTitle = TextView(context).apply {
            text = "Level 1"
            textSize = 22f
            typeface = Style.display(context)
            setTextColor(Style.ON_SURFACE)
            gravity = Gravity.CENTER
            includeFontPadding = false
            isSingleLine = true
        }
        plaque.addView(levelTitle, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        header.addView(plaque, LinearLayout.LayoutParams(0, d(46f), 1f).apply {
            marginStart = d(8f)
            marginEnd = d(8f)
        })
        header.addView(roundButton(BloomIconView.Kind.PAUSE, onPauseClick))
        addView(header, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(48f)))

        // ---- Objective banner
        val objective = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_parchment_pill)
            setPadding(d(12f), d(8f), d(12f), d(8f))
        }
        objective.addView(
            BloomIconView(context, BloomIconView.Kind.FLOWER, Style.BLOSSOM_PINK),
            LinearLayout.LayoutParams(d(26f), d(26f)).apply { marginEnd = d(8f) }
        )
        objectiveText = TextView(context).apply {
            textSize = 14f
            typeface = Style.body(context)
            setTextColor(Style.PARCHMENT_INK)
            maxLines = 1
            includeFontPadding = false
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        objective.addView(objectiveText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bloomCounter = TextView(context).apply {
            text = "0 / 25"
            textSize = 14f
            typeface = Style.mono(context)
            setTextColor(Style.PARCHMENT_INK)
            includeFontPadding = false
            isSingleLine = true
        }
        objective.addView(bloomCounter)
        addView(objective, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(10f)
        })

        // ---- Board in its vine frame, with white daisies on the corners
        val frame = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_vine_frame)
            setPadding(d(12f), d(12f), d(12f), d(12f))
        }
        boardCanvas = BotanicalCanvasView(context, soundManager)
        boardCanvas.onLoopSubmitted = onLoopSubmitted
        frame.addView(boardCanvas, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val daisyPositions = listOf(
            Gravity.TOP or Gravity.START,
            Gravity.TOP or Gravity.END,
            Gravity.BOTTOM or Gravity.START,
            Gravity.BOTTOM or Gravity.END
        )
        for (gravity in daisyPositions) {
            frame.addView(
                DaisyView(context),
                FrameLayout.LayoutParams(d(26f), d(26f)).apply { this.gravity = gravity }
            )
        }
        addView(frame, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = d(10f)
        })

        // ---- Hint ribbon
        val hint = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_parchment_panel)
            setPadding(d(12f), d(7f), d(12f), d(7f))
        }
        hint.addView(
            BloomIconView(context, BloomIconView.Kind.BULB, Style.GOLD_DEEP),
            LinearLayout.LayoutParams(d(22f), d(22f)).apply { marginEnd = d(8f) }
        )
        feedbackText = TextView(context).apply {
            text = "Draw a loop around flowers to make them bloom!"
            textSize = 13f
            typeface = Style.body(context)
            setTextColor(Style.PARCHMENT_INK)
        }
        hint.addView(feedbackText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        hint.setOnClickListener { onGuideClick() }
        addView(hint, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(10f)
        })

        // ---- Loops, vine and pollen
        val status = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_parchment_panel)
            setPadding(d(12f), d(6f), d(12f), d(6f))
        }
        val loopsCell = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        loopsCell.addView(icon(BloomIconView.Kind.LOOP, Style.LEAF_DEEP))
        loopsValue = counter()
        loopsCell.addView(loopsValue)
        status.addView(loopsCell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val vineCell = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        vineCell.addView(icon(BloomIconView.Kind.LEAF, Style.LEAF_BRIGHT))
        vineValue = counter()
        vineCell.addView(vineValue)
        status.addView(vineCell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val pollenCell = LinearLayout(context).apply {
            orientation = VERTICAL
        }
        val pollenTop = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        pollenTop.addView(icon(BloomIconView.Kind.FLOWER, Style.BLOSSOM_PINK))
        pollenTop.addView(TextView(context).apply {
            text = "Pollen"
            textSize = 11f
            typeface = Style.body(context)
            setTextColor(Style.WOOD_MID)
        })
        pollenCell.addView(pollenTop)
        pollenBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable = context.getDrawable(R.drawable.bg_pollen_fill)
            background = context.getDrawable(R.drawable.bg_pollen_track)
        }
        pollenCell.addView(pollenBar, LinearLayout.LayoutParams(d(92f), d(10f)).apply { topMargin = d(3f) })
        status.addView(pollenCell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        addView(status, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(8f)
        })

        // ---- Action dock
        val dock = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        dock.addView(dockButton(BloomIconView.Kind.SEARCH, "Hint", Style.SKY_BLUE, hintCount = true))
        dock.addView(dockButton(BloomIconView.Kind.LEAF, "+Vine", Style.LEAF_BRIGHT, booster = Booster.VINE_EXTENSION))
        dock.addView(dockButton(BloomIconView.Kind.FLOWER, "Bloom", Style.BLOSSOM_PINK, booster = Booster.FLOWER_BOOST))
        dock.addView(dockButton(BloomIconView.Kind.UNDO, "Undo", Style.PARCHMENT_INK))
        dock.addView(dockButton(BloomIconView.Kind.REFRESH, "Restart", Style.PARCHMENT_INK))

        addView(dock, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(68f)).apply {
            topMargin = d(8f)
        })
    }

    private fun icon(kind: BloomIconView.Kind, color: Int): BloomIconView =
        BloomIconView(context, kind, color).apply {
            layoutParams = LinearLayout.LayoutParams(d(20f), d(20f)).apply { marginEnd = d(6f) }
        }

    private fun counter(): TextView = TextView(context).apply {
        textSize = 16f
        typeface = Style.mono(context)
        setTextColor(Style.PARCHMENT_INK)
    }

    private fun roundButton(kind: BloomIconView.Kind, action: () -> Unit): FrameLayout {
        val holder = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_parchment_pill)
            isClickable = true
            setOnClickListener {
                action()
                press(this)
            }
        }
        holder.addView(
            BloomIconView(context, kind),
            FrameLayout.LayoutParams(d(24f), d(24f)).apply { gravity = Gravity.CENTER }
        )
        holder.layoutParams = LinearLayout.LayoutParams(d(48f), d(48f))
        return holder
    }

    private fun dockButton(
        kind: BloomIconView.Kind,
        label: String,
        tint: Int,
        booster: Booster? = null,
        hintCount: Boolean = false
    ): LinearLayout {
        val cell = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_parchment_panel)
            isClickable = true
            setPadding(d(2f), d(4f), d(2f), d(4f))
            setOnClickListener {
                press(this)
                when {
                    hintCount -> onGuideClick()
                    booster != null -> onBooster(booster)
                    kind == BloomIconView.Kind.UNDO -> onUndoClick()
                    else -> onRestartClick()
                }
            }
        }
        cell.addView(icon(kind, tint))
        cell.addView(TextView(context).apply {
            text = label
            textSize = 10f
            typeface = Style.body(context)
            setTextColor(Style.PARCHMENT_INK)
            includeFontPadding = false
            isSingleLine = true
        })
        val count = TextView(context).apply {
            text = "(0)"
            textSize = 10f
            typeface = Style.body(context)
            setTextColor(Style.WOOD_MID)
            includeFontPadding = false
            isSingleLine = true
        }
        when {
            booster != null -> boostCounts.add(count)
            hintCount -> hintCounts.add(count)
        }
        cell.addView(count)
        cell.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
            marginStart = d(2f)
            marginEnd = d(2f)
        }
        return cell
    }

    private fun press(view: android.view.View) {
        view.animate().translationY(d(2f).toFloat()).setDuration(90).withEndAction {
            view.animate().translationY(0f).setDuration(90).start()
        }.start()
    }

    fun bindSession(session: GameSession, totalLevels: Int) {
        boardCanvas.setSession(session)
        levelTitle.text = "Level ${session.level.id}"
        val bloomed = session.board.bloomedCount()
        val required = session.level.requiredFlowerCount
        bloomCounter.text = "$bloomed / $required"

        val counters = ObjectiveManager.Counters(
            bloomed = bloomed,
            required = required,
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
        objectiveText.text = primary?.objective?.description ?: "Bloom every flower"
        val bonus = goals.getOrNull(1)
        if (bonus != null) {
            feedbackText.text = if (bonus.done) {
                "Bonus complete · ${bonus.objective.description}"
            } else {
                "Bonus · ${bonus.objective.description}"
            }
        } else {
            feedbackText.text = session.level.hint
        }
        feedbackText.visibility = android.view.View.VISIBLE

        loopsValue.text = session.remainingLoops.toString()
        vineValue.text = session.remainingVine.toString()
        pollenBar.progress = session.pollen
        for (label in boostCounts) label.text = "(${session.charges})"
        for (label in hintCounts) label.text = "(${session.charges})"
    }

    fun showMessage(text: String, isError: Boolean) {
        feedbackText.text = text
        feedbackText.setTextColor(if (isError) Color.parseColor("#BA1A1A") else Style.PARCHMENT_INK)
    }

    fun highlightHint(coord: com.bloombound.board.CellCoord?) {
        boardCanvas.hintCoord = coord
        boardCanvas.invalidate()
    }

    var hapticsEnabled: Boolean
        get() = boardCanvas.hapticsEnabled
        set(value) {
            boardCanvas.hapticsEnabled = value
        }

    fun celebrateCombo(label: String?, count: Int) {
        if (label == null) return
        boardCanvas.celebrateCombo(label, count)
    }
}
