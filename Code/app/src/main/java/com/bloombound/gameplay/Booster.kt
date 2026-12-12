package com.bloombound.gameplay

/**
 * The three garden abilities. Each costs one earned charge, never money, and the
 * player can finish every level without ever using one.
 */
enum class Booster(val title: String, val blurb: String) {
    /** Rings the most promising group of buds the player should close around next. */
    BUTTERFLY_ASSIST(
        "Butterfly Assist",
        "A butterfly circles the best group of buds to close around next."
    ),

    /** Adds vine length for the next loop. */
    VINE_EXTENSION(
        "Vine Extension",
        "The vine grows three extra segments."
    ),

    /** Opens the most promising bud immediately. */
    FLOWER_BOOST(
        "Flower Boost",
        "The best placed bud opens without a loop."
    );

    companion object {
        const val VINE_EXTENSION_AMOUNT = 3
    }
}
