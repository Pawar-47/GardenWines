package com.bloombound.board

import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerKind
import com.bloombound.entities.FlowerState
import com.bloombound.entities.Obstacle

data class BoardModel(
    val cols: Int,
    val rows: Int,
    val flowers: List<Flower>,
    val dewdrops: List<Dewdrop> = emptyList(),
    val obstacles: List<Obstacle>
) {
    /** Buds and sunflowers that still need loops, asleep ones included so a loop cannot collect them. */
    fun unbloomedFlowerKeys(): Set<String> =
        flowers
            .filter { it.state == FlowerState.BUD || it.state == FlowerState.PARTIAL }
            .map { it.coord.key() }
            .toSet()

    fun allFlowerGroupSizes(): Map<String, Int?> =
        flowers.associate { it.coord.key() to it.requiredGroupSize }

    fun dewdropsByKey(): Map<String, Dewdrop> =
        dewdrops.associateBy { it.coord.key() }

    fun obstacleKeys(): Set<String> =
        obstacles.map { it.coord.key() }.toSet()

    /** Sleeping flowers still waiting for a neighbouring bloom. */
    fun asleepFlowerKeys(): Set<String> =
        flowers.filter { !it.awake }.map { it.coord.key() }.toSet()

    fun sunflowerCount(): Int =
        flowers.count { it.kind == FlowerKind.SUNFLOWER }

    fun bloomedSunflowerCount(): Int =
        flowers.count { it.kind == FlowerKind.SUNFLOWER && it.state == FlowerState.BLOOMED }

    /** Flowers that have fully opened; sunflowers need both loops to count. */
    fun bloomedCount(): Int =
        flowers.count { it.state == FlowerState.BLOOMED }

    fun bloomedRainbowCount(): Int =
        flowers.count { it.kind == FlowerKind.RAINBOW && it.state == FlowerState.BLOOMED }

    fun bloomedGoldenCount(): Int =
        flowers.count { it.kind == FlowerKind.GOLDEN && it.state == FlowerState.BLOOMED }
}
