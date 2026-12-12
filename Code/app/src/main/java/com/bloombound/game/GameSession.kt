package com.bloombound.game

import com.bloombound.board.BoardModel
import com.bloombound.drawing.VinePath
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.Obstacle
import com.bloombound.levels.GardenPlanting
import com.bloombound.levels.LevelData

data class MoveUndoSnapshot(
    val completedLoops: List<VinePath>,
    val bloomedKeys: Set<String>,
    val collectedDewdropKeys: Set<String>,
    val remainingLoops: Int,
    val remainingVine: Int
)

data class GameSession(
    val level: LevelData,
    val board: BoardModel,
    val completedLoops: List<VinePath>,
    val remainingLoops: Int,
    val remainingVine: Int,
    val undoStack: List<MoveUndoSnapshot>,
    val status: SessionOutcome = SessionOutcome.ACTIVE,
    val starsEarned: Int = 0
) {
    enum class SessionOutcome { ACTIVE, VICTORY, FAILURE }

    companion object {
        fun create(level: LevelData): GameSession {
            val flowers = level.flowers.mapIndexed { idx, spec ->
                Flower.create(spec.coord, level.id, idx, spec.requiredGroupSize)
            }
            val dewdrops = level.dewdrops.map { spec ->
                Dewdrop(coord = spec.coord, vineBonus = spec.vineBonus, collected = false)
            }
            val obstacles = level.obstacles.mapIndexed { idx, coord ->
                Obstacle(coord = coord, variant = (level.id + idx) % 3)
            }

            // Plant every remaining patch of soil so the board opens as a full garden.
            val occupied = HashSet<String>()
            flowers.forEach { occupied.add(it.coord.key()) }
            dewdrops.forEach { occupied.add(it.coord.key()) }
            obstacles.forEach { occupied.add(it.coord.key()) }
            val decorations = GardenPlanting.plantFor(
                cols = level.cols,
                rows = level.rows,
                levelId = level.id,
                occupied = occupied,
                flowerCount = flowers.size
            )

            return GameSession(
                level = level,
                board = BoardModel(level.cols, level.rows, flowers, dewdrops, obstacles, decorations),
                completedLoops = emptyList(),
                remainingLoops = level.maxLoops,
                remainingVine = level.vineBudget,
                undoStack = emptyList()
            )
        }
    }
}
