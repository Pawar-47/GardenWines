package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.bloombound.R

/**
 * Home screen from bloombound_home.html: carved BloomBound sign, the tagline,
 * a monarch butterfly, the glossy Play pill and four parchment menu buttons.
 */
class MainMenuView(
    context: Context,
    private val onPlayClick: () -> Unit,
    private val onLevelSelectClick: () -> Unit,
    private val onGuideClick: () -> Unit,
    private val onSettingsClick: () -> Unit,
    private val onCollectionClick: () -> Unit = onLevelSelectClick
) : FrameLayout(context) {

    var startLevelNumber: Int = 1
        set(value) {
            field = value
            playLevelText.text = "Level $value"
        }

    private val playLevelText: TextView

    private fun d(value: Float): Int = Style.dp(context, value)

    init {
        background = MeadowDrawable(context, veil = 0)

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(16f), d(22f), d(16f), d(22f))
        }
        addView(column, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Sign crest: leafy vine with a pink blossom
        column.addView(
            VineCrestView(context),
            LinearLayout.LayoutParams(d(150f), d(52f)).apply { bottomMargin = -d(16f) }
        )

        // Carved wooden plaque
        val plaque = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_plaque_wood)
            minimumHeight = d(70f)
        }
        plaque.addView(
            PlaqueTitleView(context, "BloomBound", 32f),
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        column.addView(plaque, LinearLayout.LayoutParams(d(330f), d(74f)))

        // Tagline
        val tagline = TextView(context).apply {
            text = "Draw • Bloom • Enjoy"
            textSize = 16f
            typeface = Style.display(context)
            setTextColor(Style.PARCHMENT_INK)
            gravity = Gravity.CENTER
            setShadowLayer(4f, 0f, 1f, Color.parseColor("#FFFBF0"))
        }
        column.addView(tagline, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(8f)
        })

        // Butterfly accent
        column.addView(
            MonarchView(context),
            LinearLayout.LayoutParams(d(64f), d(56f)).apply {
                topMargin = d(6f)
                gravity = Gravity.END
                marginEnd = d(18f)
            }
        )

        column.addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))

        // Play pill with its own blossom accent
        val playHolder = FrameLayout(context)
        val play = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_play_pill)
            isClickable = true
            setOnClickListener {
                onPlayClick()
                bounce(this)
            }
            setPadding(d(18f), d(8f), d(22f), d(8f))
        }
        play.addView(
            BloomIconView(context, BloomIconView.Kind.PLAY, Color.WHITE),
            LinearLayout.LayoutParams(d(34f), d(34f)).apply { marginEnd = d(12f) }
        )
        val playTextColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        playTextColumn.addView(TextView(context).apply {
            text = "Play"
            textSize = 26f
            typeface = Style.display(context)
            setTextColor(Color.WHITE)
        })
        playLevelText = TextView(context).apply {
            text = "Level $startLevelNumber"
            textSize = 13f
            typeface = Style.body(context)
            setTextColor(Color.parseColor("#F8FFEF"))
        }
        playTextColumn.addView(playLevelText)
        play.addView(playTextColumn)
        playHolder.addView(play, FrameLayout.LayoutParams(d(270f), d(64f)).apply { gravity = Gravity.CENTER })
        playHolder.addView(
            DaisyView(context),
            FrameLayout.LayoutParams(d(38f), d(38f)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = 0
                marginEnd = d(4f)
            }
        )
        column.addView(playHolder, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(6f)
        })

        // Secondary menu
        val menu = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        menu.addView(pill("Garden Map", BloomIconView.Kind.GRID, onLevelSelectClick))
        menu.addView(pill("Garden Collection", BloomIconView.Kind.FLOWER, onCollectionClick))
        menu.addView(pill("Settings", BloomIconView.Kind.GEAR, onSettingsClick))
        menu.addView(pill("Help", BloomIconView.Kind.HELP, onGuideClick))
        column.addView(menu, LinearLayout.LayoutParams(d(240f), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(12f)
        })
    }

    fun updateHighestUnlocked(level: Int) {
        startLevelNumber = level
    }

    private fun pill(label: String, icon: BloomIconView.Kind, action: () -> Unit): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundResource(R.drawable.bg_parchment_pill)
            isClickable = true
            setOnClickListener {
                action()
                bounce(this)
            }
        }
        row.addView(
            BloomIconView(context, icon, Style.WOOD_MID),
            LinearLayout.LayoutParams(d(20f), d(20f)).apply { marginEnd = d(8f) }
        )
        row.addView(TextView(context).apply {
            text = label
            textSize = 13f
            typeface = Style.body(context)
            setTextColor(Style.PARCHMENT_INK)
            includeFontPadding = false
            isSingleLine = true
        })
        val params = LinearLayout.LayoutParams(d(240f), d(46f))
        params.topMargin = d(8f)
        row.layoutParams = params
        return row
    }

    private fun bounce(view: View) {
        view.animate().translationY(d(2f).toFloat()).setDuration(90).withEndAction {
            view.animate().translationY(0f).setDuration(90).start()
        }.start()
    }
}
