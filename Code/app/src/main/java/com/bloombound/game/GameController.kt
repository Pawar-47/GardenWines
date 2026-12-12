package com.bloombound.game

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.drawing.BoardValidationSnapshot
import com.bloombound.drawing.LoopValidationResult
import com.bloombound.drawing.LoopValidator
import com.bloombound.drawing.VinePath
import com.bloombound.entities.FlowerKind
import com.bloombound.entities.FlowerState
import com.bloombound.gameplay.Booster
import com.bloombound.gameplay.ChainReactionManager
import com.bloombound.gameplay.ComboSystem
import com.bloombound.gameplay.ObjectiveManager
import com.bloombound.gameplay.PollenManager
import com.bloombound.levels.LevelData
import kotlin.math.abs

data class LoopSubmissionOutcome(
    val session: GameSession,
    val validation: LoopValidationResult,
    val newlyBloomedCount: Int,
    val vineBonusGained: Int,
    val comboCount: Int = 0,
    val comboLabel: String? = null,
    val pollenGained: Int = 0,
    val chargeEarned: Boolean = false,
    val goldenBloomed: Int = 0,
    val objectivesCompleted: Int = 0,
    /** Human readable chain events produced by this loop, in order. */
    val chainEvents: List<String> = emptyList()
)

data class BoosterOutcome(
    val session: GameSession,
    val success: Boolean,
    val message: String,
    val target: CellCoord? = null
)

class GameController(initialLevel: LevelData) {

    var session: GameSession = GameSession.create(initialLevel)
        private set

    fun startLevel(level: LevelData) {
        session = GameSession.create(level)
    }

    fun restartLevel() {
        session = GameSession.create(session.level)
    }

    fun submitLoop(points: List<GridPoint>): LoopSubmissionOutcome {
        val validation = LoopValidator.validateClosedLoop(points, snapshot())
        if (!validation.valid) {
            return LoopSubmissionOutcome(session, validation, 0, 0)
        }

        val undoSnap = currentUndoSnapshot()
        val enclosedKeys = validation.enclosedUnbloomedFlowers.map { it.key() }.toSet()

        var bloomedNow = 0
        var goldenNow = 0
        val updatedFlowers = session.board.flowers.map { flower ->
            if (!enclosedKeys.contains(flower.coord.key())) {
                flower
            } else when (flower.kind) {
                FlowerKind.SUNFLOWER -> {
                    if (flower.state == FlowerState.BUD) {
                        // First loop only half opens a sunflower; a later loop completes it.
                        flower.copy(state = FlowerState.PARTIAL, bloomProgress = 0.55f)
                    } else {
                        bloomedNow++
                        flower.copy(state = FlowerState.BLOOMING, bloomProgress = 0f)
                    }
                }
                else -> {
                    bloomedNow++
                    if (flower.kind == FlowerKind.GOLDEN) goldenNow++
                    flower.copy(state = FlowerState.BLOOMING, bloomProgress = 0f)
                }
            }
        }

        val collectedDewSet = validation.enclosedDewdrops.map { it.coord.key() }.toSet()
        val updatedDewdrops = session.board.dewdrops.map { dew ->
            if (collectedDewSet.contains(dew.coord.key())) dew.copy(collected = true) else dew
        }

        val combo = ComboSystem.evaluate(bloomedNow)
        val pollenGained = bloomedNow * 10 + combo.pollenBonus + goldenNow * 10
        val pollenBefore = PollenManager.State(session.pollen, session.charges)
        val pollenAfter = PollenManager.add(pollenBefore, pollenGained)

        val bloomedBoard = session.board.copy(flowers = updatedFlowers, dewdrops = updatedDewdrops)

        // Chain reactions: a bloom can wake the sleeping flowers beside it.
        val fullyBloomed = session.board.flowers.filter { flower ->
            enclosedKeys.contains(flower.coord.key()) &&
                (flower.kind != FlowerKind.SUNFLOWER || flower.state == FlowerState.PARTIAL)
        }
        val chain = ChainReactionManager.react(fullyBloomed, updatedFlowers)
        val finalBoard = if (chain.wokenCoords.isEmpty()) {
            bloomedBoard
        } else {
            bloomedBoard.copy(
                flowers = bloomedBoard.flowers.map { flower ->
                    if (chain.wokenCoords.contains(flower.coord)) {
                        flower.copy(awake = true)
                    } else {
                        flower
                    }
                }
            )
        }

        val bloomedCount = finalBoard.bloomedCount()
        val required = session.level.requiredFlowerCount
        val nextLoops = session.remainingLoops - 1
        val nextVine = session.remainingVine - validation.edgeCount + validation.vineBonusGained

        val newVinePath = VinePath(
            points = points.toList(),
            edgeCount = validation.edgeCount,
            enclosedCells = validation.enclosedCells,
            bloomedFlowerCoords = validation.enclosedUnbloomedFlowers,
            collectedDewdropCoords = validation.enclosedDewdrops.map { it.coord },
            vineBonusGained = validation.vineBonusGained
        )

        val nextLoopsUsed = session.completedLoops.size + 1
        val comboBest = maxOf(session.comboBest, bloomedNow)
        val counters = ObjectiveManager.Counters(
            bloomed = bloomedCount,
            required = required,
            rainbow = finalBoard.bloomedRainbowCount(),
            golden = finalBoard.bloomedGoldenCount(),
            sunflowers = finalBoard.sunflowerCount(),
            sunflowersBloomed = finalBoard.bloomedSunflowerCount(),
            comboBest = comboBest,
            loopsUsed = nextLoopsUsed,
            vineSpent = session.level.vineBudget - nextVine,
            vineBudget = session.level.vineBudget
        )
        val objectivesDone = ObjectiveManager.completedIndices(session.level, counters)

        val outcome = when {
            GameRules.isVictory(bloomedCount, required) -> GameSession.SessionOutcome.VICTORY
            GameRules.isFailure(bloomedCount, required, nextLoops, nextVine) -> GameSession.SessionOutcome.FAILURE
            else -> GameSession.SessionOutcome.ACTIVE
        }

        val stars = if (outcome == GameSession.SessionOutcome.VICTORY) {
            GameRules.computeStars(session.level, nextLoops, nextVine, objectivesDone.size)
        } else 0

        session = session.copy(
            board = finalBoard,
            completedLoops = session.completedLoops + newVinePath,
            remainingLoops = nextLoops,
            remainingVine = nextVine,
            undoStack = session.undoStack + undoSnap,
            status = outcome,
            starsEarned = stars,
            pollen = pollenAfter.pollen,
            charges = pollenAfter.charges,
            comboBest = comboBest,
            objectivesDone = objectivesDone
        )

        return LoopSubmissionOutcome(
            session = session,
            validation = validation,
            newlyBloomedCount = bloomedNow,
            vineBonusGained = validation.vineBonusGained,
            comboCount = bloomedNow,
            comboLabel = combo.label,
            pollenGained = pollenGained,
            chargeEarned = pollenAfter.charges > pollenBefore.charges,
            goldenBloomed = goldenNow,
            objectivesCompleted = objectivesDone.size,
            chainEvents = chain.events
        )
    }

    /** The bud a helpful butterfly should point at: the one closest to other blooms. */
    fun hintTarget(): CellCoord? {
        val bloomed = session.board.flowers.filter { it.state == FlowerState.BLOOMED }.map { it.coord }
        return session.board.flowers
            .filter { it.awaitsLoop() }
            .maxByOrNull { flower ->
                bloomed.count { b ->
                    abs(b.col - flower.coord.col) + abs(b.row - flower.coord.row) <= 1
                }
            }?.coord
    }

    fun useBooster(booster: Booster): BoosterOutcome {
        if (session.charges <= 0) {
            return BoosterOutcome(
                session = session,
                success = false,
                message = "No garden charges yet. Bloom flowers to fill the pollen meter."
            )
        }

        return when (booster) {
            Booster.BUTTERFLY_ASSIST -> {
                val target = hintTarget()
                if (target == null) {
                    BoosterOutcome(session, false, "Every bud is already blooming.")
                } else {
                    session = session.copy(charges = session.charges - 1)
                    BoosterOutcome(session, true, "A butterfly circles the next group to close around.", target)
                }
            }
            Booster.VINE_EXTENSION -> {
                val undoSnap = currentUndoSnapshot()
                session = session.copy(
                    charges = session.charges - 1,
                    remainingVine = session.remainingVine + Booster.VINE_EXTENSION_AMOUNT,
                    undoStack = session.undoStack + undoSnap
                )
                BoosterOutcome(
                    session,
                    true,
                    "The vine grows ${Booster.VINE_EXTENSION_AMOUNT} extra segments."
                )
            }
            Booster.FLOWER_BOOST -> {
                val target = hintTarget()
                if (target == null) {
                    BoosterOutcome(session, false, "Every bud is already blooming.")
                } else {
                    openBud(target)
                }
            }
        }
    }

    /** Opens the bud at [target] as if a loop had just enclosed it. */
    private fun openBud(target: CellCoord): BoosterOutcome {
        val undoSnap = currentUndoSnapshot()
        val flowers = session.board.flowers.map { flower ->
            if (flower.coord != target) {
                flower
            } else when (flower.kind) {
                FlowerKind.SUNFLOWER -> if (flower.state == FlowerState.BUD) {
                    flower.copy(state = FlowerState.PARTIAL, bloomProgress = 0.55f)
                } else {
                    flower.copy(state = FlowerState.BLOOMING, bloomProgress = 0f)
                }
                else -> flower.copy(state = FlowerState.BLOOMING, bloomProgress = 0f)
            }
        }

        val board = session.board.copy(flowers = flowers)
        val bloomedCount = board.bloomedCount()
        val required = session.level.requiredFlowerCount
        val comboBest = maxOf(session.comboBest, 1)
        val objectivesDone = ObjectiveManager.completedIndices(
            level = session.level,
            counters = ObjectiveManager.Counters(
                bloomed = bloomedCount,
                required = required,
                rainbow = board.bloomedRainbowCount(),
                golden = board.bloomedGoldenCount(),
                sunflowers = board.sunflowerCount(),
                sunflowersBloomed = board.bloomedSunflowerCount(),
                comboBest = comboBest,
                loopsUsed = session.completedLoops.size,
                vineSpent = session.level.vineBudget - session.remainingVine,
                vineBudget = session.level.vineBudget
            )
        )

        val outcome = when {
            GameRules.isVictory(bloomedCount, required) -> GameSession.SessionOutcome.VICTORY
            GameRules.isFailure(bloomedCount, required, session.remainingLoops, session.remainingVine) ->
                GameSession.SessionOutcome.FAILURE
            else -> GameSession.SessionOutcome.ACTIVE
        }

        val stars = if (outcome == GameSession.SessionOutcome.VICTORY) {
            GameRules.computeStars(
                session.level,
                session.remainingLoops,
                session.remainingVine,
                objectivesDone.size
            )
        } else 0

        session = session.copy(
            board = board,
            charges = session.charges - 1,
            comboBest = comboBest,
            objectivesDone = objectivesDone,
            undoStack = session.undoStack + undoSnap,
            status = outcome,
            starsEarned = stars
        )

        return BoosterOutcome(session, true, "The bud opens in a burst of pollen.", target)
    }

    fun undo(): Boolean {
        val last = session.undoStack.lastOrNull() ?: return false
        val restoredFlowers = session.board.flowers.map { flower ->
            val key = flower.coord.key()
            when {
                last.bloomedKeys.contains(key) -> flower.copy(
                    state = FlowerState.BLOOMED,
                    bloomProgress = 1f
                )
                last.partialKeys.contains(key) -> flower.copy(
                    state = FlowerState.PARTIAL,
                    bloomProgress = 0.55f
                )
                else -> flower.copy(state = FlowerState.BUD, bloomProgress = 0f)
            }
        }
        val restoredDewdrops = session.board.dewdrops.map { dew ->
            dew.copy(collected = last.collectedDewdropKeys.contains(dew.coord.key()))
        }
        session = session.copy(
            board = session.board.copy(flowers = restoredFlowers, dewdrops = restoredDewdrops),
            completedLoops = last.completedLoops,
            remainingLoops = last.remainingLoops,
            remainingVine = last.remainingVine,
            undoStack = session.undoStack.dropLast(1),
            status = GameSession.SessionOutcome.ACTIVE,
            starsEarned = 0,
            pollen = last.pollen,
            charges = last.charges,
            comboBest = last.comboBest,
            objectivesDone = last.objectivesDone
        )
        return true
    }

    private fun snapshot(): BoardValidationSnapshot = BoardValidationSnapshot(
        cols = session.board.cols,
        rows = session.board.rows,
        unbloomedFlowerKeys = session.board.unbloomedFlowerKeys(),
        allFlowerGroupSizes = session.board.allFlowerGroupSizes(),
        dewdropsByKey = session.board.dewdropsByKey(),
        obstacleKeys = session.board.obstacleKeys(),
        remainingLoops = session.remainingLoops,
        remainingVine = session.remainingVine,
        asleepFlowerKeys = session.board.asleepFlowerKeys()
    )

    private fun currentUndoSnapshot(): MoveUndoSnapshot = MoveUndoSnapshot(
        completedLoops = session.completedLoops.toList(),
        bloomedKeys = session.board.flowers
            .filter { it.state == FlowerState.BLOOMED || it.state == FlowerState.BLOOMING }
            .map { it.coord.key() }
            .toSet(),
        partialKeys = session.board.flowers
            .filter { it.state == FlowerState.PARTIAL }
            .map { it.coord.key() }
            .toSet(),
        collectedDewdropKeys = session.board.dewdrops
            .filter { it.collected }
            .map { it.coord.key() }
            .toSet(),
        remainingLoops = session.remainingLoops,
        remainingVine = session.remainingVine,
        pollen = session.pollen,
        charges = session.charges,
        comboBest = session.comboBest,
        objectivesDone = session.objectivesDone
    )
}
