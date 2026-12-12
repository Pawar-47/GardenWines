package com.bloombound.gameplay

import com.bloombound.board.CellCoord
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerKind
import kotlin.math.abs

/**
 * Bloom chain reactions, kept deliberately small and predictable: a bloom can wake
 * the sleeping flowers beside it, and special flowers announce their pollen wave.
 * The event list is capped so no reaction can loop back into itself.
 */
object ChainReactionManager {

    const val MAX_EVENTS = 8

    data class Reaction(
        val wokenCoords: List<CellCoord>,
        val events: List<String>
    )

    fun react(newlyBloomed: List<Flower>, allFlowers: List<Flower>): Reaction {
        val woken = ArrayList<CellCoord>()
        val events = ArrayList<String>()
        val asleep = allFlowers.filter { it.kind == FlowerKind.SLEEPING && !it.awake }

        for (bloomed in newlyBloomed) {
            if (events.size >= MAX_EVENTS) break

            when (bloomed.kind) {
                FlowerKind.RAINBOW -> events.add("A rainbow pollen wave drifts over the beds")
                FlowerKind.GOLDEN -> events.add("Golden pollen scatters along the border")
                else -> Unit
            }

            for (sleeper in asleep) {
                if (events.size >= MAX_EVENTS) break
                if (woken.contains(sleeper.coord)) continue
                if (!isNeighbour(bloomed.coord, sleeper.coord)) continue
                woken.add(sleeper.coord)
                events.add("A neighbouring bloom wakes a sleeping flower")
            }
        }

        return Reaction(woken, events)
    }

    private fun isNeighbour(a: CellCoord, b: CellCoord): Boolean =
        abs(a.col - b.col) + abs(a.row - b.row) == 1
}
