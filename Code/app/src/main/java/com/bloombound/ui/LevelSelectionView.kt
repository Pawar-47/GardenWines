package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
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
        setBackgroundResource(R.drawable.bg_conservatory)

        val dp = resources.displayMetrics.density
        fun d(v: Int) = (v * dp).toInt()

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FAF6EE"))
            setPadding(d(16), d(14), d(16), d(14))
        }

        val backBtn = Button(context).apply {
            text = "Menu"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#23412D"))
            setBackgroundResource(R.drawable.bg_button_secondary)
            setOnClickListener { onBack() }
        }
        header.addView(backBtn, LayoutParams(d(82), d(44)))

        val title = TextView(context).apply {
            text = "Garden Map"
            textSize = 20f
            typeface = Typeface.create("serif", Typeface.BOLD)
            setTextColor(Color.parseColor("#1B3724"))
            gravity = Gravity.CENTER
        }
        header.addView(title, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        summaryText = TextView(context).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#3C5845"))
            typeface = Typeface.DEFAULT_BOLD
        }
        header.addView(summaryText)
        addView(header, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        addView(View(context).apply {
            setBackgroundColor(Color.parseColor("#DED4BF"))
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(1)))

        val scroll = ScrollView(context)
        listContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(d(16), d(16), d(16), d(28))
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
        var chIdx = 1
        for ((chapterName, chapterLevels) in chapters) {
            val chapterSolved = chapterLevels.count { progressManager.isLevelCompleted(it.id) }

            val chRow = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(4), d(12), d(4), d(4))
            }
            chRow.addView(TextView(context).apply {
                text = "0$chIdx. $chapterName"
                textSize = 17f
                typeface = Typeface.create("serif", Typeface.BOLD)
                setTextColor(Color.parseColor("#1E3B28"))
            }, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            chRow.addView(TextView(context).apply {
                text = "$chapterSolved/${chapterLevels.size}"
                textSize = 12f
                setTextColor(Color.parseColor("#5A7060"))
                typeface = Typeface.DEFAULT_BOLD
            })
            listContainer.addView(chRow)

            val chBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = (chapterSolved * 100) / chapterLevels.size.coerceAtLeast(1)
                progressDrawable = context.getDrawable(R.drawable.bg_progress_bloom)
            }
            listContainer.addView(chBar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, d(4)).apply {
                marginStart = d(4)
                marginEnd = d(4)
                bottomMargin = d(8)
            })
            chIdx++

            val grid = GridLayout(context).apply {
                columnCount = 2
            }

            for (lvl in chapterLevels) {
                val unlocked = lvl.id <= highest
                val completed = progressManager.isLevelCompleted(lvl.id)
                val stars = progressManager.getStars(lvl.id)
                val isCurrentNext = unlocked && !completed

                val card = LinearLayout(context).apply {
                    orientation = VERTICAL
                    setPadding(d(14), d(12), d(14), d(12))
                    background = GradientDrawable().apply {
                        cornerRadius = d(16).toFloat()
                        setColor(
                            when {
                                !unlocked -> Color.parseColor("#ECE7DA")
                                completed -> Color.parseColor("#F4F8F0")
                                else -> Color.parseColor("#FDFBF5")
                            }
                        )
                        setStroke(
                            d(if (isCurrentNext) 2 else 1),
                            when {
                                !unlocked -> Color.parseColor("#DBD4C2")
                                completed -> Color.parseColor("#96B898")
                                isCurrentNext -> Color.parseColor("#2E6B40")
                                else -> Color.parseColor("#C8BFAA")
                            }
                        )
                    }
                    if (unlocked) {
                        elevation = d(if (isCurrentNext) 4 else 2).toFloat()
                    }
                    isEnabled = unlocked
                    isClickable = unlocked
                    if (unlocked) {
                        setOnClickListener { onSelectLevel(lvl.id) }
                    }
                }

                val topRow = LinearLayout(context).apply {
                    orientation = HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val numView = TextView(context).apply {
                    text = lvl.id.toString()
                    textSize = 18f
                    typeface = Typeface.create("serif", Typeface.BOLD)
                    setTextColor(
                        if (unlocked) Color.parseColor("#1B3724") else Color.parseColor("#8B887E")
                    )
                }
                topRow.addView(numView, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                val badge = TextView(context).apply {
                    text = when {
                        !unlocked -> "Locked"
                        completed -> "✓"
                        else -> ""
                    }
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        if (completed) Color.parseColor("#2E6B40") else Color.parseColor("#8B887E")
                    )
                }
                topRow.addView(badge)
                card.addView(topRow)

                val nameView = TextView(context).apply {
                    text = lvl.title
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        if (unlocked) Color.parseColor("#2D4A36") else Color.parseColor("#8C897E")
                    )
                }
                card.addView(nameView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = d(4)
                })

                val starView = TextView(context).apply {
                    text = buildString {
                        for (s in 1..3) append(if (s <= stars) "★ " else "☆ ")
                    }.trim()
                    textSize = 13f
                    setTextColor(
                        if (stars > 0) Color.parseColor("#EBB238") else Color.parseColor("#C8C1AE")
                    )
                }
                card.addView(starView, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = d(4)
                })

                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(d(5), d(5), d(5), d(5))
                }
                grid.addView(card, lp)
            }

            listContainer.addView(grid)
        }
    }
}
