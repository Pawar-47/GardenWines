package com.bloombound.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import com.bloombound.R

/**
 * Design tokens from stitch_android_game_ui_recreation/bloombound_design_system.md:
 * carved wood, warm parchment, sunlit meadow greens, sakura blossoms and gold.
 */
object Style {

    val WOOD_DARK = Color.parseColor("#5C3317")
    val WOOD_MID = Color.parseColor("#8F4E00")
    val WOOD_LIGHT = Color.parseColor("#C97A2B")
    val PARCHMENT = Color.parseColor("#FBF0D9")
    val PARCHMENT_EDGE = Color.parseColor("#E6CFA3")
    val PARCHMENT_INK = Color.parseColor("#4A2C11")
    val GOLD_SHINE = Color.parseColor("#FFD84D")
    val GOLD_DEEP = Color.parseColor("#E59400")
    val LEAF_BRIGHT = Color.parseColor("#60C044")
    val LEAF_GLOW = Color.parseColor("#7ADD5C")
    val LEAF_DEEP = Color.parseColor("#186E00")
    val SOIL_LIGHT = Color.parseColor("#8B5A2B")
    val SOIL_MID = Color.parseColor("#754920")
    val SOIL_DARK = Color.parseColor("#5C3818")
    val BLOSSOM_PINK = Color.parseColor("#F55690")
    val BLOSSOM_LIGHT = Color.parseColor("#FF84AA")
    val BLOSSOM_DARK = Color.parseColor("#AF1C5B")
    val SKY_BLUE = Color.parseColor("#7CC6FE")
    val SURFACE = Color.parseColor("#FFF8F5")
    val SURFACE_DIM = Color.parseColor("#ECD6C4")
    val ON_SURFACE = Color.parseColor("#25190F")
    val ON_SURFACE_VARIANT = Color.parseColor("#3F4A3A")
    val OUTLINE = Color.parseColor("#6F7A68")
    val OUTLINE_VARIANT = Color.parseColor("#BFCAB5")
    val LOCKED = Color.parseColor("#899481")

    /** A rotating botanical accent used by the painted garden backdrop. */
    fun accentFor(index: Int): Int = ACCENTS[Math.floorMod(index, ACCENTS.size)]

    private val ACCENTS = intArrayOf(
        BLOSSOM_PINK, GOLD_SHINE, SKY_BLUE, LEAF_BRIGHT, BLOSSOM_LIGHT, GOLD_DEEP
    )

    private var displayFace: Typeface? = null
    private var bodyFace: Typeface? = null
    private var strongFace: Typeface? = null
    private var monoFace: Typeface? = null

    /** Boogaloo: display and headline type. */
    fun display(context: Context): Typeface =
        displayFace ?: (ResourcesCompat.getFont(context, R.font.boogaloo) ?: Typeface.DEFAULT_BOLD)
            .also { displayFace = it }

    /** Capriola is replaced by the bundled rounded body face. */
    fun body(context: Context): Typeface =
        bodyFace ?: (ResourcesCompat.getFont(context, R.font.lato_regular) ?: Typeface.DEFAULT)
            .also { bodyFace = it }

    fun strong(context: Context): Typeface =
        strongFace ?: (ResourcesCompat.getFont(context, R.font.lato_bold) ?: Typeface.DEFAULT_BOLD)
            .also { strongFace = it }

    /** Tabular counters: `0 / 25`, `3`, `40`. */
    fun mono(context: Context): Typeface =
        monoFace ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD).also { monoFace = it }

    fun dp(context: Context, value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        context.resources.displayMetrics
    ).toInt()

    fun textSize(context: Context, sp: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        sp,
        context.resources.displayMetrics
    )
}
