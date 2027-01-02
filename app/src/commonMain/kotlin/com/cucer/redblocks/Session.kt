package com.cucer.redblocks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.GameState

/** Holds the running game and republishes its state to the screen after every move. */
class Session(
    private val scores: ScoreStore = InMemoryScoreStore(),
    private val newGame: () -> Game = { Game() },
) {
    private var game = newGame()
    /** What the screen draws. Compose notices when it changes and draws again. */
    var state: GameState by mutableStateOf(game.state)
        private set
    /** The best score ever reached on this device. */
    var best: Int by mutableStateOf(scores.best)
        private set

    /** Makes one move, shows the result, and keeps the score if it is a new best. */
    fun play(move: Game.() -> Unit) {
        game.move()
        state = game.state
        if (state.score > best) {
            best = state.score
            // Saved at once: a phone may close the app without a word.
            scores.best = best
        }
    }

    /** Begins a new game. The best score stays. */
    fun restart() {
        game = newGame()
        state = game.state
    }
}
