package com.bloombound.gameplay

import com.bloombound.levels.LevelData
import com.bloombound.levels.LevelObjective
import com.bloombound.levels.ObjectiveKind

/**
 * Objectives are plain data checked against the live counters, so a level can add
 * a new goal without any new code in the game loop.
 */
object ObjectiveManager {

    data class Counters(
        val bloomed: Int,
        val required: Int,
        val rainbow: Int = 0,
        val golden: Int = 0,
        val sunflowers: Int = 0,
        val sunflowersBloomed: Int = 0,
        val comboBest: Int = 0,
        val loopsUsed: Int = 0,
        val vineSpent: Int = 0,
        val vineBudget: Int = 0
    )

    data class Progress(
        val objective: LevelObjective,
        val done: Boolean,
        val status: String
    )

    private fun isDone(objective: LevelObjective, counters: Counters): Boolean =
        when (objective.kind) {
            ObjectiveKind.BLOOM_ALL -> counters.bloomed >= counters.required
            ObjectiveKind.BLOOM_RAINBOW -> counters.rainbow >= objective.target
            ObjectiveKind.BLOOM_GOLDEN -> counters.golden >= objective.target
            ObjectiveKind.FULL_SUNFLOWER ->
                counters.sunflowers > 0 && counters.sunflowersBloomed >= objective.target
            ObjectiveKind.COMBO_AT_LEAST -> counters.comboBest >= objective.target
            ObjectiveKind.EFFICIENT_LOOPS ->
                counters.bloomed >= counters.required && counters.loopsUsed <= objective.target
            ObjectiveKind.VINE_BUDGET ->
                counters.bloomed >= counters.required && counters.vineSpent <= objective.target
        }

    private fun statusOf(objective: LevelObjective, counters: Counters): String =
        when (objective.kind) {
            ObjectiveKind.BLOOM_ALL -> "${counters.bloomed}/${counters.required} blooms"
            ObjectiveKind.BLOOM_RAINBOW -> "${counters.rainbow}/${objective.target} rainbow"
            ObjectiveKind.BLOOM_GOLDEN -> "${counters.golden}/${objective.target} golden"
            ObjectiveKind.FULL_SUNFLOWER ->
                "${counters.sunflowersBloomed}/${objective.target} sunflowers"
            ObjectiveKind.COMBO_AT_LEAST ->
                "best combo ${counters.comboBest}/${objective.target}"
            ObjectiveKind.EFFICIENT_LOOPS -> "${counters.loopsUsed}/${objective.target} loops"
            ObjectiveKind.VINE_BUDGET -> "${counters.vineSpent}/${objective.target} vine"
        }

    fun evaluate(objective: LevelObjective, counters: Counters): Progress =
        Progress(objective, isDone(objective, counters), statusOf(objective, counters))

    /** The indices of every satisfied objective, given the live counters. */
    fun completedIndices(level: LevelData, counters: Counters): Set<Int> {
        val done = HashSet<Int>()
        level.objectives.forEachIndexed { index, objective ->
            if (isDone(objective, counters)) done.add(index)
        }
        return done
    }

    fun progressList(level: LevelData, counters: Counters): List<Progress> =
        level.objectives.map { evaluate(it, counters) }
}
