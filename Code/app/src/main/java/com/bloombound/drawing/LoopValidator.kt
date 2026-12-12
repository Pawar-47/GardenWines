package com.bloombound.drawing

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.entities.Dewdrop

enum class LoopRejectionReason {
    TOO_SHORT,
    NOT_CLOSED,
    NON_ADJACENT_STEP,
    SELF_INTERSECTING,
    REPEATED_EDGE,
    EXCEEDS_VINE_BUDGET,
    NO_LOOPS_REMAINING,
    ENCLOSES_OBSTACLE,
    ASLEEP_FLOWER,
    NO_NEW_FLOWERS,
    HARMONY_MISMATCH
}

enum class AppendStepResult {
    ADDED,
    CLOSED_LOOP,
    OUT_OF_BOUNDS,
    SAME_POINT,
    NON_ADJACENT,
    REPEATED_EDGE,
    SELF_INTERSECTING,
    TOO_SHORT_TO_CLOSE
}

data class LoopValidationResult(
    val valid: Boolean,
    val reason: LoopRejectionReason? = null,
    val message: String? = null,
    val edgeCount: Int = 0,
    val enclosedCells: List<CellCoord> = emptyList(),
    val enclosedUnbloomedFlowers: List<CellCoord> = emptyList(),
    val enclosedAllFlowersCount: Int = 0,
    val enclosedObstacles: List<CellCoord> = emptyList(),
    val enclosedDewdrops: List<Dewdrop> = emptyList(),
    val vineBonusGained: Int = 0
)

data class BoardValidationSnapshot(
    val cols: Int,
    val rows: Int,
    val unbloomedFlowerKeys: Set<String>,
    val allFlowerGroupSizes: Map<String, Int?>,
    val dewdropsByKey: Map<String, Dewdrop>,
    val obstacleKeys: Set<String>,
    val remainingLoops: Int,
    val remainingVine: Int,
    /** Sleeping flowers that no loop may collect yet. */
    val asleepFlowerKeys: Set<String> = emptySet()
)

object LoopValidator {

    fun checkAppendPoint(
        currentPoints: List<GridPoint>,
        nextPoint: GridPoint,
        cols: Int,
        rows: Int
    ): AppendStepResult {
        if (nextPoint.x < 0 || nextPoint.x > cols || nextPoint.y < 0 || nextPoint.y > rows) {
            return AppendStepResult.OUT_OF_BOUNDS
        }
        if (currentPoints.isEmpty()) {
            return AppendStepResult.ADDED
        }
        val last = currentPoints.last()
        if (last == nextPoint) {
            return AppendStepResult.SAME_POINT
        }
        if (!PolygonGeometry.isOrthogonallyAdjacent(last, nextPoint)) {
            return AppendStepResult.NON_ADJACENT
        }

        val candidateEdge = PolygonGeometry.edgeKey(last, nextPoint)
        for (i in 0 until currentPoints.size - 1) {
            if (PolygonGeometry.edgeKey(currentPoints[i], currentPoints[i + 1]) == candidateEdge) {
                return AppendStepResult.REPEATED_EDGE
            }
        }

        if (nextPoint == currentPoints.first()) {
            return if (currentPoints.size >= 4) {
                AppendStepResult.CLOSED_LOOP
            } else {
                AppendStepResult.TOO_SHORT_TO_CLOSE
            }
        }

        for (i in 1 until currentPoints.size) {
            if (currentPoints[i] == nextPoint) {
                return AppendStepResult.SELF_INTERSECTING
            }
        }

        return AppendStepResult.ADDED
    }

    fun validateClosedLoop(
        points: List<GridPoint>,
        snapshot: BoardValidationSnapshot
    ): LoopValidationResult {
        val edgeCount = (points.size - 1).coerceAtLeast(0)

        if (points.size < 5) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.TOO_SHORT,
                message = "A loop needs at least 4 vine segments.",
                edgeCount = edgeCount
            )
        }

        if (points.first() != points.last()) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.NOT_CLOSED,
                message = "Return to the starting dot to close the loop.",
                edgeCount = edgeCount
            )
        }

        val usedEdges = HashSet<String>()
        val visitedVertices = HashSet<GridPoint>()
        visitedVertices.add(points.first())

        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            if (!PolygonGeometry.isOrthogonallyAdjacent(a, b)) {
                return LoopValidationResult(
                    valid = false,
                    reason = LoopRejectionReason.NON_ADJACENT_STEP,
                    message = "Vines can only follow straight grid edges.",
                    edgeCount = edgeCount
                )
            }
            val ek = PolygonGeometry.edgeKey(a, b)
            if (!usedEdges.add(ek)) {
                return LoopValidationResult(
                    valid = false,
                    reason = LoopRejectionReason.REPEATED_EDGE,
                    message = "Vines cannot trace over the same edge twice.",
                    edgeCount = edgeCount
                )
            }

            val isFinalReturn = i == points.size - 2
            if (!isFinalReturn && !visitedVertices.add(b)) {
                return LoopValidationResult(
                    valid = false,
                    reason = LoopRejectionReason.SELF_INTERSECTING,
                    message = "Vine loops cannot cross themselves.",
                    edgeCount = edgeCount
                )
            }
        }

        if (snapshot.remainingLoops < 1) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.NO_LOOPS_REMAINING,
                message = "No loops remaining.",
                edgeCount = edgeCount
            )
        }

        if (edgeCount > snapshot.remainingVine) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.EXCEEDS_VINE_BUDGET,
                message = "Needs $edgeCount vine, but only ${snapshot.remainingVine} left.",
                edgeCount = edgeCount
            )
        }

        val enclosedCells = PolygonGeometry.getEnclosedCells(points, snapshot.cols, snapshot.rows)
        val enclosedObstacles = mutableListOf<CellCoord>()
        val enclosedUnbloomedFlowers = mutableListOf<CellCoord>()
        val enclosedAllFlowerCoords = mutableListOf<CellCoord>()
        val enclosedDewdrops = mutableListOf<Dewdrop>()

        for (cell in enclosedCells) {
            val key = cell.key()
            if (snapshot.obstacleKeys.contains(key)) {
                enclosedObstacles.add(cell)
            }
            if (snapshot.allFlowerGroupSizes.containsKey(key)) {
                enclosedAllFlowerCoords.add(cell)
                if (snapshot.unbloomedFlowerKeys.contains(key)) {
                    enclosedUnbloomedFlowers.add(cell)
                }
            }
            val dew = snapshot.dewdropsByKey[key]
            if (dew != null && !dew.collected) {
                enclosedDewdrops.add(dew)
            }
        }

        if (enclosedObstacles.isNotEmpty()) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.ENCLOSES_OBSTACLE,
                message = "Rocks cannot be enclosed inside a vine loop.",
                edgeCount = edgeCount,
                enclosedCells = enclosedCells,
                enclosedUnbloomedFlowers = enclosedUnbloomedFlowers,
                enclosedAllFlowersCount = enclosedAllFlowerCoords.size,
                enclosedObstacles = enclosedObstacles,
                enclosedDewdrops = enclosedDewdrops
            )
        }

        val sleepingEnclosed = enclosedUnbloomedFlowers.filter { snapshot.asleepFlowerKeys.contains(it.key()) }
        if (sleepingEnclosed.isNotEmpty()) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.ASLEEP_FLOWER,
                message = "A sleeping flower stays closed until a neighbour blooms.",
                edgeCount = edgeCount,
                enclosedCells = enclosedCells,
                enclosedUnbloomedFlowers = enclosedUnbloomedFlowers,
                enclosedAllFlowersCount = enclosedAllFlowerCoords.size,
                enclosedDewdrops = enclosedDewdrops
            )
        }

        if (enclosedUnbloomedFlowers.isEmpty()) {
            return LoopValidationResult(
                valid = false,
                reason = LoopRejectionReason.NO_NEW_FLOWERS,
                message = "Enclose at least one unopened flower bud.",
                edgeCount = edgeCount,
                enclosedCells = enclosedCells,
                enclosedAllFlowersCount = enclosedAllFlowerCoords.size,
                enclosedDewdrops = enclosedDewdrops
            )
        }

        val totalFlowersInLoop = enclosedAllFlowerCoords.size
        for (coord in enclosedUnbloomedFlowers) {
            val req = snapshot.allFlowerGroupSizes[coord.key()]
            if (req != null && totalFlowersInLoop != req) {
                val msg = if (req == 1) {
                    "Solitary bud (1) must be looped alone (found $totalFlowersInLoop flowers)."
                } else {
                    "Harmony bud ($req) needs $req flowers in its loop (found $totalFlowersInLoop)."
                }
                return LoopValidationResult(
                    valid = false,
                    reason = LoopRejectionReason.HARMONY_MISMATCH,
                    message = msg,
                    edgeCount = edgeCount,
                    enclosedCells = enclosedCells,
                    enclosedUnbloomedFlowers = enclosedUnbloomedFlowers,
                    enclosedAllFlowersCount = totalFlowersInLoop,
                    enclosedObstacles = enclosedObstacles,
                    enclosedDewdrops = enclosedDewdrops
                )
            }
        }

        val bonus = enclosedDewdrops.sumOf { it.vineBonus }

        return LoopValidationResult(
            valid = true,
            edgeCount = edgeCount,
            enclosedCells = enclosedCells,
            enclosedUnbloomedFlowers = enclosedUnbloomedFlowers,
            enclosedAllFlowersCount = totalFlowersInLoop,
            enclosedObstacles = enclosedObstacles,
            enclosedDewdrops = enclosedDewdrops,
            vineBonusGained = bonus
        )
    }
}
