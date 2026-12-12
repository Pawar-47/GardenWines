package com.bloombound.entities

import com.bloombound.board.CellCoord

/**
 * Scenery that fills the empty soil so the board reads as a lush planted garden
 * from the first frame. Decor never takes part in the puzzle rules: it is drawn
 * beneath the puzzle flowers and cannot be looped.
 */
enum class DecorationKind {
    CLOVER,
    FERN,
    SHRUB,
    GRASS_TUFT,
    MUSHROOM,
    PEBBLE,
    SEEDLING,
    WILDFLOWER,
    STONE_CLUSTER,
    MOSS_PATCH
}

data class Decoration(
    val coord: CellCoord,
    val kind: DecorationKind,
    /** 0..2 rotation/flip variant so repeats never look stamped. */
    val variant: Int,
    /** Accent colour for blossoms, mushrooms and flower heads. */
    val accentColor: Int,
    /** 0..1 how far the plant leans. */
    val lean: Float
)
