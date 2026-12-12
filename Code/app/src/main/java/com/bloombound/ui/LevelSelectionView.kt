package com.bloombound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.bloombound.R
import com.bloombound.levels.LevelData
import com.bloombound.progression.ProgressManager

/**
 * Garden Map from bloombound_garden_map.html: a winding path of flower nodes over
 * the meadow, three-star marks, locked buds, the World 1 signpost and the next arrow.
 */
class LevelSelectionView(
    context: Context,
    private val levels: List<LevelData>,
    private val progressManager: ProgressManager,
    private val onSelectLevel: (Int) -> Unit,
    private val onBack: () -> Unit
) : LinearLayout(context) {

    private val map: MapView

    private fun d(value: Float): Int = Style.dp(context, value)

    init {
        orientation = VERTICAL
        background = MeadowDrawable(context, veil = 20)
        setPadding(d(16f), d(16f), d(16f), d(10f))

        // Header: home, plaque, blossom counter
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(iconButton(BloomIconView.Kind.HOME, onBack))

        val plaque = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_plaque_level)
        }
        plaque.addView(TextView(context).apply {
            text = "Garden Map"
            textSize = 20f
            typeface = Style.display(context)
            setTextColor(Style.ON_SURFACE)
            gravity = Gravity.CENTER
            includeFontPadding = false
            isSingleLine = true
        }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        header.addView(plaque, LinearLayout.LayoutParams(0, d(46f), 1f).apply {
            marginStart = d(8f)
            marginEnd = d(8f)
        })

        val blossoms = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_parchment_pill)
            setPadding(d(8f), d(4f), d(4f), d(4f))
        }
        blossoms.addView(BloomIconView(context, BloomIconView.Kind.FLOWER, Style.BLOSSOM_PINK), LinearLayout.LayoutParams(d(16f), d(16f)))
        blossoms.addView(TextView(context).apply {
            text = levels.sumOf { progressManager.getStars(it.id) }.toString()
            textSize = 16f
            typeface = Style.mono(context)
            setTextColor(Style.PARCHMENT_INK)
            setPadding(d(4f), 0, d(4f), 0)
        })
        blossoms.addView(View(context).apply { setBackgroundResource(R.drawable.bg_gold_round) }, LinearLayout.LayoutParams(d(22f), d(22f)))
        header.addView(blossoms)

        addView(header, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(48f)))

        map = MapView()
        addView(map, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
            topMargin = d(8f)
            bottomMargin = d(8f)
        })

        // Footer: World 1 signpost and next arrow
        val footer = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val world = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_plaque_level)
            rotation = -2f
        }
        world.addView(TextView(context).apply {
            text = "World 1"
            textSize = 22f
            typeface = Style.display(context)
            setTextColor(Style.ON_SURFACE)
        })
        world.addView(TextView(context).apply {
            text = "Spring Meadow"
            textSize = 13f
            typeface = Style.body(context)
            setTextColor(Style.ON_SURFACE)
        })
        footer.addView(world, LinearLayout.LayoutParams(d(180f), d(58f)))
        footer.addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
        footer.addView(
            iconButton(BloomIconView.Kind.FORWARD, onBack).apply { background = context.getDrawable(R.drawable.bg_gold_round) }
        )
        addView(footer, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(58f)))
    }

    fun refresh() {
        map.invalidate()
    }

    private fun iconButton(kind: BloomIconView.Kind, action: () -> Unit): FrameLayout {
        val holder = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_parchment_pill)
            isClickable = true
            setOnClickListener { view ->
                action()
                view.animate().translationY(d(2f).toFloat()).setDuration(90).withEndAction {
                    view.animate().translationY(0f).setDuration(90).start()
                }.start()
            }
        }
        holder.addView(BloomIconView(context, kind), FrameLayout.LayoutParams(d(26f), d(26f)).apply { gravity = Gravity.CENTER })
        holder.layoutParams = LinearLayout.LayoutParams(d(48f), d(48f))
        return holder
    }

    /** The path and its flower nodes, placed on the design's percentages. */
    private inner class MapView : View(context) {

        private val spots = listOf(
            floatArrayOf(0.84f, 0.85f),
            floatArrayOf(0.54f, 0.77f),
            floatArrayOf(0.24f, 0.67f),
            floatArrayOf(0.28f, 0.53f),
            floatArrayOf(0.58f, 0.46f),
            floatArrayOf(0.82f, 0.37f),
            floatArrayOf(0.62f, 0.26f),
            floatArrayOf(0.36f, 0.18f),
            floatArrayOf(0.18f, 0.06f)
        )

        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            BloomFlower.TypefaceHolder.display = Style.display(context)
            setWillNotDraw(false)
            isClickable = true
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            // The winding garden path
            pathPaint.color = Color.parseColor("#E7D3B0")
            pathPaint.strokeWidth = d(26f).toFloat()
            val path = android.graphics.Path()
            path.moveTo(spots[0][0] * w, spots[0][1] * h)
            for (i in 1 until spots.size) {
                val fromX = spots[i - 1][0] * w
                val fromY = spots[i - 1][1] * h
                val toX = spots[i][0] * w
                val toY = spots[i][1] * h
                path.cubicTo(
                    (fromX + toX) / 2f, fromY,
                    (fromX + toX) / 2f, toY,
                    toX, toY
                )
            }
            canvas.drawPath(path, pathPaint)
            pathPaint.color = Color.parseColor("#CDB58C")
            pathPaint.strokeWidth = d(3f).toFloat()
            stroke.color = pathPaint.color
            stroke.strokeWidth = pathPaint.strokeWidth
            canvas.drawPath(path, stroke)

            val highest = progressManager.highestUnlockedLevel
            val radius = d(28f).toFloat()
            for ((index, spot) in spots.withIndex()) {
                val levelId = index + 1
                if (levelId > levels.size) continue
                val cx = spot[0] * w
                val cy = spot[1] * h
                val locked = levelId > highest
                fill.color = Color.argb(48, 37, 25, 15)
                canvas.drawCircle(cx, cy + d(4f), radius, fill)
                BloomFlower.drawNode(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    locked = locked,
                    number = levelId.toString(),
                    textPaint = textPaint,
                    starPaint = starPaint
                )
                if (!locked) {
                    BloomFlower.drawStars(
                        canvas = canvas,
                        cx = cx,
                        cy = cy + radius * 0.95f,
                        radius = radius,
                        stars = progressManager.getStars(levelId),
                        paint = starPaint
                    )
                } else {
                    textPaint.textSize = radius * 0.42f
                    textPaint.color = Style.PARCHMENT_INK
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.typeface = Style.body(context)
                    fill.color = Color.parseColor("#FBF0D9")
                    val labelWidth = radius * 0.9f
                    canvas.drawRoundRect(
                        cx - labelWidth / 2f,
                        cy + radius * 0.78f,
                        cx + labelWidth / 2f,
                        cy + radius * 1.2f,
                        radius * 0.21f,
                        radius * 0.21f,
                        fill
                    )
                    canvas.drawText(levelId.toString(), cx, cy + radius * 1.1f, textPaint)
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action != MotionEvent.ACTION_UP) return true
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return true
            val highest = progressManager.highestUnlockedLevel
            val radius = d(28f).toFloat()
            for ((index, spot) in spots.withIndex()) {
                val levelId = index + 1
                if (levelId > levels.size || levelId > highest) continue
                val dx = event.x - spot[0] * w
                val dy = event.y - spot[1] * h
                if (dx * dx + dy * dy <= radius * radius * 1.6f) {
                    onSelectLevel(levelId)
                    performClick()
                    return true
                }
            }
            return true
        }
    }
}
