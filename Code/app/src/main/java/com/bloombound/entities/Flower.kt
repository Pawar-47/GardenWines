package com.bloombound.entities

import android.graphics.Color
import com.bloombound.board.CellCoord

/**
 * What a bud does when a vine loop closes around it.
 * Every kind has one unambiguous state machine; see [GameController] for the rules.
 */
enum class FlowerKind {
    /** Blooms in a single loop. */
    REGULAR,

    /** Blooms in a single loop and releases a pollen wave. */
    RAINBOW,

    /** Needs two loops: the first opens it [FlowerState.PARTIAL], the second blooms it. */
    SUNFLOWER,

    /** Blooms in a single loop and awards a bonus star point. */
    GOLDEN,

    /** Stays closed until a neighbouring flower blooms, then a later loop collects it. */
    SLEEPING
}

/** The species of a puzzle bloom; decides the petal geometry. */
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
    /** Closed bud. */
    BUD,

    /** Half open; only a sunflower can be in this state. */
    PARTIAL,

    /** Opening right now. */
    BLOOMING,

    /** Fully bloomed. */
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
    val kind: FlowerKind = FlowerKind.REGULAR,
    val requiredGroupSize: Int? = null,
    val state: FlowerState = FlowerState.BUD,
    val bloomProgress: Float = 0f,
    val tipColor: Int = petalColor,
    /** False only while a sleeping flower waits for a neighbour to bloom. */
    val awake: Boolean = true
) {
    /** A sunflower that has had one loop but not its second. */
    fun needsMoreLoops(): Boolean = state == FlowerState.PARTIAL

    /** True while this bud still awaits at least one loop. */
    fun awaitsLoop(): Boolean = awake && (state == FlowerState.BUD || state == FlowerState.PARTIAL)

    companion object {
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
            FlowerStyle(FlowerVariety.HYACINTH, Color.parseColor("#6C7BF0"), Color.parseColor("#AEB8FF"), Color.parseColor("#FFF0A8"))
        )

        /** The multi-hued ring a rainbow flower is painted with. */
        val RAINBOW = intArrayOf(
            Color.parseColor("#FF4D6D"), Color.parseColor("#FF8A3D"), Color.parseColor("#FFC93C"),
            Color.parseColor("#5FD068"), Color.parseColor("#3FB6E8"), Color.parseColor("#7C6BF0"),
            Color.parseColor("#C86BE8")
        )

        private const val GOLDEN_PETAL = 0xFFFFC93A.toInt()
        private const val GOLDEN_TIP = 0xFFFFE9A0.toInt()
        private const val GOLDEN_CENTER = 0xFF9A6A10.toInt()

        fun create(
            coord: CellCoord,
            levelId: Int,
            index: Int,
            requiredGroupSize: Int? = null,
            kind: FlowerKind = FlowerKind.REGULAR
        ): Flower {
            val style = PALETTE[(levelId * 5 + index * 3 + 1) % PALETTE.size]
            return when (kind) {
                FlowerKind.SUNFLOWER -> Flower(
                    coord = coord,
                    variety = FlowerVariety.SUNFLOWER,
                    petalColor = Color.parseColor("#FFA81C"),
                    centerColor = Color.parseColor("#5A3410"),
                    kind = kind,
                    requiredGroupSize = requiredGroupSize,
                    tipColor = Color.parseColor("#FFE066")
                )
                FlowerKind.GOLDEN -> Flower(
                    coord = coord,
                    variety = FlowerVariety.BUTTERCUP,
                    petalColor = GOLDEN_PETAL,
                    centerColor = GOLDEN_CENTER,
                    kind = kind,
                    requiredGroupSize = requiredGroupSize,
                    tipColor = GOLDEN_TIP
                )
                FlowerKind.RAINBOW -> Flower(
                    coord = coord,
                    variety = FlowerVariety.COSMOS,
                    petalColor = RAINBOW[0],
                    centerColor = Color.parseColor("#FFF3B0"),
                    kind = kind,
                    requiredGroupSize = requiredGroupSize,
                    tipColor = RAINBOW[3]
                )
                FlowerKind.SLEEPING -> Flower(
                    coord = coord,
                    variety = FlowerVariety.POPPY,
                    petalColor = Color.parseColor("#8E9B7A"),
                    centerColor = Color.parseColor("#5D6B4E"),
                    kind = kind,
                    requiredGroupSize = requiredGroupSize,
                    tipColor = Color.parseColor("#BDC6AC"),
                    awake = false
                )
                FlowerKind.REGULAR -> Flower(
                    coord = coord,
                    variety = style.variety,
                    petalColor = style.petalColor,
                    centerColor = style.centerColor,
                    kind = kind,
                    requiredGroupSize = requiredGroupSize,
                    tipColor = style.tipColor
                )
            }
        }
    }
}
