package com.bloombound.levels

import com.bloombound.drawing.BoardValidationSnapshot
import com.bloombound.drawing.LoopValidator
import com.bloombound.entities.Dewdrop

data class LevelValidationReport(
    val levelId: Int,
    val valid: Boolean,
    val errors: List<String>
)

object LevelValidator {

    fun validateLevel(level: LevelData): LevelValidationReport {
        val errors = mutableListOf<String>()

        if (level.cols <= 0 || level.rows <= 0) {
            errors.add("Board dimensions must be positive.")
        }
        if (level.maxLoops <= 0) {
            errors.add("maxLoops must be positive.")
        }
        if (level.vineBudget < 4) {
            errors.add("vineBudget must be at least 4.")
        }
        if (level.requiredFlowerCount != level.flowers.size) {
            errors.add("requiredFlowerCount must match flowers.size.")
        }

        val flowerKeys = HashSet<String>()
        val groupSizes = HashMap<String, Int?>()
        for (f in level.flowers) {
            val c = f.coord
            if (c.col !in 0 until level.cols || c.row !in 0 until level.rows) {
                errors.add("Flower (${c.col},${c.row}) out of bounds.")
            }
            if (!flowerKeys.add(c.key())) {
                errors.add("Duplicate flower at (${c.col},${c.row}).")
            }
            groupSizes[c.key()] = f.requiredGroupSize
        }

        val obstacleKeys = HashSet<String>()
        for (o in level.obstacles) {
            if (o.col !in 0 until level.cols || o.row !in 0 until level.rows) {
                errors.add("Obstacle (${o.col},${o.row}) out of bounds.")
            }
            if (!obstacleKeys.add(o.key())) {
                errors.add("Duplicate obstacle at (${o.col},${o.row}).")
            }
            if (flowerKeys.contains(o.key())) {
                errors.add("Flower and obstacle overlap at (${o.col},${o.row}).")
            }
        }

        val dewdropsByKey = HashMap<String, Dewdrop>()
        for (d in level.dewdrops) {
            val c = d.coord
            if (c.col !in 0 until level.cols || c.row !in 0 until level.rows) {
                errors.add("Dewdrop (${c.col},${c.row}) out of bounds.")
            }
            if (flowerKeys.contains(c.key()) || obstacleKeys.contains(c.key()) || dewdropsByKey.containsKey(c.key())) {
                errors.add("Dewdrop overlaps another entity at (${c.col},${c.row}).")
            }
            dewdropsByKey[c.key()] = Dewdrop(c, d.vineBonus, collected = false)
        }

        val unbloomed = HashSet(flowerKeys)
        var remainingLoops = level.maxLoops
        var remainingVine = level.vineBudget

        for ((idx, loop) in level.expectedSolution.withIndex()) {
            val result = LoopValidator.validateClosedLoop(
                loop.points,
                BoardValidationSnapshot(
                    cols = level.cols,
                    rows = level.rows,
                    unbloomedFlowerKeys = unbloomed,
                    allFlowerGroupSizes = groupSizes,
                    dewdropsByKey = dewdropsByKey,
                    obstacleKeys = obstacleKeys,
                    remainingLoops = remainingLoops,
                    remainingVine = remainingVine
                )
            )
            if (!result.valid) {
                errors.add("Solution loop #${idx + 1} invalid: ${result.reason} (${result.message})")
                break
            }
            for (c in result.enclosedUnbloomedFlowers) {
                unbloomed.remove(c.key())
            }
            for (d in result.enclosedDewdrops) {
                dewdropsByKey[d.coord.key()] = d.copy(collected = true)
            }
            remainingLoops -= 1
            remainingVine = remainingVine - result.edgeCount + result.vineBonusGained
        }

        if (unbloomed.isNotEmpty()) {
            errors.add("Expected solution leaves ${unbloomed.size} unbloomed flowers.")
        }

        if (remainingLoops < level.threeStarMinLoopsRemaining ||
            remainingVine < level.threeStarMinVineRemaining
        ) {
            errors.add("Expected solution does not meet 3-star threshold.")
        }

        return LevelValidationReport(level.id, errors.isEmpty(), errors)
    }

    fun validateAll(levels: List<LevelData>): List<LevelValidationReport> =
        levels.map { validateLevel(it) }
}
