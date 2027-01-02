package com.cucer.redblocks

import androidx.compose.ui.input.key.Key
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.Phase
import kotlin.test.*

/** The best score and the keyboard, without a screen. */
class SessionTest {
    private val scores = InMemoryScoreStore()
    private val session = Session(scores) { Game(seed = 4) }
    private val keyboard = Keyboard(session)

    /** A key goes down. */
    private fun press(key: Key) = keyboard.onKey(key, pressed = true)
    /** A key comes up. */
    private fun release(key: Key) = keyboard.onKey(key, pressed = false)
    /** Drops pieces until the board is full. */
    private fun playToTheEnd() = repeat(60) { session.play { hardDrop() } }

    /** Close the app and open it again: the best score is still there. */
    @Test fun theBestScoreIsThereAtTheNextOpening() {
        playToTheEnd()
        assertTrue(session.best > 0)
        assertEquals(session.best, Session(scores).best)
    }

    /** A weak game never lowers the best score. */
    @Test fun aLowerScoreLeavesTheBestAlone() {
        scores.best = 1_000_000
        val later = Session(scores) { Game(seed = 4) }
        later.play { hardDrop() }
        assertEquals(1_000_000, later.best)
        assertEquals(1_000_000, scores.best)
    }

    /** Starting again resets the score and keeps the best. */
    @Test fun aNewGameKeepsTheBest() {
        playToTheEnd()
        val best = session.best
        session.restart()
        assertEquals(0, session.state.score)
        assertEquals(best, session.best)
    }

    /** A long press of Space drops one piece, not the whole queue. */
    @Test fun holdingSpaceDropsOnePiece() {
        val next = session.state.next.first()
        repeat(10) { assertTrue(press(Key.Spacebar)) }
        assertEquals(next, session.state.piece.kind)
        assertEquals(0, session.state.piece.row)
        release(Key.Spacebar)
        press(Key.Spacebar)
        assertNotEquals(next, session.state.piece.kind)
    }

    /** A long press of an arrow does repeat. */
    @Test fun holdingAnArrowKeepsMoving() {
        val start = session.state.piece.col
        repeat(2) { press(Key.DirectionLeft) }
        assertEquals(start - 2, session.state.piece.col)
    }

    /** A long press of P pauses once and does not switch back and forth. */
    @Test fun holdingPauseDoesNotFlicker() {
        repeat(5) { press(Key.P) }
        assertEquals(Phase.Paused, session.state.phase)
    }

    /** A key let go in another window is never reported. It must not stay blocked. */
    @Test fun aKeyReleasedInAnotherWindowWorksAgain() {
        press(Key.P)
        keyboard.releaseAll()
        press(Key.P)
        assertEquals(Phase.Playing, session.state.phase)
    }

    /** Only Enter starts a new game, and only after the end. */
    @Test fun enterStartsAgainOnlyAfterTheEnd() {
        assertFalse(press(Key.Enter))
        release(Key.Enter)
        playToTheEnd()
        assertEquals(Phase.Over, session.state.phase)
        assertFalse(press(Key.Spacebar), "other keys must not start a game by accident")
        assertTrue(press(Key.Enter))
        assertEquals(Phase.Playing, session.state.phase)
    }

    /** Keys the game does not use still work for the browser or the computer. */
    @Test fun unknownKeysAreLeftToTheSystem() = assertFalse(press(Key.F5))
}
