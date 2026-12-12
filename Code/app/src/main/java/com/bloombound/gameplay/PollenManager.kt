package com.bloombound.gameplay

/**
 * The pollen meter. Blooming flowers, big combos and special flowers fill it;
 * every time it fills, the player earns one garden charge to spend on a booster.
 */
object PollenManager {

    const val METER_FULL = 100

    data class State(val pollen: Int, val charges: Int) {
        val fraction: Float get() = pollen / METER_FULL.toFloat()
    }

    fun add(current: State, gained: Int): State {
        val total = current.pollen + gained.coerceAtLeast(0)
        return State(
            pollen = total % METER_FULL,
            charges = current.charges + total / METER_FULL
        )
    }
}
