package com.bloombound.gameplay

import com.bloombound.levels.LevelData
import com.bloombound.levels.LevelObjective
import com.bloombound.levels.ObjectiveKind

/**
 * Objectives are plain data checked against the live counters, so a level can add a
 * new goal without any new code in the game loop.
 */
object ObjectiveManager {

    data class Progress(
        val objective: LevelObjective,
        val done: Boolean,
        val status: String
    )

    fun evaluate(
        objective: LevelObjective,
        bloomedCount: Int,
        rainbowBloomed: Int,
        goldenBloomed: Int,
        comboBest: Int,
        loopsUsed: Int,
        requiredFlowerCount: Int
    ): Progress {
        val done = when (objective.kind) {
            ObjectiveKind.BLOOM_ALL -> bloomedCount >= requiredFlowerCount
            ObjectiveKind.BLOOM_RAINBOW -> rainbowBloomed >= objective.target
            ObjectiveKind.COMBO_AT_LEAST -> comboBest >= objective.target
            ObjectiveKind.EFFICIENT_LOOPS -> loopsUsed <= objective.target &&
                bloomedCount >= requiredFlowerCount
        }
        val status = when (objective.kind) {
            ObjectiveKind.BLOOM_ALL -> "$bloomedCount/$requiredFlowerCount blooms"
            ObjectiveKind.BLOOM_RAINBOW -> "$rainbowBloomed/${objective.target} rainbow"
            ObjectiveKind.COMBO_AT_LEAST -> "best combo $comboBest/${objective.target}"
            ObjectiveKind.EFFICIENT_LOOPS ->
                if (bloomedCount >= requiredFlowerCount) {
                    "$loopsUsed/${objective.target} loops"
                } else {
                    "within ${objective.target} loops"
                }
        }
        return Progress(objective, done, status)
    }

    /** The indices of every satisfied objective, given the live counters. */
    fun completedIndices(
        level: LevelData,
        bloomedCount: Int,
        rainbowBloomed: Int,
        goldenBloomed: Int,
        comboBest: Int,
        loopsUsed: Int
    ): Set<Int> {
        val done = HashSet<Int>()
        level.objectives.forEachIndexed { index, objective ->
            val progress = evaluate(
                objective = objective,
                bloomedCount = bloomedCount,
                rainbowBloomed = rainbowBloomed,
                goldenBloomed = goldenBloomed,
                comboBest = comboBest,
                loopsUsed = loopsUsed,
                requiredFlowerCount = level.requiredFlowerCount
            )
            if (progress.done) done.add(index)
        }
        return done
    }

    fun progressList(
        level: LevelData,
        bloomedCount: Int,
        rainbowBloomed: Int,
        goldenBloomed: Int,
        comboBest: Int,
        loopsUsed: Int
    ): List<Progress> = level.objectives.map { objective ->
        evaluate(
            objective = objective,
            bloomedCount = bloomedCount,
            rainbowBloomed = rainbowBloomed,
            goldenBloomed = goldenBloomed,
            comboBest = comboBest,
            loopsUsed = loopsUsed,
            requiredFlowerCount = level.requiredFlowerCount
        )
    }
}
