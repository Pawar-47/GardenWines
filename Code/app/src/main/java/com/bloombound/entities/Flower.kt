package com.bloombound.entities

import android.graphics.Color
import com.bloombound.board.CellCoord

/**
 * The species of a puzzle bloom. Every variety has its own petal geometry so a
 * fully planted board reads as a varied cottage garden rather than a repeating glyph.
 */
enum class FlowerVariety {
    TULIP,
    DAISY,
    ANEMONE,
    BUTTERCUP,
    LAVENDER,
    ROSE,
    SUNFLOWER,
    COSMOS,
    PEONY,
    POPPY,
    MARIGOLD,
    HYACINTH
}

enum class FlowerState {
    BUD,
    BLOOMING,
    BLOOMED
}

/** A single blossom look: species plus the three tones that paint it. */
data class FlowerStyle(
    val variety: FlowerVariety,
    val petalColor: Int,
    val tipColor: Int,
    val centerColor: Int
)

data class Flower(
    val coord: CellCoord,
    val variety: FlowerVariety,
    val petalColor: Int,
    val centerColor: Int,
    val requiredGroupSize: Int? = null,
    val state: FlowerState = FlowerState.BUD,
    val bloomProgress: Float = 0f,
    val tipColor: Int = petalColor
) {
    companion object {
        /**
         * A vibrant, deliberately wide palette: sunshine yellows, blush and magenta
         * pinks, coral, apricot, periwinkle, violet and hyacinth blue.
         */
        private val PALETTE = listOf(
            FlowerStyle(FlowerVariety.ANEMONE, Color.parseColor("#FF5C93"), Color.parseColor("#FFB0CB"), Color.parseColor("#3B2331")),
            FlowerStyle(FlowerVariety.BUTTERCUP, Color.parseColor("#FFC62E"), Color.parseColor("#FFE98A"), Color.parseColor("#B4650F")),
            FlowerStyle(FlowerVariety.LAVENDER, Color.parseColor("#9A6FE0"), Color.parseColor("#C9A7F5"), Color.parseColor("#FFE97A")),
            FlowerStyle(FlowerVariety.TULIP, Color.parseColor("#FF6B4A"), Color.parseColor("#FFAE86"), Color.parseColor("#FFDF7A")),
            FlowerStyle(FlowerVariety.DAISY, Color.parseColor("#5AA8F0"), Color.parseColor("#A8D6FF"), Color.parseColor("#FFC93C")),
            FlowerStyle(FlowerVariety.ROSE, Color.parseColor("#F0416F"), Color.parseColor("#FF9BB8"), Color.parseColor("#8C1F3D")),
            FlowerStyle(FlowerVariety.SUNFLOWER, Color.parseColor("#FFB01F"), Color.parseColor("#FFD75C"), Color.parseColor("#5A3410")),
            FlowerStyle(FlowerVariety.COSMOS, Color.parseColor("#FF8FC2"), Color.parseColor("#FFD0E4"), Color.parseColor("#F5A623")),
            FlowerStyle(FlowerVariety.PEONY, Color.parseColor("#FF7BA9"), Color.parseColor("#FFC3D8"), Color.parseColor("#B33A63")),
            FlowerStyle(FlowerVariety.POPPY, Color.parseColor("#F4402F"), Color.parseColor("#FF8E7C"), Color.parseColor("#2A1A18")),
            FlowerStyle(FlowerVariety.MARIGOLD, Color.parseColor("#FF9A16"), Color.parseColor("#FFC95C"), Color.parseColor("#8A420A")),
            FlowerStyle(FlowerVariety.HYACINTH, Color.parseColor("#6C7BF0"), Color.parseColor("#AEB8FF"), Color.parseColor("#FFF0A8")),
            FlowerStyle(FlowerVariety.PEONY, Color.parseColor("#F8F0FF"), Color.parseColor("#FFFFFF"), Color.parseColor("#F0A6C6")),
            FlowerStyle(FlowerVariety.COSMOS, Color.parseColor("#7BE0B0"), Color.parseColor("#C4F5DC"), Color.parseColor("#F2B62A")),
            FlowerStyle(FlowerVariety.BUTTERCUP, Color.parseColor("#FFE45C"), Color.parseColor("#FFF7B8"), Color.parseColor("#C98A12")),
            FlowerStyle(FlowerVariety.ANEMONE, Color.parseColor("#C86BE0"), Color.parseColor("#EBB6F5"), Color.parseColor("#3B2340"))
        )

        fun create(coord: CellCoord, levelId: Int, index: Int, requiredGroupSize: Int? = null): Flower {
            // Offset per level so neighbouring levels never share the same planting rhythm.
            val style = PALETTE[(levelId * 5 + index * 3 + 1) % PALETTE.size]
            return Flower(
                coord = coord,
                variety = style.variety,
                petalColor = style.petalColor,
                centerColor = style.centerColor,
                requiredGroupSize = requiredGroupSize,
                tipColor = style.tipColor
            )
        }
    }
}
