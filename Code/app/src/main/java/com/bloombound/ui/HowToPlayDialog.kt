package com.bloombound.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.bloombound.R

object HowToPlayDialog {

    fun show(context: Context): Dialog {
        val dp = context.resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val dialog = Dialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_panel_cream)
            setPadding(d(22), d(22), d(22), d(20))
        }

        root.addView(TextView(context).apply {
            text = "Field Guide"
            textSize = 23f
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(Color.parseColor("#1B3724"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, d(14))
        })

        fun addRule(badgeText: String, badgeBg: String, badgeStroke: String, badgeFg: String, title: String, body: String) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, d(6), 0, d(8))
            }

            val badge = TextView(context).apply {
                text = badgeText
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(badgeFg))
                background = GradientDrawable().apply {
                    cornerRadius = d(10).toFloat()
                    setColor(Color.parseColor(badgeBg))
                    setStroke(d(1), Color.parseColor(badgeStroke))
                }
            }
            row.addView(badge, LinearLayout.LayoutParams(d(38), d(38)).apply {
                marginEnd = d(12)
            })

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }
            textCol.addView(TextView(context).apply {
                text = title
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#1B3724"))
            })
            textCol.addView(TextView(context).apply {
                text = body
                textSize = 12.5f
                setTextColor(Color.parseColor("#546B5A"))
            })
            row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(row)
        }

        addRule(
            "□", "#EAF3E5", "#C3D8BA", "#2D7542",
            "Close Vine Loops",
            "Drag along grid edges and return to your starting peg to bloom every bud inside."
        )
        addRule(
            "2", "#FAF4E4", "#DDD0B6", "#1E3F28",
            "Harmony Buds",
            "Numbered buds require that exact total count of flowers inside their loop."
        )
        addRule(
            "+4", "#EAF6FB", "#BBDCE8", "#185E7A",
            "Morning Dewdrops",
            "Enclose a dewdrop inside a valid loop to add bonus vine to your budget."
        )
        addRule(
            "●", "#EFECE3", "#D4CCB9", "#6E6C64",
            "Garden Boulders",
            "Boulders cannot be enclosed inside any loop—route vines cleanly around them."
        )

        val okBtn = Button(context).apply {
            text = "Got It"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_button_primary)
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(okBtn, LinearLayout.LayoutParams(d(280), d(48)).apply {
            topMargin = d(14)
        })

        dialog.setContentView(root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        return dialog
    }
}
