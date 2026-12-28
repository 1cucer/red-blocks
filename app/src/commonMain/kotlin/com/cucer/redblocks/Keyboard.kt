package com.cucer.redblocks

import androidx.compose.ui.input.key.Key
import com.cucer.redblocks.game.Phase

/**
 * Turns keys into moves.
 *
 * A key that is held down repeats. That is right for moving, and wrong for the
 * rest: one long press of Space would drop every piece in the queue.
 */
class Keyboard(private val session: Session) {
    private val held = mutableSetOf<Key>()

    /** Returns true when the game used the key. */
    fun onKey(key: Key, pressed: Boolean): Boolean {
        if (!pressed) {
            held -= key
            return false
        }
        val repeated = !held.add(key)
        if (session.state.phase == Phase.Over) {
            if (key != Key.Enter) return false
            if (!repeated) session.restart()
            return true
        }
        when (key) {
            Key.DirectionLeft, Key.A -> session.play { left() }
            Key.DirectionRight, Key.D -> session.play { right() }
            Key.DirectionDown, Key.S -> session.play { softDrop() }
            Key.DirectionUp, Key.X, Key.W -> if (!repeated) session.play { turn() }
            Key.Z -> if (!repeated) session.play { turn(clockwise = false) }
            Key.Spacebar -> if (!repeated) session.play { hardDrop() }
            Key.C -> if (!repeated) session.play { hold() }
            Key.P, Key.Escape -> if (!repeated) session.play { togglePause() }
            else -> return false
        }
        return true
    }

    /** Call it when the window loses the keyboard: the release of a key is then never reported. */
    fun releaseAll() = held.clear()
}
