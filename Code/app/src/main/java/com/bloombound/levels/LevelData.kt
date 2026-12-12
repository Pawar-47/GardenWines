package com.bloombound.levels

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.entities.FlowerKind

data class FlowerSpec(
    val coord: CellCoord,
    val requiredGroupSize: Int? = null,
    val kind: FlowerKind = FlowerKind.REGULAR
)

data class DewdropSpec(
    val coord: CellCoord,
    val vineBonus: Int
)

/** What the garden asks of the player beyond simply finishing the board. */
enum class ObjectiveKind {
    /** Bloom every flower on the board; this is the default win condition. */
    BLOOM_ALL,

    /** Bloom at least [LevelObjective.target] rainbow flowers. */
    BLOOM_RAINBOW,

    /** Bloom [LevelObjective.target] flowers or more in one single loop. */
    COMBO_AT_LEAST,

    /** Finish the board using no more than [LevelObjective.target] loops. */
    EFFICIENT_LOOPS,

    /** Fully bloom [LevelObjective.target] sunflowers, each with two loops. */
    FULL_SUNFLOWER,

    /** Collect [LevelObjective.target] golden flowers. */
    BLOOM_GOLDEN,

    /** Bloom everything without spending more than [LevelObjective.target] vine. */
    VINE_BUDGET
}

data class LevelObjective(
    val kind: ObjectiveKind,
    val target: Int,
    val description: String
)

data class LevelSolutionLoop(val points: List<GridPoint>)

data class LevelData(
    val id: Int,
    val title: String,
    val chapter: String,
    val hint: String,
    val cols: Int,
    val rows: Int,
    val flowers: List<FlowerSpec>,
    val dewdrops: List<DewdropSpec> = emptyList(),
    val obstacles: List<CellCoord>,
    val requiredFlowerCount: Int,
    val maxLoops: Int,
    val vineBudget: Int,
    val threeStarMinLoopsRemaining: Int,
    val threeStarMinVineRemaining: Int,
    val objective: LevelObjective,
    val secondary: LevelObjective? = null,
    val expectedSolution: List<LevelSolutionLoop>
) {
    val objectives: List<LevelObjective>
        get() = if (secondary == null) listOf(objective) else listOf(objective, secondary)

    fun rainbowFlowerCount(): Int = flowers.count { it.kind == FlowerKind.RAINBOW }
}
