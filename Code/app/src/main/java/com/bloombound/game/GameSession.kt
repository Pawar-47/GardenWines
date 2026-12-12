package com.bloombound.game

import com.bloombound.board.BoardModel
import com.bloombound.drawing.VinePath
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.Obstacle
import com.bloombound.levels.LevelData

data class MoveUndoSnapshot(
    val completedLoops: List<VinePath>,
    val bloomedKeys: Set<String>,
    val collectedDewdropKeys: Set<String>,
    val remainingLoops: Int,
    val remainingVine: Int,
    val pollen: Int = 0,
    val charges: Int = 0,
    val comboBest: Int = 0,
    val objectivesDone: Set<Int> = emptySet(),
    /** Sunflowers that had one loop at this point and still need their second. */
    val partialKeys: Set<String> = emptySet()
)

data class GameSession(
    val level: LevelData,
    val board: BoardModel,
    val completedLoops: List<VinePath>,
    val remainingLoops: Int,
    val remainingVine: Int,
    val undoStack: List<MoveUndoSnapshot>,
    val status: SessionOutcome = SessionOutcome.ACTIVE,
    val starsEarned: Int = 0,
    /** Pollen collected towards the next garden charge, 0 until the meter fills. */
    val pollen: Int = 0,
    /** Garden charges the player can spend on boosters. */
    val charges: Int = 0,
    /** Largest single-loop bloom so far. */
    val comboBest: Int = 0,
    /** Indices into [LevelData.objectives] that are already satisfied. */
    val objectivesDone: Set<Int> = emptySet()
) {
    enum class SessionOutcome { ACTIVE, VICTORY, FAILURE }

    companion object {
        fun create(level: LevelData): GameSession {
            val flowers = level.flowers.mapIndexed { idx, spec ->
                Flower.create(spec.coord, level.id, idx, spec.requiredGroupSize, spec.kind)
            }
            val dewdrops = level.dewdrops.map { spec ->
                Dewdrop(coord = spec.coord, vineBonus = spec.vineBonus, collected = false)
            }
            val obstacles = level.obstacles.mapIndexed { idx, coord ->
                Obstacle(coord = coord, variant = (level.id + idx) % 3)
            }
            return GameSession(
                level = level,
                board = BoardModel(level.cols, level.rows, flowers, dewdrops, obstacles),
                completedLoops = emptyList(),
                remainingLoops = level.maxLoops,
                remainingVine = level.vineBudget,
                undoStack = emptyList()
            )
        }
    }
}
