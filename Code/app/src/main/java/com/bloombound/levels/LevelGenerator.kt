package com.bloombound.levels

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.entities.FlowerKind
import kotlin.random.Random

/**
 * Builds the garden puzzles.
 *
 * Each board is tiled into rectangles, every rectangle becomes one vine loop, so a
 * level is solvable by construction. All cells that are not rocks or dewdrops hold a
 * playable flower, and finishing means blooming every one of them.
 *
 * Mechanics arrive as the levels progress: rainbow flowers, then sunflowers (which
 * need two loops, so their boards gain one closing loop around the whole bed),
 * then golden flowers, then tighter loop allowances and objective variety.
 */
object LevelGenerator {

    private const val DEW_BONUS = 2

    private data class Plan(
        val size: Int,
        val rocks: Int,
        val maxSide: Int,
        val harmony: Boolean,
        val dew: Boolean,
        val rainbow: Boolean,
        val sunflower: Boolean,
        val golden: Boolean,
        val sleeping: Boolean,
        val loopSlack: Int,
        val vineSlackPercent: Int
    )

    private data class Rect(val x0: Int, val y0: Int, val w: Int, val h: Int) {
        val anchor: CellCoord get() = CellCoord(x0, y0)
        val cells: Int get() = w * h
    }

    fun build(id: Int, title: String, chapter: String, hint: String): LevelData {
        val plan = planFor(id)
        val size = plan.size
        val rnd = Random(id * 7919L + 17L)

        // Rocks first: no block is ever tiled over a rock, so no loop has to enclose one.
        val free = Array(size) { BooleanArray(size) { true } }
        val rocks = ArrayList<CellCoord>()
        var rockAttempts = 0
        while (rocks.size < plan.rocks && rockAttempts < 1000) {
            rockAttempts++
            val c = rnd.nextInt(size)
            val r = rnd.nextInt(size)
            if (free[r][c]) {
                free[r][c] = false
                rocks.add(CellCoord(c, r))
            }
        }

        val rects = tile(free, size, plan.maxSide, rnd)

        // A dewdrop takes one cell of a larger block; it is collected, never bloomed.
        val dewdrops = ArrayList<DewdropSpec>()
        val dewInRect = HashMap<Rect, CellCoord>()
        if (plan.dew) {
            for (rect in rects) {
                if (rect.cells >= 2 && rnd.nextFloat() < 0.35f) {
                    val options = cellsOf(rect).filter { it != rect.anchor }
                    val pick = options[rnd.nextInt(options.size)]
                    dewInRect[rect] = pick
                    dewdrops.add(DewdropSpec(pick, DEW_BONUS))
                }
            }
        }
        val dewKeys = dewdrops.map { it.coord.key() }.toHashSet()

        // Special flowers claim one block each, on the block's own anchor.
        val specialKind = HashMap<String, FlowerKind>()
        val specialRects = HashSet<Rect>()
        val shuffled = rects.shuffled(rnd)
        var cursor = 0
        fun claimNext(kind: FlowerKind) {
            while (cursor < shuffled.size) {
                val rect = shuffled[cursor++]
                if (specialRects.add(rect)) {
                    specialKind[rect.anchor.key()] = kind
                    return
                }
            }
        }
        if (plan.sunflower) claimNext(FlowerKind.SUNFLOWER)
        if (plan.rainbow) claimNext(FlowerKind.RAINBOW)
        if (plan.golden) claimNext(FlowerKind.GOLDEN)

        // A sleeping flower waits for the bloom of the neighbour above it, whose
        // block loop always comes earlier in the expected solution.
        if (plan.sleeping) {
            outer@ for (rect in rects.asReversed()) {
                val anchor = rect.anchor
                if (specialKind.containsKey(anchor.key())) continue
                if (anchor.row == 0) continue
                val above = CellCoord(anchor.col, anchor.row - 1)
                if (!free[above.row][above.col]) continue
                if (dewKeys.contains(above.key())) continue
                if (specialRects.contains(rect)) continue
                specialKind[anchor.key()] = FlowerKind.SLEEPING
                break@outer
            }
        }

        // A Harmony bud counts the flowers inside its own block.
        val requiredByKey = HashMap<String, Int>()
        if (plan.harmony) {
            for (rect in rects) {
                if (specialRects.contains(rect)) continue
                if (rect.cells >= 2 && rnd.nextFloat() < 0.30f) {
                    val dewCount = if (dewInRect.containsKey(rect)) 1 else 0
                    requiredByKey[rect.anchor.key()] = rect.cells - dewCount
                }
            }
        }

        val flowers = ArrayList<FlowerSpec>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                val coord = CellCoord(c, r)
                if (!free[r][c] || dewKeys.contains(coord.key())) continue
                flowers.add(
                    FlowerSpec(
                        coord = coord,
                        requiredGroupSize = requiredByKey[coord.key()],
                        kind = specialKind[coord.key()] ?: FlowerKind.REGULAR
                    )
                )
            }
        }

        // The expected solution covers every block, plus one closing loop for a sunflower bed.
        val solution = rects.map { rectLoop(it) }.toMutableList()
        val blockPerimeter = rects.sumOf { 2 * (it.w + it.h) }
        val optimalLoops = rects.size + if (plan.sunflower) 1 else 0
        val closingPerimeter = if (plan.sunflower) 4 * size else 0
        if (plan.sunflower) solution.add(borderLoop(size))

        val totalPerimeter = blockPerimeter + closingPerimeter
        val vineBudget = totalPerimeter + totalPerimeter * plan.vineSlackPercent / 100
        val maxLoops = optimalLoops + plan.loopSlack

        val widestBlockFlowers = rects.maxOfOrNull { rect ->
            rect.cells - (if (dewInRect.containsKey(rect)) 1 else 0)
        } ?: 0

        val primary = LevelObjective(
            kind = ObjectiveKind.BLOOM_ALL,
            target = flowers.size,
            description = "Bloom every flower in the garden"
        )
        val secondary = when {
            id in 7..10 -> LevelObjective(
                kind = ObjectiveKind.FULL_SUNFLOWER,
                target = 1,
                description = "Fully bloom the sunflower"
            )
            id in 16..20 && widestBlockFlowers >= 2 -> LevelObjective(
                kind = ObjectiveKind.COMBO_AT_LEAST,
                target = widestBlockFlowers.coerceAtMost(3),
                description = "Bloom ${widestBlockFlowers.coerceAtMost(3)} flowers in one loop"
            )
            id in 21..26 -> LevelObjective(
                kind = ObjectiveKind.BLOOM_GOLDEN,
                target = 1,
                description = "Collect the golden flower"
            )
            id >= 27 -> LevelObjective(
                kind = ObjectiveKind.EFFICIENT_LOOPS,
                target = optimalLoops,
                description = "Finish in $optimalLoops loops or fewer"
            )
            plan.rainbow -> LevelObjective(
                kind = ObjectiveKind.BLOOM_RAINBOW,
                target = 1,
                description = "Bloom the rainbow flower"
            )
            else -> null
        }

        return LevelData(
            id = id,
            title = title,
            chapter = chapter,
            hint = hint,
            cols = size,
            rows = size,
            flowers = flowers,
            dewdrops = dewdrops,
            obstacles = rocks,
            requiredFlowerCount = flowers.size,
            maxLoops = maxLoops,
            vineBudget = vineBudget,
            threeStarMinLoopsRemaining = if (plan.loopSlack >= 2) 1 else 0,
            threeStarMinVineRemaining = (vineBudget - totalPerimeter) / 2,
            objective = primary,
            secondary = secondary,
            expectedSolution = solution
        )
    }

    private fun planFor(id: Int): Plan {
        val size = when {
            id <= 20 -> 5
            id <= 26 -> 6
            else -> 7
        }
        // Sunflower beds carry a closing loop, so they hold no rocks and no Harmony buds.
        val sunflower = id in 7..10 || id >= 27
        return Plan(
            size = size,
            rocks = if (sunflower) 0 else ((id - 1) / 4).coerceAtMost(size * size / 7),
            maxSide = when {
                id <= 5 -> 3
                id <= 15 -> 4
                else -> 3
            },
            harmony = id >= 8 && !sunflower,
            dew = id >= 6,
            rainbow = id >= 4,
            sunflower = sunflower,
            golden = id >= 21,
            sleeping = id in 16..20,
            loopSlack = when {
                id <= 6 -> 3
                id <= 14 -> 1
                else -> 0
            },
            vineSlackPercent = (55 - id).coerceAtLeast(12)
        )
    }

    /** Greedy row-major tiling of every free cell into blocks no wider or taller than maxSide. */
    private fun tile(free: Array<BooleanArray>, size: Int, maxSide: Int, rnd: Random): List<Rect> {
        val taken = Array(size) { BooleanArray(size) }
        val rects = ArrayList<Rect>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!free[r][c] || taken[r][c]) continue

                var maxW = 0
                while (c + maxW < size && maxW < maxSide && free[r][c + maxW] && !taken[r][c + maxW]) {
                    maxW++
                }
                val w = 1 + rnd.nextInt(maxW)

                var maxH = 1
                while (r + maxH < size && maxH < maxSide && rowClear(free, taken, r + maxH, c, w)) {
                    maxH++
                }
                val h = 1 + rnd.nextInt(maxH)

                for (y in r until r + h) {
                    for (x in c until c + w) {
                        taken[y][x] = true
                    }
                }
                rects.add(Rect(c, r, w, h))
            }
        }
        return rects
    }

    private fun rowClear(
        free: Array<BooleanArray>,
        taken: Array<BooleanArray>,
        row: Int,
        from: Int,
        width: Int
    ): Boolean {
        for (x in from until from + width) {
            if (!free[row][x] || taken[row][x]) return false
        }
        return true
    }

    private fun cellsOf(rect: Rect): List<CellCoord> {
        val cells = ArrayList<CellCoord>(rect.cells)
        for (y in rect.y0 until rect.y0 + rect.h) {
            for (x in rect.x0 until rect.x0 + rect.w) {
                cells.add(CellCoord(x, y))
            }
        }
        return cells
    }

    /** The boundary of one block, starting and ending at its top-left corner. */
    private fun rectLoop(rect: Rect): LevelSolutionLoop {
        val x0 = rect.x0
        val y0 = rect.y0
        val x1 = x0 + rect.w
        val y1 = y0 + rect.h
        val points = ArrayList<GridPoint>()
        for (x in x0..x1) points.add(GridPoint(x, y0))
        for (y in y0 + 1..y1) points.add(GridPoint(x1, y))
        for (x in x1 - 1 downTo x0) points.add(GridPoint(x, y1))
        for (y in y1 - 1 downTo y0 + 1) points.add(GridPoint(x0, y))
        points.add(points.first())
        return LevelSolutionLoop(points)
    }

    /** The outer boundary of the whole bed, used to finish a sunflower. */
    private fun borderLoop(size: Int): LevelSolutionLoop =
        rectLoop(Rect(0, 0, size, size))
}
