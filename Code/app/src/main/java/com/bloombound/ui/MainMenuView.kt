package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.bloombound.R

class MainMenuView(
    context: Context,
    private val onPlayClick: () -> Unit,
    private val onLevelSelectClick: () -> Unit,
    private val onGuideClick: () -> Unit,
    private val onSettingsClick: () -> Unit
) : FrameLayout(context) {

    private val playButton: Button

    init {
        background = GardenBackdropDrawable(context, 0)

        val dp = resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val topActions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        val guideBtn = ImageButton(context).apply {
            setImageResource(R.drawable.ic_help)
            setBackgroundResource(R.drawable.bg_button_secondary)
            contentDescription = "Field Guide"
            setPadding(d(11), d(11), d(11), d(11))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { onGuideClick() }
        }
        topActions.addView(guideBtn, LinearLayout.LayoutParams(d(46), d(46)).apply {
            marginEnd = d(10)
        })

        val settingsBtn = ImageButton(context).apply {
            setImageResource(R.drawable.ic_settings)
            setBackgroundResource(R.drawable.bg_button_secondary)
            contentDescription = "Settings"
            setPadding(d(11), d(11), d(11), d(11))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener { onSettingsClick() }
        }
        topActions.addView(settingsBtn, LinearLayout.LayoutParams(d(46), d(46)))

        addView(
            topActions,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = d(18)
                marginEnd = d(18)
            }
        )

        val centerCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(28), d(24), d(28), d(24))
        }

        val emblem = ImageView(context).apply {
            setImageResource(R.drawable.ic_bloombound_emblem)
        }
        centerCol.addView(emblem, LinearLayout.LayoutParams(d(86), d(62)).apply {
            bottomMargin = d(12)
        })

        val title = TextView(context).apply {
            text = "BLOOMBOUND"
            textSize = 36f
            typeface = Style.display(context)
            setTextColor(Color.parseColor("#1B3724"))
            gravity = Gravity.CENTER
            letterSpacing = 0.04f
        }
        centerCol.addView(title)

        val subtitle = TextView(context).apply {
            text = context.getString(R.string.tagline)
            textSize = 15f
            typeface = Style.body(context)
            setTextColor(Color.parseColor("#35523D"))
            gravity = Gravity.CENTER
        }
        centerCol.addView(subtitle, LinearLayout.LayoutParams(d(280), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = d(10)
            bottomMargin = d(30)
        })

        playButton = Button(context).apply {
            text = "Play"
            textSize = 17f
            isAllCaps = false
            typeface = Style.strong(context)
            setTextColor(Color.parseColor("#FAF6EE"))
            setBackgroundResource(R.drawable.bg_button_primary)
            elevation = d(6).toFloat()
            setOnClickListener { onPlayClick() }
        }
        centerCol.addView(playButton, LinearLayout.LayoutParams(d(248), d(56)).apply {
            bottomMargin = d(12)
        })

        val levelsBtn = Button(context).apply {
            text = "Select Level"
            textSize = 15f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#213E2A"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener { onLevelSelectClick() }
        }
        centerCol.addView(levelsBtn, LinearLayout.LayoutParams(d(248), d(50)))

        addView(
            centerCol,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            }
        )

        val footerHint = TextView(context).apply {
            text = "Drag along grid corners to close loops around buds"
            textSize = 12f
            setTextColor(Color.parseColor("#4D6654"))
            gravity = Gravity.CENTER
        }
        addView(
            footerHint,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = d(22)
            }
        )
    }

    fun updateHighestUnlocked(levelId: Int) {
        playButton.text = "Play · Level $levelId"
    }
}
