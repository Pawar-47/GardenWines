package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.bloombound.R

/**
 * Central visual identity for Bloombound: bundled typefaces and the blossom palette.
 * Keeping the tokens in one place lets every screen share a single, coherent look.
 */
object Style {

    // ---- Typefaces (bundled, OFL licensed) --------------------------------
    private var displayFace: Typeface? = null
    private var bodyFace: Typeface? = null
    private var boldFace: Typeface? = null

    /** Elegant high-contrast serif, used for titles and headings. */
    fun display(context: Context): Typeface =
        displayFace ?: (ResourcesCompat.getFont(context, R.font.dm_serif_display) ?: Typeface.SERIF)
            .also { displayFace = it }

    /** Humanist sans, used for body copy. */
    fun body(context: Context): Typeface =
        bodyFace ?: (ResourcesCompat.getFont(context, R.font.lato_regular) ?: Typeface.SANS_SERIF)
            .also { bodyFace = it }

    fun strong(context: Context): Typeface =
        boldFace ?: (ResourcesCompat.getFont(context, R.font.lato_bold) ?: Typeface.DEFAULT_BOLD)
            .also { boldFace = it }

    // ---- Palette ----------------------------------------------------------
    val ink = Color.parseColor("#12291B")
    val inkSoft = Color.parseColor("#31513C")
    val mossText = Color.parseColor("#5B7765")

    val leaf = Color.parseColor("#2E7D46")
    val leafBright = Color.parseColor("#4FAE63")
    val leafLight = Color.parseColor("#8AD186")

    val rose = Color.parseColor("#EE5C8C")
    val blush = Color.parseColor("#F7AEC6")
    val gold = Color.parseColor("#F2B62A")
    val amber = Color.parseColor("#E08B2A")
    val coral = Color.parseColor("#F2684A")
    val violet = Color.parseColor("#8E6BD8")
    val sky = Color.parseColor("#4FA3E6")
    val teal = Color.parseColor("#2FB49A")

    val cream = Color.parseColor("#FFFCF2")
    val parchment = Color.parseColor("#F6ECD6")
    val border = Color.parseColor("#E2D3B4")

    /** A rotating accent set used for chips, badges and decorative confetti. */
    val accents = intArrayOf(rose, gold, coral, violet, sky, teal, blush, amber)

    fun accentFor(seed: Int): Int = accents[((seed % accents.size) + accents.size) % accents.size]
}
