package com.bloombound.game

import com.bloombound.levels.LevelData

object GameRules {
    const val MIN_CLOSED_LOOP_VINE = 4

    /**
     * Stars are deterministic: one for finishing the garden, one for every objective
     * met on top of that, and the level's own efficiency targets decide the rest.
     */
    fun computeStars(
        level: LevelData,
        loopsRemaining: Int,
        vineRemaining: Int,
        objectivesDone: Int
    ): Int {
        val totalObjectives = level.objectives.size
        var stars = 1
        if (totalObjectives > 0 && objectivesDone >= totalObjectives) stars++
        if (loopsRemaining >= level.threeStarMinLoopsRemaining &&
            vineRemaining >= level.threeStarMinVineRemaining
        ) {
            stars++
        }
        return stars.coerceIn(1, 3)
    }

    fun isVictory(bloomedCount: Int, requiredCount: Int): Boolean =
        bloomedCount >= requiredCount

    fun isFailure(bloomedCount: Int, requiredCount: Int, loopsRemaining: Int, vineRemaining: Int): Boolean =
        bloomedCount < requiredCount && (loopsRemaining <= 0 || vineRemaining < MIN_CLOSED_LOOP_VINE)
}
