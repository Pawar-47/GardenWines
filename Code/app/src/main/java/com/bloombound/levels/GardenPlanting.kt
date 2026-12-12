package com.bloombound.levels

import com.bloombound.board.CellCoord
import com.bloombound.entities.Decoration
import com.bloombound.entities.DecorationKind

/**
 * Fills every cell of a level that holds no puzzle entity with layered garden
 * scenery, so a board is densely planted from the moment it opens.
 *
 * The planting is deterministic: the same level always produces the same garden,
 * which keeps the board stable across restarts, undos and process death.
 */
object GardenPlanting {

    private val accentPool = intArrayOf(
        0xFFFF5C93.toInt(), // rose pink
        0xFFFFC62E.toInt(), // buttercup yellow
        0xFF9A6FE0.toInt(), // lavender violet
        0xFF5AA8F0.toInt(), // cornflower blue
        0xFFFF6B4A.toInt(), // coral
        0xFF7BE0B0.toInt(), // mint
        0xFFFF8FC2.toInt(), // blush
        0xFFF2B62A.toInt(), // marigold gold
        0xFFC86BE0.toInt()  // orchid
    )

    /** The kinds that read as "plant" rather than "ground litter". */
    private val leafyKinds = listOf(
        DecorationKind.CLOVER,
        DecorationKind.FERN,
        DecorationKind.GRASS_TUFT,
        DecorationKind.SEEDLING,
        DecorationKind.WILDFLOWER,
        DecorationKind.SHRUB,
        DecorationKind.MOSS_PATCH
    )

    private val groundKinds = listOf(
        DecorationKind.PEBBLE,
        DecorationKind.STONE_CLUSTER,
        DecorationKind.MUSHROOM,
        DecorationKind.MOSS_PATCH
    )

    fun plantFor(
        cols: Int,
        rows: Int,
        levelId: Int,
        occupied: Set<String>,
        flowerCount: Int
    ): List<Decoration> {
        if (cols <= 0 || rows <= 0) return emptyList()

        val result = ArrayList<Decoration>(cols * rows)
        // Scenery thins out as the puzzle itself gets denser.
        val leafyChance = (0.92f - flowerCount * 0.012f).coerceIn(0.45f, 0.92f)

        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val key = "$col,$row"
                if (occupied.contains(key)) continue

                var seed = (levelId * 7349L + col * 131L + row * 977L + 17L)
                fun next(): Float {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    return ((seed ushr 33).toFloat() / 2147483647f).coerceIn(0f, 1f)
                }

                val roll = next()
                val kind = when {
                    roll < leafyChance -> {
                        // Bias the leafy layer towards the edges so the centre stays readable.
                        val nearEdge = col == 0 || row == 0 || col == cols - 1 || row == rows - 1
                        val pool = if (nearEdge) leafyKinds else leafyKinds.filter {
                            it != DecorationKind.SHRUB && it != DecorationKind.FERN
                        }
                        pool[(next() * pool.size).toInt().coerceIn(0, pool.size - 1)]
                    }
                    roll < leafyChance + (1f - leafyChance) * 0.65f -> {
                        val pool = leafyKinds + groundKinds
                        pool[(next() * pool.size).toInt().coerceIn(0, pool.size - 1)]
                    }
                    else -> {
                        groundKinds[(next() * groundKinds.size).toInt().coerceIn(0, groundKinds.size - 1)]
                    }
                }

                result.add(
                    Decoration(
                        coord = CellCoord(col, row),
                        kind = kind,
                        variant = (next() * 3f).toInt().coerceIn(0, 2),
                        accentColor = accentPool[(next() * accentPool.size).toInt().coerceIn(0, accentPool.size - 1)],
                        lean = (next() - 0.5f) * 0.7f
                    )
                )
            }
        }
        return result
    }
}
