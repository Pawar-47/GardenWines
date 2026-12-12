package com.bloombound

import com.bloombound.board.CellCoord
import com.bloombound.board.GridPoint
import com.bloombound.drawing.AppendStepResult
import com.bloombound.drawing.BoardValidationSnapshot
import com.bloombound.drawing.LoopRejectionReason
import com.bloombound.drawing.LoopValidator
import com.bloombound.entities.Dewdrop
import com.bloombound.game.GameController
import com.bloombound.game.GameSession
import com.bloombound.levels.LevelRepository
import com.bloombound.levels.LevelValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloomboundEngineTest {

    @Test
    fun allTwentyLevelsAreValidAndSolvable() {
        val reports = LevelValidator.validateAll(LevelRepository.levels)
        assertEquals(20, reports.size)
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
    fun dewdropBonusAndUndoWorkCorrectly() {
        val level8 = LevelRepository.getLevel(8) // Morning Dew (+4 Dewdrop)
        val controller = GameController(level8)
        val loop1 = level8.expectedSolution[0].points
        val out1 = controller.submitLoop(loop1)
        assertTrue(out1.validation.valid)
        assertEquals(4, out1.vineBonusGained)
        assertEquals(4, out1.session.remainingVine) // 6 - 6 + 4

        val loop2 = level8.expectedSolution[1].points
        val out2 = controller.submitLoop(loop2)
        assertTrue(out2.validation.valid)
        assertEquals(GameSession.SessionOutcome.VICTORY, out2.session.status)

        assertTrue(controller.undo())
        assertEquals(GameSession.SessionOutcome.ACTIVE, controller.session.status)
        assertEquals(4, controller.session.remainingVine)
    }
}
