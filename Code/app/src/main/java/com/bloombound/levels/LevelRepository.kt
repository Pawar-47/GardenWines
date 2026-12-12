package com.bloombound.levels

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import kotlin.math.sign

object LevelRepository {

    private fun c(col: Int, row: Int) = CellCoord(col, row)
    private fun f(col: Int, row: Int, group: Int? = null) = FlowerSpec(CellCoord(col, row), group)
    private fun d(col: Int, row: Int, bonus: Int) = DewdropSpec(CellCoord(col, row), bonus)

    private fun poly(vararg corners: Pair<Int, Int>): LevelSolutionLoop {
        val result = mutableListOf<GridPoint>()
        for (i in corners.indices) {
            val (cx, cy) = corners[i]
            if (i == 0) {
                result.add(GridPoint(cx, cy))
                continue
            }
            val prev = result.last()
            val dx = (cx - prev.x).sign
            val dy = (cy - prev.y).sign
            var x = prev.x
            var y = prev.y
            while (x != cx || y != cy) {
                x += dx
                y += dy
                result.add(GridPoint(x, y))
            }
        }
        return LevelSolutionLoop(result)
    }

    val levels: List<LevelData> = listOf(
        // Chapter 1: First Sprouts (1-3)
        LevelData(
            id = 1,
            title = "First Sprout",
            chapter = "First Sprouts",
            hint = "Loop around the four edges of the bud using all 4 vine.",
            cols = 5, rows = 5,
            flowers = listOf(f(2, 2)),
            obstacles = emptyList(),
            requiredFlowerCount = 1,
            maxLoops = 1, vineBudget = 4,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(poly(2 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 2))
        ),
        LevelData(
            id = 2,
            title = "Crooked Path",
            chapter = "First Sprouts",
            hint = "Rocks block a square loop—bend your vine into an L-shape.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1), f(2, 1), f(1, 2)),
            obstacles = listOf(c(2, 2)),
            requiredFlowerCount = 3,
            maxLoops = 1, vineBudget = 8,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(poly(1 to 1, 3 to 1, 3 to 2, 2 to 2, 2 to 3, 1 to 3, 1 to 1))
        ),
        LevelData(
            id = 3,
            title = "Split Pair",
            chapter = "First Sprouts",
            hint = "Two tight vertical loops avoid the central boulder cleanly.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1), f(1, 2), f(3, 2), f(3, 3)),
            obstacles = listOf(c(2, 2)),
            requiredFlowerCount = 4,
            maxLoops = 2, vineBudget = 14,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 2,
            expectedSolution = listOf(
                poly(1 to 1, 2 to 1, 2 to 3, 1 to 3, 1 to 1),
                poly(3 to 2, 4 to 2, 4 to 4, 3 to 4, 3 to 2)
            )
        ),

        // Chapter 2: Harmony Buds (4-7)
        LevelData(
            id = 4,
            title = "Solitary & Twins",
            chapter = "Harmony Buds",
            hint = "Numbered buds require an exact flower count in their loop: 1 alone, 2 together.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1, 2), f(2, 1, 2), f(2, 2, 1)),
            obstacles = emptyList(),
            requiredFlowerCount = 3,
            maxLoops = 2, vineBudget = 12,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 2,
            expectedSolution = listOf(
                poly(1 to 1, 3 to 1, 3 to 2, 1 to 2, 1 to 1),
                poly(2 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 2)
            )
        ),
        LevelData(
            id = 5,
            title = "Carve Around",
            chapter = "Harmony Buds",
            hint = "Trace a U-shaped loop around the solitary 1-bud to group all 5 outer flowers.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 2, 5), f(1, 1), f(2, 1), f(3, 1), f(3, 2, 5), f(2, 2, 1)),
            obstacles = emptyList(),
            requiredFlowerCount = 6,
            maxLoops = 2, vineBudget = 16,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(1 to 1, 4 to 1, 4 to 3, 3 to 3, 3 to 2, 2 to 2, 2 to 3, 1 to 3, 1 to 1),
                poly(2 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 2)
            )
        ),
        LevelData(
            id = 6,
            title = "Bouquet Partition",
            chapter = "Harmony Buds",
            hint = "Separate the 1-bud from both 2-bud pairs in three clean loops.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1, 2), f(1, 2), f(2, 1, 1), f(2, 2, 2), f(3, 2)),
            obstacles = emptyList(),
            requiredFlowerCount = 5,
            maxLoops = 3, vineBudget = 16,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(1 to 1, 2 to 1, 2 to 3, 1 to 3, 1 to 1),
                poly(2 to 1, 3 to 1, 3 to 2, 2 to 2, 2 to 1),
                poly(2 to 2, 4 to 2, 4 to 3, 2 to 3, 2 to 2)
            )
        ),
        LevelData(
            id = 7,
            title = "Tucked Corner",
            chapter = "Harmony Buds",
            hint = "Bend a 3-bud L-loop between the two solitary 1-buds.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1, 3), f(2, 1), f(2, 2, 3), f(3, 1, 1), f(1, 2, 1)),
            obstacles = emptyList(),
            requiredFlowerCount = 5,
            maxLoops = 3, vineBudget = 16,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(1 to 1, 3 to 1, 3 to 3, 2 to 3, 2 to 2, 1 to 2, 1 to 1),
                poly(3 to 1, 4 to 1, 4 to 2, 3 to 2, 3 to 1),
                poly(1 to 2, 2 to 2, 2 to 3, 1 to 3, 1 to 2)
            )
        ),

        // Chapter 3: Morning Dew (8-11)
        LevelData(
            id = 8,
            title = "Morning Dew",
            chapter = "Morning Dew",
            hint = "Loop the +4 Dewdrop alongside the left bud so you have enough vine for the right bud.",
            cols = 5, rows = 5,
            flowers = listOf(f(0, 2, 1), f(4, 2, 1)),
            dewdrops = listOf(d(1, 2, 4)),
            obstacles = emptyList(),
            requiredFlowerCount = 2,
            maxLoops = 2, vineBudget = 6,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 2, 2 to 2, 2 to 3, 0 to 3, 0 to 2),
                poly(4 to 2, 5 to 2, 5 to 3, 4 to 3, 4 to 2)
            )
        ),
        LevelData(
            id = 9,
            title = "Dewdrop Detour",
            chapter = "Morning Dew",
            hint = "Detour around the boulder to scoop the +4 Dewdrop with the 2-buds.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 2, 2), f(2, 2, 2), f(4, 3, 1)),
            dewdrops = listOf(d(2, 1, 4)),
            obstacles = listOf(c(1, 1)),
            requiredFlowerCount = 3,
            maxLoops = 2, vineBudget = 8,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(2 to 1, 3 to 1, 3 to 3, 1 to 3, 1 to 2, 2 to 2, 2 to 1),
                poly(4 to 3, 5 to 3, 5 to 4, 4 to 4, 4 to 3)
            )
        ),
        LevelData(
            id = 10,
            title = "Harvest Order",
            chapter = "Morning Dew",
            hint = "Order matters: claim the +6 Dewdrop L-loop first, then the +4 Dewdrop, then the lone bud.",
            cols = 5, rows = 5,
            flowers = listOf(f(1, 1, 1), f(2, 2, 2), f(3, 2, 2), f(4, 0, 1)),
            dewdrops = listOf(d(0, 1, 4), d(3, 1, 6)),
            obstacles = listOf(c(2, 1)),
            requiredFlowerCount = 4,
            maxLoops = 3, vineBudget = 8,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(3 to 1, 4 to 1, 4 to 3, 2 to 3, 2 to 2, 3 to 2, 3 to 1),
                poly(0 to 1, 2 to 1, 2 to 2, 0 to 2, 0 to 1),
                poly(4 to 0, 5 to 0, 5 to 1, 4 to 1, 4 to 0)
            )
        ),
        LevelData(
            id = 11,
            title = "Nectar Bridge",
            chapter = "Morning Dew",
            hint = "Stretch the left pair onto the central +6 Dewdrop between the pillars.",
            cols = 5, rows = 5,
            flowers = listOf(f(0, 2, 2), f(1, 2), f(3, 2, 1), f(4, 1, 1)),
            dewdrops = listOf(d(2, 2, 6)),
            obstacles = listOf(c(2, 1), c(2, 3)),
            requiredFlowerCount = 4,
            maxLoops = 3, vineBudget = 10,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 2, 3 to 2, 3 to 3, 0 to 3, 0 to 2),
                poly(3 to 2, 4 to 2, 4 to 3, 3 to 3, 3 to 2),
                poly(4 to 1, 5 to 1, 5 to 2, 4 to 2, 4 to 1)
            )
        ),

        // Chapter 4: Tangled Hedges (12-16)
        LevelData(
            id = 12,
            title = "Split Crescent",
            chapter = "Tangled Hedges",
            hint = "Divide the crescent into a 4-flower hook above and a 3-flower bar below.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(1, 1, 4), f(2, 1), f(3, 1), f(1, 2),
                f(1, 3, 3), f(2, 3), f(3, 3)
            ),
            obstacles = listOf(c(2, 2), c(3, 2)),
            requiredFlowerCount = 7,
            maxLoops = 2, vineBudget = 20,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 2,
            expectedSolution = listOf(
                poly(1 to 1, 4 to 1, 4 to 2, 2 to 2, 2 to 3, 1 to 3, 1 to 1),
                poly(1 to 3, 4 to 3, 4 to 4, 1 to 4, 1 to 3)
            )
        ),
        LevelData(
            id = 13,
            title = "Four Islands",
            chapter = "Tangled Hedges",
            hint = "Include the +4 Dewdrop in your top-right 2-bud loop to fund all four loops.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(0, 0, 4), f(1, 0), f(0, 1), f(1, 1),
                f(3, 0, 2), f(4, 0), f(4, 1, 1), f(2, 2, 1)
            ),
            dewdrops = listOf(d(3, 1, 4)),
            obstacles = listOf(c(2, 1), c(1, 2), c(3, 2), c(2, 3)),
            requiredFlowerCount = 8,
            maxLoops = 4, vineBudget = 20,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(3 to 0, 5 to 0, 5 to 1, 4 to 1, 4 to 2, 3 to 2, 3 to 0),
                poly(0 to 0, 2 to 0, 2 to 2, 0 to 2, 0 to 0),
                poly(4 to 1, 5 to 1, 5 to 2, 4 to 2, 4 to 1),
                poly(2 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 2)
            )
        ),
        LevelData(
            id = 14,
            title = "Serpent Ribbon",
            chapter = "Tangled Hedges",
            hint = "All 7 buds must share one continuous winding loop between the rocks.",
            cols = 5, rows = 5,
            flowers = listOf(f(0, 1, 7), f(1, 1), f(2, 1), f(2, 2), f(2, 3), f(3, 3), f(4, 3, 7)),
            obstacles = listOf(c(1, 0), c(3, 1), c(1, 3), c(3, 4)),
            requiredFlowerCount = 7,
            maxLoops = 1, vineBudget = 16,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 1, 3 to 1, 3 to 3, 5 to 3, 5 to 4, 2 to 4, 2 to 2, 0 to 2, 0 to 1)
            )
        ),
        LevelData(
            id = 15,
            title = "Orchard Cross",
            chapter = "Tangled Hedges",
            hint = "Carve the 5-flower vertical spine separately from the two 2-flower wings.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(2, 0), f(2, 1), f(2, 2, 5), f(2, 3), f(2, 4),
                f(0, 2, 2), f(1, 2), f(3, 2), f(4, 2, 2)
            ),
            obstacles = listOf(c(1, 1), c(3, 1), c(1, 3), c(3, 3)),
            requiredFlowerCount = 9,
            maxLoops = 3, vineBudget = 26,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 2,
            expectedSolution = listOf(
                poly(2 to 0, 3 to 0, 3 to 5, 2 to 5, 2 to 0),
                poly(0 to 2, 2 to 2, 2 to 3, 0 to 3, 0 to 2),
                poly(3 to 2, 5 to 2, 5 to 3, 3 to 3, 3 to 2)
            )
        ),
        LevelData(
            id = 16,
            title = "Twin Staircases",
            chapter = "Tangled Hedges",
            hint = "Wrap the left staircase around the +4 Dewdrop so both staircases fit in 16 vine.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(0, 0, 4), f(0, 1), f(1, 1), f(1, 2),
                f(3, 2, 4), f(3, 3), f(4, 3), f(4, 4)
            ),
            dewdrops = listOf(d(0, 2, 4)),
            obstacles = listOf(c(1, 0), c(2, 1), c(2, 3), c(3, 4)),
            requiredFlowerCount = 8,
            maxLoops = 2, vineBudget = 16,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 3, 0 to 3, 0 to 0),
                poly(3 to 2, 4 to 2, 4 to 3, 5 to 3, 5 to 5, 4 to 5, 4 to 4, 3 to 4, 3 to 2)
            )
        ),

        // Chapter 5: Master Botanist (17-20)
        LevelData(
            id = 17,
            title = "The Spiral",
            chapter = "Master Botanist",
            hint = "Start with the top 4-bud row plus the +4 Dewdrop, then hook the remaining 5 buds.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(1, 0, 4), f(2, 0), f(3, 0), f(4, 0),
                f(4, 1, 5), f(4, 2), f(4, 3), f(3, 3), f(2, 3)
            ),
            dewdrops = listOf(d(0, 0, 4)),
            obstacles = listOf(c(3, 1), c(2, 2), c(1, 3)),
            requiredFlowerCount = 9,
            maxLoops = 2, vineBudget = 20,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 0, 5 to 0, 5 to 1, 0 to 1, 0 to 0),
                poly(4 to 1, 5 to 1, 5 to 4, 2 to 4, 2 to 3, 4 to 3, 4 to 1)
            )
        ),
        LevelData(
            id = 18,
            title = "Soil Bridge",
            chapter = "Master Botanist",
            hint = "Bridge across empty soil at the bottom-left to unite all 6 outer buds.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(0, 0, 3), f(1, 0), f(2, 0),
                f(0, 2, 6), f(0, 3), f(0, 4), f(2, 4), f(3, 4), f(4, 4, 6),
                f(2, 2, 1)
            ),
            obstacles = listOf(c(1, 1), c(3, 1), c(1, 3), c(3, 3)),
            requiredFlowerCount = 10,
            maxLoops = 3, vineBudget = 28,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 0, 3 to 0, 3 to 1, 0 to 1, 0 to 0),
                poly(2 to 2, 3 to 2, 3 to 3, 2 to 3, 2 to 2),
                poly(0 to 2, 1 to 2, 1 to 4, 5 to 4, 5 to 5, 0 to 5, 0 to 2)
            )
        ),
        LevelData(
            id = 19,
            title = "Hollow Frame",
            chapter = "Master Botanist",
            hint = "Split the 8-flower ring into two interlocking 4-bud L-shapes around the stone.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(1, 1, 4), f(2, 1), f(3, 1),
                f(1, 2), f(3, 2),
                f(1, 3, 4), f(2, 3), f(3, 3)
            ),
            obstacles = listOf(c(2, 2)),
            requiredFlowerCount = 8,
            maxLoops = 2, vineBudget = 20,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(1 to 1, 4 to 1, 4 to 2, 2 to 2, 2 to 3, 1 to 3, 1 to 1),
                poly(3 to 2, 4 to 2, 4 to 4, 1 to 4, 1 to 3, 3 to 3, 3 to 2)
            )
        ),
        LevelData(
            id = 20,
            title = "Grand Conservatory",
            chapter = "Master Botanist",
            hint = "Extend the bottom 3-bud bar left onto the +4 Dewdrop so all three loops fit in 26 vine.",
            cols = 5, rows = 5,
            flowers = listOf(
                f(0, 0, 3), f(0, 1), f(0, 2),
                f(2, 0, 5), f(3, 0), f(4, 0), f(4, 1), f(4, 2),
                f(1, 4, 3), f(2, 4), f(3, 4)
            ),
            dewdrops = listOf(d(0, 4, 4)),
            obstacles = listOf(c(1, 1), c(3, 1), c(2, 2), c(1, 3), c(3, 3)),
            requiredFlowerCount = 11,
            maxLoops = 3, vineBudget = 26,
            threeStarMinLoopsRemaining = 0, threeStarMinVineRemaining = 0,
            expectedSolution = listOf(
                poly(0 to 4, 4 to 4, 4 to 5, 0 to 5, 0 to 4),
                poly(0 to 0, 1 to 0, 1 to 3, 0 to 3, 0 to 0),
                poly(2 to 0, 5 to 0, 5 to 3, 4 to 3, 4 to 1, 2 to 1, 2 to 0)
            )
        )
    )

    fun getLevel(id: Int): LevelData = levels.firstOrNull { it.id == id } ?: levels.first()
}
