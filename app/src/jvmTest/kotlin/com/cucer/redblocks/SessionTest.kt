package com.cucer.redblocks

import androidx.compose.ui.input.key.Key
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.Phase
import kotlin.test.*

class SessionTest {
    private val scores = InMemoryScoreStore()
    private val session = Session(scores) { Game(seed = 4) }
    private val keyboard = Keyboard(session)

    private fun press(key: Key) = keyboard.onKey(key, pressed = true)
    private fun release(key: Key) = keyboard.onKey(key, pressed = false)
    private fun playToTheEnd() = repeat(60) { session.play { hardDrop() } }

    @Test fun theBestScoreIsThereAtTheNextOpening() {
        playToTheEnd()
        assertTrue(session.best > 0)
        assertEquals(session.best, Session(scores).best)
    }

    @Test fun aLowerScoreLeavesTheBestAlone() {
        scores.best = 1_000_000
        val later = Session(scores) { Game(seed = 4) }
        later.play { hardDrop() }
        assertEquals(1_000_000, later.best)
        assertEquals(1_000_000, scores.best)
    }

    @Test fun aNewGameKeepsTheBest() {
        playToTheEnd()
        val best = session.best
        session.restart()
        assertEquals(0, session.state.score)
        assertEquals(best, session.best)
    }

    @Test fun holdingSpaceDropsOnePiece() {
        val next = session.state.next.first()
        repeat(10) { assertTrue(press(Key.Spacebar)) }
        assertEquals(next, session.state.piece.kind)
        assertEquals(0, session.state.piece.row)
        release(Key.Spacebar)
        press(Key.Spacebar)
        assertNotEquals(next, session.state.piece.kind)
    }

    @Test fun holdingAnArrowKeepsMoving() {
        val start = session.state.piece.col
        repeat(2) { press(Key.DirectionLeft) }
        assertEquals(start - 2, session.state.piece.col)
    }

    @Test fun holdingPauseDoesNotFlicker() {
        repeat(5) { press(Key.P) }
        assertEquals(Phase.Paused, session.state.phase)
    }

    @Test fun aKeyReleasedInAnotherWindowWorksAgain() {
        press(Key.P)
        keyboard.releaseAll()
        press(Key.P)
        assertEquals(Phase.Playing, session.state.phase)
    }

    @Test fun enterStartsAgainOnlyAfterTheEnd() {
        assertFalse(press(Key.Enter))
        release(Key.Enter)
        playToTheEnd()
        assertEquals(Phase.Over, session.state.phase)
        assertFalse(press(Key.Spacebar), "other keys must not start a game by accident")
        assertTrue(press(Key.Enter))
        assertEquals(Phase.Playing, session.state.phase)
    }

    @Test fun unknownKeysAreLeftToTheSystem() = assertFalse(press(Key.F5))
}
