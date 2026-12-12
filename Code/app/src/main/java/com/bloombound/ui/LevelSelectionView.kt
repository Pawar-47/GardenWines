package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.bloombound.R
import com.bloombound.levels.LevelData
import com.bloombound.progression.ProgressManager

class LevelSelectionView(
    context: Context,
    private val levels: List<LevelData>,
    private val progressManager: ProgressManager,
    private val onSelectLevel: (Int) -> Unit,
    private val onBack: () -> Unit
) : LinearLayout(context) {

    private val listContainer: LinearLayout
    private val summaryText: TextView

    init {
        orientation = VERTICAL
        background = GardenBackdropDrawable(context, 2)

        val dp = resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FFFCF2"))
            setPadding(d(16), d(14), d(16), d(14))
        }

        val backBtn = Button(context).apply {
            text = "Menu"
            isAllCaps = false
            textSize = 14f
            typeface = Style.strong(context)
            setTextColor(Color.parseColor("#23412D"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener { onBack() }
        }
        header.addView(backBtn, LayoutParams(d(82), d(44)))

        val title = TextView(context).apply {
            text = "Garden Map"
            textSize = 22f
            typeface = Style.display(context)
            setTextColor(Color.parseColor("#1B3724"))
            gravity = Gravity.CENTER
        }
        header.addView(title, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        summaryText = TextView(context).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#3C5845"))
            typeface = Style.strong(context)
        }
        header.addView(summaryText)
        addView(header, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(context)
        listContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(d(16), d(12), d(16), d(28))
        }
        scroll.addView(listContainer)
        addView(scroll, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        refresh()
    }

    fun refresh() {
        val dp = resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        listContainer.removeAllViews()
        val highest = progressManager.highestUnlockedLevel
        var totalStars = 0
        var solved = 0
        for (lvl in levels) {
            if (progressManager.isLevelCompleted(lvl.id)) solved++
            totalStars += progressManager.getStars(lvl.id)
        }
        summaryText.text = "$solved/${levels.size} · ★$totalStars"

        val chapters = levels.groupBy { it.chapter }
        for ((chapterName, chapterLevels) in chapters) {
            val chapterSolved = chapterLevels.count { progressManager.isLevelCompleted(it.id) }

            val chRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(4), d(12), d(4), d(4))
            }
            chRow.addView(TextView(context).apply {
                text = chapterName
                textSize = 18f
                typeface = Style.display(context)
                setTextColor(Color.parseColor("#1E3B28"))
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            chRow.addView(TextView(context).apply {
                text = "$chapterSolved/${chapterLevels.size}"
                textSize = 12f
                typeface = Style.strong(context)
                setTextColor(Color.parseColor("#5A7060"))
            })
            listContainer.addView(chRow)

            val chBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = (chapterSolved * 100) / chapterLevels.size.coerceAtLeast(1)
                progressDrawable = context.getDrawable(R.drawable.bg_progress_bloom)
            }
            listContainer.addView(chBar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(6)).apply {
                bottomMargin = d(10)
            })

            val grid = GridLayout(context).apply {
                columnCount = 2
            }
            for (lvl in chapterLevels) {
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(d(5), d(5), d(5), d(5))
                }
                grid.addView(buildCard(lvl, highest, dp), lp)
            }
            listContainer.addView(grid)
        }
    }

    private fun buildCard(lvl: LevelData, highest: Int, dp: Float): LinearLayout {
        fun d(v: Int) = (v * dp).toInt()
        val unlocked = lvl.id <= highest
        val completed = progressManager.isLevelCompleted(lvl.id)
        val stars = progressManager.getStars(lvl.id)
        val isCurrentNext = unlocked && !completed

        val card = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(8), d(8), d(8), d(10))
            background = GradientDrawable().apply {
                cornerRadius = d(18).toFloat()
                setColor(if (completed) Color.parseColor("#FFFCF2") else Color.parseColor("#FBF5E6"))
                setStroke(
                    d(if (isCurrentNext) 2 else 1),
                    when {
                        !unlocked -> Color.parseColor("#D8CFBA")
                        completed -> Color.parseColor("#7FBF86")
                        isCurrentNext -> Color.parseColor("#2E7D46")
                        else -> Color.parseColor("#D6C9AE")
                    }
                )
            }
            if (unlocked) {
                elevation = d(if (isCurrentNext) 6 else 3).toFloat()
                setOnClickListener { onSelectLevel(lvl.id) }
            }
            isEnabled = unlocked
            isClickable = unlocked
        }

        card.addView(
            ImageView(context).apply {
                setImageDrawable(LevelThumbnailDrawable(lvl))
                scaleType = ImageView.ScaleType.FIT_CENTER
                alpha = if (unlocked) 1f else 0.4f
                contentDescription = lvl.title
            },
            LinearLayout.LayoutParams(d(136), d(136))
        )

        card.addView(
            TextView(context).apply {
                text = if (unlocked) lvl.title else "Locked"
                textSize = 15f
                typeface = Style.display(context)
                gravity = Gravity.CENTER
                setTextColor(if (unlocked) Color.parseColor("#1B3724") else Color.parseColor("#8B887E"))
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = d(6)
            }
        )

        card.addView(
            TextView(context).apply {
                text = if (unlocked) {
                    buildString { for (s in 1..3) append(if (s <= stars) "★ " else "☆ ") }.trim()
                } else {
                    ""
                }
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(if (stars > 0) Color.parseColor("#E8A81E") else Color.parseColor("#B8AE96"))
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = d(2)
            }
        )

        return card
    }
}
