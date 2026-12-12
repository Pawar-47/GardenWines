package com.bloombound.board

import com.bloombound.entities.Decoration
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerState
import com.bloombound.entities.Obstacle

data class BoardModel(
    val cols: Int,
    val rows: Int,
    val flowers: List<Flower>,
    val dewdrops: List<Dewdrop> = emptyList(),
    val obstacles: List<Obstacle>,
    val decorations: List<Decoration> = emptyList()
) {
    fun unbloomedFlowerKeys(): Set<String> =
        flowers.filter { it.state == FlowerState.BUD }.map { it.coord.key() }.toSet()

    fun allFlowerGroupSizes(): Map<String, Int?> =
        flowers.associate { it.coord.key() to it.requiredGroupSize }

    fun dewdropsByKey(): Map<String, Dewdrop> =
        dewdrops.associateBy { it.coord.key() }

    fun obstacleKeys(): Set<String> =
        obstacles.map { it.coord.key() }.toSet()

    fun bloomedCount(): Int =
        flowers.count { it.state != FlowerState.BUD }
}
