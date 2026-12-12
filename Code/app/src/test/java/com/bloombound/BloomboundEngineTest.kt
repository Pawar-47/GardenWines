package com.bloombound

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.drawing.AppendStepResult
import com.bloombound.drawing.BoardValidationSnapshot
import com.bloombound.drawing.LoopRejectionReason
import com.bloombound.drawing.LoopValidator
import com.bloombound.entities.Dewdrop
import com.bloombound.entities.Flower
import com.bloombound.entities.FlowerKind
import com.bloombound.entities.FlowerState
import com.bloombound.game.GameController
import com.bloombound.game.GameSession
import com.bloombound.gameplay.Booster
import com.bloombound.gameplay.ChainReactionManager
import com.bloombound.gameplay.PollenManager
import com.bloombound.levels.LevelRepository
import com.bloombound.levels.LevelValidator
import com.bloombound.levels.ObjectiveKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloomboundEngineTest {

    @Test
    fun allThirtyLevelsAreValidAndSolvable() {
        val reports = LevelValidator.validateAll(LevelRepository.levels)
        assertEquals(30, reports.size)
        for (report in reports) {
            assertTrue("Level ${report.levelId} errors: ${report.errors}", report.valid)
        }
    }

    @Test
    fun loopValidationCoversHarmonyDewdropsAndEdgeCases() {
        val snap = BoardValidationSnapshot(
            cols = 5,
            rows = 5,
            unbloomedFlowerKeys = setOf("1,1", "2,1"),
            allFlowerGroupSizes = mapOf("1,1" to 2, "2,1" to 2),
            dewdropsByKey = mapOf("0,1" to Dewdrop(CellCoord(0, 1), vineBonus = 4)),
            obstacleKeys = setOf("2,2"),
            remainingLoops = 2,
            remainingVine = 8
        )

        // Harmony mismatch: 1 flower instead of 2
        val harmonyFail = LoopValidator.validateClosedLoop(
            listOf(GridPoint(1, 1), GridPoint(2, 1), GridPoint(2, 2), GridPoint(1, 2), GridPoint(1, 1)),
            snap
        )
        assertFalse(harmonyFail.valid)
        assertEquals(LoopRejectionReason.HARMONY_MISMATCH, harmonyFail.reason)

        // Valid 2-flower loop
        val rectLoop = LoopValidator.validateClosedLoop(
            listOf(
                GridPoint(1, 1), GridPoint(2, 1), GridPoint(3, 1),
                GridPoint(3, 2), GridPoint(2, 2), GridPoint(1, 2), GridPoint(1, 1)
            ),
            snap
        )
        assertTrue(rectLoop.valid)
        assertEquals(2, rectLoop.enclosedUnbloomedFlowers.size)

        // Encloses rock
        val rockLoop = LoopValidator.validateClosedLoop(
            listOf(
                GridPoint(1, 1), GridPoint(2, 1), GridPoint(3, 1),
                GridPoint(3, 2), GridPoint(3, 3), GridPoint(2, 3),
                GridPoint(1, 3), GridPoint(1, 2), GridPoint(1, 1)
            ),
            snap
        )
        assertFalse(rockLoop.valid)
        assertEquals(LoopRejectionReason.ENCLOSES_OBSTACLE, rockLoop.reason)

        // Diagonal & repeated edge checks
        assertEquals(
            AppendStepResult.NON_ADJACENT,
            LoopValidator.checkAppendPoint(listOf(GridPoint(1, 1)), GridPoint(2, 2), 5, 5)
        )
        assertEquals(
            AppendStepResult.REPEATED_EDGE,
            LoopValidator.checkAppendPoint(listOf(GridPoint(1, 1), GridPoint(2, 1)), GridPoint(1, 1), 5, 5)
        )
    }

    @Test
    fun everyLevelIsWonByItsExpectedSolution() {
        for (level in LevelRepository.levels) {
            val controller = GameController(level)
            var last = controller.session
            for (loop in level.expectedSolution) {
                val out = controller.submitLoop(loop.points)
                assertTrue("Level ${level.id}: ${out.validation.message}", out.validation.valid)
                last = out.session
            }
            assertEquals("Level ${level.id}", GameSession.SessionOutcome.VICTORY, last.status)
            assertEquals(
                "Level ${level.id} should bloom every flower",
                level.requiredFlowerCount,
                last.board.bloomedCount()
            )
            assertTrue("Level ${level.id} should be fully solved", last.objectivesDone.isNotEmpty())
            assertTrue("Level ${level.id} should award stars", last.starsEarned >= 1)
        }
    }

    @Test
    fun everyBoardIsFullyPlantedWithPlayableFlowers() {
        for (level in LevelRepository.levels) {
            val occupied = level.flowers.size + level.dewdrops.size + level.obstacles.size
            assertEquals(
                "Level ${level.id} leaves dead soil",
                level.cols * level.rows,
                occupied
            )
            val seen = HashSet<String>()
            for (flower in level.flowers) {
                assertTrue(
                    "Level ${level.id} plants (${flower.coord.col},${flower.coord.row}) twice",
                    seen.add(flower.coord.key())
                )
            }
        }
    }

    @Test
    fun sunflowerNeedsTwoLoopsToOpen() {
        val level = LevelRepository.levels.first { l -> l.flowers.any { it.kind == FlowerKind.SUNFLOWER } }
        val controller = GameController(level)

        // Every block loop but the sunflower's closing loop
        for (i in 0 until level.expectedSolution.size - 1) {
            val out = controller.submitLoop(level.expectedSolution[i].points)
            assertTrue("Level ${level.id} loop ${i + 1}: ${out.validation.message}", out.validation.valid)
        }

        val sunflowers = controller.session.board.flowers.filter { it.kind == FlowerKind.SUNFLOWER }
        assertTrue("Level ${level.id} should plant a sunflower", sunflowers.isNotEmpty())
        for (flower in sunflowers) {
            assertTrue("A sunflower stays half open after one loop", flower.needsMoreLoops())
        }
        assertEquals(GameSession.SessionOutcome.ACTIVE, controller.session.status)

        val closing = controller.submitLoop(level.expectedSolution.last().points)
        assertTrue("Level ${level.id} closing loop: ${closing.validation.message}", closing.validation.valid)
        for (flower in controller.session.board.flowers.filter { it.kind == FlowerKind.SUNFLOWER }) {
            assertTrue(
                "A sunflower should open fully after its second loop",
                flower.state == FlowerState.BLOOMING || flower.state == FlowerState.BLOOMED
            )
        }
        assertEquals(GameSession.SessionOutcome.VICTORY, controller.session.status)
    }

    @Test
    fun pollenMeterPaysOutGardenCharges() {
        val rolled = PollenManager.add(PollenManager.State(pollen = 30, charges = 0), 90)
        assertEquals(20, rolled.pollen)
        assertEquals(1, rolled.charges)

        val level = LevelRepository.getLevel(1)
        val controller = GameController(level)
        val out = controller.submitLoop(level.expectedSolution.first().points)
        assertTrue(out.pollenGained > 0)
        assertEquals(
            out.pollenGained,
            controller.session.pollen + controller.session.charges * PollenManager.METER_FULL
        )
    }

    @Test
    fun comboIsReportedWhenOneLoopBloomsSeveralFlowers() {
        val level = LevelRepository.levels.first { l ->
            l.expectedSolution.any { loop -> loop.points.size >= 9 }
        }
        val controller = GameController(level)
        var best: Int = 0
        for (loop in level.expectedSolution) {
            val out = controller.submitLoop(loop.points)
            assertTrue(out.validation.message ?: "", out.validation.valid)
            if (out.comboCount > best) best = out.comboCount
        }
        assertTrue("A loop should bloom two or more flowers", best >= 2)
    }

    @Test
    fun boosterNeedsAnEarnedCharge() {
        val controller = GameController(LevelRepository.getLevel(1))
        val refused = controller.useBooster(Booster.VINE_EXTENSION)
        assertFalse(refused.success)
        assertEquals(0, controller.session.charges)
    }

    @Test
    fun objectivesAreDescribedAndSatisfied() {
        val level = LevelRepository.getLevel(1)
        assertEquals(ObjectiveKind.BLOOM_ALL, level.objective.kind)
        val controller = GameController(level)
        for (loop in level.expectedSolution) {
            controller.submitLoop(loop.points)
        }
        assertTrue(controller.session.objectivesDone.contains(0))
        assertTrue(level.objective.description.isNotEmpty())
    }

    @Test
    fun sleepingFlowerWakesFromANeighbourAndThenBlooms() {
        val level = LevelRepository.levels.first { l -> l.flowers.any { it.kind == FlowerKind.SLEEPING } }
        val controller = GameController(level)
        val sleepers = controller.session.board.flowers.filter { it.kind == FlowerKind.SLEEPING }
        assertTrue(sleepers.isNotEmpty())
        assertTrue("A sleeping flower starts closed", sleepers.all { !it.awake })

        var wokenAt = -1
        for ((index, loop) in level.expectedSolution.withIndex()) {
            val out = controller.submitLoop(loop.points)
            assertTrue("Level ${level.id} loop ${index + 1}: ${out.validation.message}", out.validation.valid)
            if (wokenAt < 0 &&
                controller.session.board.flowers.any { it.kind == FlowerKind.SLEEPING && it.awake }
            ) {
                wokenAt = index
            }
        }

        assertTrue("A neighbour should wake the sleeping flower", wokenAt >= 0)
        for (flower in controller.session.board.flowers.filter { it.kind == FlowerKind.SLEEPING }) {
            assertTrue("The sleeping flower should end up awake", flower.awake)
            assertTrue(
                "The sleeping flower should open",
                flower.state == FlowerState.BLOOMING || flower.state == FlowerState.BLOOMED
            )
        }
        assertEquals(GameSession.SessionOutcome.VICTORY, controller.session.status)
    }

    @Test
    fun chainReactionsAreBoundedAndWakeOnlyNeighbours() {
        val frozen = Flower.create(CellCoord(1, 1), 3, 0, null, FlowerKind.SLEEPING)
        val neighbour = Flower.create(CellCoord(1, 2), 3, 1)
        val farAway = Flower.create(CellCoord(4, 4), 3, 2, null, FlowerKind.SLEEPING)

        val reaction = ChainReactionManager.react(
            newlyBloomed = listOf(neighbour.copy(state = FlowerState.BLOOMED)),
            allFlowers = listOf(frozen, neighbour.copy(state = FlowerState.BLOOMED), farAway)
        )

        assertEquals(listOf(frozen.coord), reaction.wokenCoords)
        assertTrue(reaction.events.isNotEmpty())
        assertTrue(reaction.events.size <= ChainReactionManager.MAX_EVENTS)
    }

    @Test
    fun everyLevelObjectiveIsDescribedAndReachable() {
        for (level in LevelRepository.levels) {
            assertTrue(level.objective.description.isNotEmpty())
            if (level.objective.kind == ObjectiveKind.FULL_SUNFLOWER) {
                assertTrue("Level ${level.id} needs a sunflower", level.flowers.any { it.kind == FlowerKind.SUNFLOWER })
            }
            if (level.objective.kind == ObjectiveKind.BLOOM_GOLDEN ||
                level.secondary?.kind == ObjectiveKind.BLOOM_GOLDEN
            ) {
                assertTrue("Level ${level.id} needs a golden flower", level.flowers.any { it.kind == FlowerKind.GOLDEN })
            }
            if (level.secondary?.kind == ObjectiveKind.BLOOM_RAINBOW) {
                assertTrue("Level ${level.id} needs a rainbow flower", level.flowers.any { it.kind == FlowerKind.RAINBOW })
            }
        }
    }

    @Test
    fun undoRestoresPreviousState() {
        val level = LevelRepository.getLevel(1)
        val controller = GameController(level)
        controller.submitLoop(level.expectedSolution[0].points)
        assertTrue(controller.undo())
        assertEquals(level.vineBudget, controller.session.remainingVine)
        assertEquals(level.maxLoops, controller.session.remainingLoops)
        assertEquals(0, controller.session.pollen)
        assertEquals(0, controller.session.charges)
        assertTrue(controller.session.objectivesDone.isEmpty())
    }
}
