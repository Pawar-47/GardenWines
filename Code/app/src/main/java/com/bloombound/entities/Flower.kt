package com.bloombound.entities

import android.graphics.Color
import com.bloombound.board.CellCoord

enum class FlowerVariety {
    TULIP,
    DAISY,
    ANEMONE,
    BUTTERCUP,
    LAVENDER
}

enum class FlowerState {
    BUD,
    BLOOMING,
    BLOOMED
}

data class Flower(
    val coord: CellCoord,
    val variety: FlowerVariety,
    val petalColor: Int,
    val centerColor: Int,
    val requiredGroupSize: Int? = null,
    val state: FlowerState = FlowerState.BUD,
    val bloomProgress: Float = 0f
) {
    companion object {
        private val PALETTE = listOf(
            Triple(FlowerVariety.ANEMONE, Color.parseColor("#E8738E"), Color.parseColor("#3A2838")),
            Triple(FlowerVariety.BUTTERCUP, Color.parseColor("#F2B93B"), Color.parseColor("#A86214")),
            Triple(FlowerVariety.LAVENDER, Color.parseColor("#9C7CD8"), Color.parseColor("#F6E27F")),
            Triple(FlowerVariety.TULIP, Color.parseColor("#EC6E5B"), Color.parseColor("#FBE178")),
            Triple(FlowerVariety.DAISY, Color.parseColor("#5C9BE6"), Color.parseColor("#F5C443"))
        )

        fun create(coord: CellCoord, levelId: Int, index: Int, requiredGroupSize: Int? = null): Flower {
            val style = PALETTE[(levelId * 3 + index) % PALETTE.size]
            return Flower(
                coord = coord,
                variety = style.first,
                petalColor = style.second,
                centerColor = style.third,
                requiredGroupSize = requiredGroupSize
            )
        }
    }
}
