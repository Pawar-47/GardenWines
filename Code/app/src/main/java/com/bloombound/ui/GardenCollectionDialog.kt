package com.bloombound.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.bloombound.R
import com.bloombound.levels.LevelData
import com.bloombound.progression.ProgressManager

/**
 * Garden Collection: the flower varieties planted across the garden, the stars earned
 * and the badges the player has unlocked by playing well.
 */
class GardenCollectionDialog(
    context: Context,
    private val progressManager: ProgressManager,
    private val levels: List<LevelData>
) : Dialog(context) {

    private fun d(value: Float): Int = Style.dp(context, value)

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawableResource(android.R.color.transparent)

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_parchment_panel)
            setPadding(d(16f), d(14f), d(16f), d(14f))
        }

        panel.addView(TextView(context).apply {
            text = "Garden Collection"
            textSize = 22f
            typeface = Style.display(context)
            setTextColor(Style.ON_SURFACE)
            gravity = Gravity.CENTER
            includeFontPadding = false
        })

        val solved = levels.count { progressManager.isLevelCompleted(it.id) }
        val stars = levels.sumOf { progressManager.getStars(it.id) }
        panel.addView(TextView(context).apply {
            text = "$solved/${levels.size} gardens solved   ·   $stars/${levels.size * 3} stars"
            textSize = 12f
            typeface = Style.mono(context)
            setTextColor(Style.WOOD_MID)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(0, d(4f), 0, d(6f))
        })

        val scroll = ScrollView(context)
        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)

        val varieties = listOf(
            "Tulip" to BloomFlower.PINK,
            "Buttercup" to BloomFlower.YELLOW,
            "Anemone" to BloomFlower.MAGENTA,
            "Daisy" to BloomFlower.BLUE,
            "Lavender" to BloomFlower.PURPLE
        )
        for ((name, palette) in varieties) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, d(5f), 0, d(5f))
            }
            row.addView(
                BloomBadgeView(context, palette),
                LinearLayout.LayoutParams(d(38f), d(38f)).apply { marginEnd = d(10f) }
            )
            row.addView(TextView(context).apply {
                text = name
                textSize = 14f
                typeface = Style.body(context)
                setTextColor(Style.PARCHMENT_INK)
                includeFontPadding = false
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(context).apply {
                text = if (solved > 0) "in bloom" else "not planted yet"
                textSize = 11f
                typeface = Style.body(context)
                setTextColor(if (solved > 0) Style.LEAF_DEEP else Style.OUTLINE)
                includeFontPadding = false
            })
            list.addView(row)
        }

        panel.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        panel.addView(TextView(context).apply {
            text = "Close"
            textSize = 14f
            typeface = Style.body(context)
            setTextColor(Style.PARCHMENT_INK)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setBackgroundResource(R.drawable.bg_parchment_pill)
            setPadding(d(10f), d(10f), d(10f), d(10f))
            setOnClickListener { dismiss() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(44f)).apply {
            topMargin = d(10f)
        })

        setContentView(panel, ViewGroup.LayoutParams(d(330f), ViewGroup.LayoutParams.WRAP_CONTENT))
    }
}

/** One flower variety drawn at collection size. */
class BloomBadgeView(context: Context, private val palette: BloomFlower.Palette) : android.view.View(context) {

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        BloomFlower.draw(
            canvas = canvas,
            cx = width / 2f,
            cy = height / 2f,
            size = size,
            palette = palette,
            open = 1f,
            glow = false
        )
    }
}
