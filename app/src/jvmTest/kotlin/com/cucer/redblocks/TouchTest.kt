package com.cucer.redblocks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.cucer.redblocks.game.Board
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.Phase
import kotlin.test.*

/** Plays with a finger on the real phone screen. The game's clock stands still, so only the finger moves a piece. */
@OptIn(ExperimentalTestApi::class)
class TouchTest {
    private val session = Session { Game(seed = 4) }
    private val piece get() = session.state.piece
    private val firstNext = session.state.next.first()

    /** Shows the phone screen at the size of a common phone, then plays the steps. */
    private fun phone(steps: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent { Box(Modifier.size(360.dp, 740.dp)) { TallLayout(session) } }
        steps()
    }

    /** One finger on the board; distances are in columns, so the test does not depend on the size of the screen. */
    private fun ComposeUiTest.finger(gesture: TouchInjectionScope.(step: Float) -> Unit) {
        onNodeWithContentDescription("Board").performTouchInput { gesture(width / Board.WIDTH.toFloat()) }
        waitForIdle()
    }

    /** Touch and let go: a quarter turn, and nothing else. */
    @Test fun aTapTurns() = phone {
        finger { down(center); up() }
        assertEquals(1, piece.turn)
        assertEquals(0, piece.row)
    }

    /** The piece follows the finger, and a drag is never taken for a tap. */
    @Test fun aDragMovesOneColumnForEachColumnOfTheFinger() = phone {
        val start = piece.col
        finger { step -> down(center); repeat(6) { moveBy(Offset(-step * .35f, 0f), 50) }; up() }
        assertEquals(start - 2, piece.col)
        assertEquals(0, piece.turn, "a drag is not a tap")
    }

    /** A slow pull lowers the piece row by row. */
    @Test fun aSlowDragDownLowersThePiece() = phone {
        finger { step -> down(center); repeat(6) { moveBy(Offset(0f, step * .55f), 60) }; up() }
        assertEquals(3, piece.row)
        assertEquals(3, session.state.score, "one point for each row")
    }

    /** A quick flick down sends the piece to the floor. */
    @Test fun aFlickDrops() = phone {
        finger { step -> down(center); repeat(3) { moveBy(Offset(0f, step * 2), 10) }; up() }
        assertEquals(firstNext, piece.kind)
    }

    /** A finger that stops before it lifts has changed its mind, so nothing drops. */
    @Test fun aFingerThatStopsBeforeItLiftsDoesNotDrop() = phone {
        val kind = piece.kind
        finger { step -> down(center); repeat(3) { moveBy(Offset(0f, step * 2), 10) }; advanceEventTime(600); up() }
        assertEquals(kind, piece.kind, "the player changed their mind")
        assertTrue(session.state.board == Board())
    }

    /** The on-screen arrow moves once for a short press and keeps going for a long one. */
    @Test fun theArrowRepeatsWhileItIsHeld() = phone {
        val start = piece.col
        mainClock.autoAdvance = false
        val arrow = onNodeWithContentDescription("Move left")
        arrow.performTouchInput { down(center) }
        mainClock.advanceTimeBy(100)
        assertEquals(start - 1, piece.col, "a short press is one column")
        mainClock.advanceTimeBy(1_000)
        assertTrue(piece.cells.any { it.col == 0 }, "a long press reaches the wall")
        arrow.performTouchInput { up() }
    }

    /** A screen reader does not touch the screen: it asks a button to act. */
    @Test fun everyButtonWorksWithAScreenReader() = phone {
        val start = piece.col
        for (name in listOf("Move left", "Move right", "Move right")) {
            onNodeWithContentDescription(name).performSemanticsAction(SemanticsActions.OnClick)
        }
        assertEquals(start + 1, piece.col)
        onNodeWithText("Turn").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, piece.turn)
    }

    /** While the game is paused the buttons do nothing. Continue gives them back. */
    @Test fun pauseStopsTheFingerAndContinueGivesItBack() = phone {
        onNodeWithContentDescription("Pause").performClick()
        onNodeWithText("Paused").assertExists()
        val still = session.state
        onNodeWithText("Drop").performClick()
        assertEquals(still, session.state)
        onNodeWithText("Continue").performClick()
        assertEquals(Phase.Playing, session.state.phase)
        onNodeWithText("Paused").assertDoesNotExist()
    }

    /** The "Play again" button really starts a new game. */
    @Test fun afterTheEndANewGameStarts() = phone {
        repeat(60) { session.play { hardDrop() } }
        onNodeWithText("Game over").assertExists()
        onNodeWithText("Play again").performClick()
        assertEquals(0, session.state.score)
        onNodeWithText("Game over").assertDoesNotExist()
    }

    /** The only test with a running clock: the piece falls by itself, until the pause. */
    @Test fun timePullsThePieceDownUntilThePause() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { App(InMemoryScoreStore(), session) }
        mainClock.advanceTimeBy(2_600)
        assertEquals(2, piece.row, "one row each second on the first level")
        session.play { togglePause() }
        mainClock.advanceTimeBy(5_000)
        assertEquals(2, piece.row)
    }
}
