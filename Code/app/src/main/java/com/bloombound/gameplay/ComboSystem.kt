package com.bloombound.gameplay

/**
 * Rewards blooming several flowers inside one loop. Thresholds are data, not
 * assumptions about any level: a combo of one is simply no combo.
 */
object ComboSystem {

    data class Combo(
        val count: Int,
        val label: String?,
        val pollenBonus: Int,
        val rank: Int
    )

    private const val GREAT_BLOOM = 3
    private const val WONDERFUL_BLOOM = 5
    private const val SUPER_BLOOM = 7

    fun evaluate(count: Int): Combo = when {
        count >= SUPER_BLOOM -> Combo(count, "SUPER BLOOM", 40, 4)
        count >= WONDERFUL_BLOOM -> Combo(count, "WONDERFUL BLOOM", 30, 3)
        count >= GREAT_BLOOM -> Combo(count, "GREAT BLOOM", 20, 2)
        count == 2 -> Combo(count, "BLOOM COMBO", 10, 1)
        else -> Combo(count, null, 0, 0)
    }
}
