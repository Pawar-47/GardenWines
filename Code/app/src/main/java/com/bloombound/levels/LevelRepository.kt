package com.bloombound.levels

/**
 * The thirty garden puzzles. Each is generated from its number, so a level is always
 * the same garden; see [LevelGenerator] for how the beds are built and solved.
 */
object LevelRepository {

    private val titles = listOf(
        "First Sprout", "Quiet Corner", "Tulip Border",
        "Dewy Meadow", "Daisy Path", "Buttercup Hedge",
        "Lavender Row", "Rainbow Beds", "Sunflower Court",
        "Poppy Field", "Rose Arbour", "Sunflower Hall",
        "Peony Walk", "Mossy Wall", "Stone Garden",
        "Cosmos Terrace", "Hyacinth Steps", "Trellis Maze",
        "Ivy Gate", "Orchid House", "Golden Beds",
        "Amber Walk", "Gilded Courtyard", "Marigold Bank",
        "Lattice Garden", "Winter Glasshouse", "Grand Conservatory",
        "Sunflower Gala", "Golden Hour", "Midnight Garden"
    )

    val levels: List<LevelData> = (1..titles.size).map { id ->
        val chapter = chapterFor(id)
        LevelGenerator.build(id, titles[id - 1], chapter, hintFor(chapter))
    }

    fun getLevel(id: Int): LevelData = levels.firstOrNull { it.id == id } ?: levels.first()

    private fun chapterFor(id: Int): String = when {
        id <= 5 -> "First Sprouts"
        id <= 10 -> "Harmony Buds"
        id <= 15 -> "Stony Ground"
        id <= 20 -> "Tangled Trellis"
        id <= 25 -> "Golden Hour"
        else -> "Grand Conservatory"
    }

    private fun hintFor(chapter: String): String = when (chapter) {
        "First Sprouts" -> "Drag along the trellis edges and return to your start to close a loop around buds."
        "Harmony Buds" -> "A numbered bud needs exactly that many flowers inside its loop."
        "Stony Ground" -> "A loop may never enclose a boulder. Route your vine around it."
        "Tangled Trellis" -> "Loops are scarce. Plan every block before you draw."
        "Golden Hour" -> "Golden flowers pay extra stars. Finish inside the loop limit for a third star."
        else -> "Bloom every flower in the garden with the fewest loops you can."
    }
}
