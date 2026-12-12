package com.bloombound.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.bloombound.R

object ResultDialog {

    fun showVictory(
        context: Context,
        levelNumber: Int,
        levelTitle: String,
        bloomedCount: Int,
        loopsRemaining: Int,
        vineRemaining: Int,
        stars: Int,
        hasNextLevel: Boolean,
        onNextLevel: () -> Unit,
        onReplay: () -> Unit,
        onLevelSelect: () -> Unit
    ): Dialog {
        val dp = context.resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val dialog = Dialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            setPadding(d(24), d(24), d(24), d(22))
        }

        root.addView(TextView(context).apply {
            text = "LEVEL $levelNumber · ${levelTitle.uppercase()}"
            textSize = 11f
            letterSpacing = 0.08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#4B6955"))
        })

        root.addView(TextView(context).apply {
            text = "Garden Bloomed"
            textSize = 27f
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(Color.parseColor("#1B3724"))
            setPadding(0, d(4), 0, d(12))
        })

        val starRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, d(14))
        }
        for (s in 1..3) {
            val earned = s <= stars
            starRow.addView(TextView(context).apply {
                text = if (earned) "★" else "☆"
                textSize = 34f
                setTextColor(if (earned) Color.parseColor("#EBB238") else Color.parseColor("#D5CCB7"))
                setPadding(d(6), 0, d(6), 0)
            })
        }
        root.addView(starRow)

        val statsCard = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EFE9DA"))
                setStroke((1 * dp).toInt().coerceAtLeast(1), Color.parseColor("#DDD4C0"))
                cornerRadius = 14f * dp
            }
            setPadding(d(8), d(10), d(8), d(10))
        }

        fun addStat(value: String, label: String, showDivider: Boolean) {
            val col = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            col.addView(TextView(context).apply {
                text = value
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#1B3724"))
                gravity = Gravity.CENTER
            })
            col.addView(TextView(context).apply {
                text = label
                textSize = 10f
                letterSpacing = 0.06f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#5F7866"))
                gravity = Gravity.CENTER
            })
            statsCard.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (showDivider) {
                statsCard.addView(View(context).apply {
                    setBackgroundColor(Color.parseColor("#D9CEB8"))
                }, LinearLayout.LayoutParams((1 * dp).toInt().coerceAtLeast(1), d(28)))
            }
        }

        addStat("$bloomedCount", "BLOOMED", true)
        addStat("$loopsRemaining", "LOOPS LEFT", true)
        addStat("$vineRemaining", "VINE LEFT", false)

        root.addView(statsCard, LinearLayout.LayoutParams(d(268), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = d(18)
        })

        if (hasNextLevel) {
            val nextBtn = Button(context).apply {
                text = "Next Level"
                isAllCaps = false
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.bg_button_primary)
                setOnClickListener {
                    dialog.dismiss()
                    onNextLevel()
                }
            }
            root.addView(nextBtn, LinearLayout.LayoutParams(d(268), d(48)).apply { bottomMargin = d(10) })
        }

        val replayBtn = Button(context).apply {
            text = "Replay"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#213F2B"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener {
                dialog.dismiss()
                onReplay()
            }
        }
        root.addView(replayBtn, LinearLayout.LayoutParams(d(268), d(46)).apply { bottomMargin = d(10) })

        val levelsBtn = Button(context).apply {
            text = "Level Selection"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#385341"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener {
                dialog.dismiss()
                onLevelSelect()
            }
        }
        root.addView(levelsBtn, LinearLayout.LayoutParams(d(268), d(46)))

        dialog.setContentView(root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setCancelable(false)
        dialog.show()
        return dialog
    }

    fun showFailure(
        context: Context,
        levelNumber: Int,
        bloomedCount: Int,
        requiredCount: Int,
        reasonText: String,
        onRetry: () -> Unit,
        onLevelSelect: () -> Unit
    ): Dialog {
        val dp = context.resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val dialog = Dialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            setPadding(d(24), d(24), d(24), d(22))
        }

        root.addView(TextView(context).apply {
            text = "LEVEL $levelNumber"
            textSize = 11f
            letterSpacing = 0.08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#B4473A"))
        })

        root.addView(TextView(context).apply {
            text = "Out of Vines"
            textSize = 25f
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(Color.parseColor("#1B3724"))
            setPadding(0, d(4), 0, d(8))
        })

        root.addView(TextView(context).apply {
            text = "$reasonText You bloomed $bloomedCount of $requiredCount flowers."
            textSize = 14f
            setTextColor(Color.parseColor("#4B6955"))
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.25f)
            setPadding(0, 0, 0, d(18))
        })

        val retryBtn = Button(context).apply {
            text = "Retry Level"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_button_primary)
            setOnClickListener {
                dialog.dismiss()
                onRetry()
            }
        }
        root.addView(retryBtn, LinearLayout.LayoutParams(d(268), d(48)).apply { bottomMargin = d(10) })

        val levelsBtn = Button(context).apply {
            text = "Level Selection"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#385341"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener {
                dialog.dismiss()
                onLevelSelect()
            }
        }
        root.addView(levelsBtn, LinearLayout.LayoutParams(d(268), d(46)))

        dialog.setContentView(root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.setCancelable(false)
        dialog.show()
        return dialog
    }
}
