package com.cucer.redblocks.game

import kotlin.random.Random

/** A game is running, resting or finished. */
enum class Phase { Playing, Paused, Over }

/**
 * Everything the screen needs to draw one moment of the game. It never changes: each move makes a new one. So the
 * screen can never show half a move.
 */
data class GameState(
    val board: Board,
    val piece: Piece,
    val next: List<Kind>,
    val held: Kind? = null,
    val canHold: Boolean = true,
    val score: Int = 0,
    val lines: Int = 0,
    /** Rows removed by the last piece that settled, as they were before removal. */
    val cleared: List<Int> = emptyList(),
    val phase: Phase = Phase.Playing,
) {
    /** Every ten rows make a level, and every level is faster. */
    val level: Int get() = lines / LINES_PER_LEVEL + 1

    /** Where the piece would land if dropped now. */
    val ghost: Piece get() = piece.copy(row = board.landingRow(piece))

    companion object {
        /** Rows to clear before the next level. */
        const val LINES_PER_LEVEL = 10
    }
}

/**
 * The rules of the game. It knows nothing about screens or clocks: the caller
 * reports how much time has passed through [tick] and draws [state].
 */
class Game(seed: Long = Random.nextLong(), board: Board = Board()) {
    private val random = Random(seed)
    /** The pieces still to come. */
    private val queue = ArrayDeque<Kind>()
    /** Milliseconds since the piece last fell a row. */
    private var fallTime = 0L
    /** Milliseconds the piece has been resting on something. */
    private var groundTime = 0L
    /** How often this piece has bought more time by moving on the ground. */
    private var groundMoves = 0

    /** The lowest row the piece has reached. Only a new low earns a fresh delay. */
    private var lowestRow = 0

    /** The moment to draw. Anyone may read it, only the rules can change it. */
    var state: GameState = GameState(board, Piece.spawn(draw()), upcoming())
        private set

    /** One column to the left, if there is room. */
    fun left() = moveTo(state.piece.moved(cols = -1))
    /** One column to the right, if there is room. */
    fun right() = moveTo(state.piece.moved(cols = 1))

    /** A quarter turn. If the turned piece does not fit, nearby places are tried before the turn is refused. */
    fun turn(clockwise: Boolean = true) {
        val from = state.piece
        val turn = (from.turn + if (clockwise) 1 else 3) % 4
        val kick = Kicks.of(from.kind, from.turn, clockwise)
            .firstOrNull { state.board.fits(from.kind, turn, from.row + it.row, from.col + it.col) } ?: return
        moveTo(Piece(from.kind, from.row + kick.row, from.col + kick.col, turn))
    }

    /** One row down at the player's request. Worth a point. */
    fun softDrop() {
        if (state.phase != Phase.Playing) return
        if (fall()) state = state.copy(score = state.score + 1)
    }

    /** Straight to the floor. Worth two points a row. */
    fun hardDrop() {
        if (state.phase != Phase.Playing) return
        val landing = state.ghost
        val rows = landing.row - state.piece.row
        state = state.copy(piece = landing, score = state.score + 2 * rows)
        settle()
    }

    /** Sets the piece aside for later, once per piece. */
    fun hold() {
        val now = state
        if (now.phase != Phase.Playing || !now.canHold) return
        val incoming = now.held ?: draw()
        state = now.copy(held = now.piece.kind, canHold = false)
        enter(incoming)
    }

    /** Pauses, or goes on. A finished game stays finished. */
    fun togglePause() {
        state = when (state.phase) {
            Phase.Playing -> state.copy(phase = Phase.Paused)
            Phase.Paused -> state.copy(phase = Phase.Playing)
            Phase.Over -> state
        }
    }

    /** Lets time pass. A loose piece falls, and a resting piece settles when its delay is over. */
    fun tick(millis: Long) {
        if (state.phase != Phase.Playing) return
        if (onGround()) {
            fallTime = 0
            groundTime += millis
            if (groundTime >= LOCK_DELAY) settle()
            return
        }
        fallTime += millis
        val interval = fallInterval(state.level)
        while (fallTime >= interval) {
            fallTime -= interval
            if (!fall()) break
        }
    }

    /** True when something is right under the piece. */
    private fun onGround(): Boolean {
        val piece = state.piece
        return !state.board.fits(piece.kind, piece.turn, piece.row + 1, piece.col)
    }

    /** One row down. Says whether there was room. */
    private fun fall(): Boolean {
        val lower = state.piece.moved(rows = 1)
        if (!state.board.fits(lower)) return false
        state = state.copy(piece = lower)
        // A turn can lift the piece. Falling back to where it was is not progress,
        // or a player could spin a piece on the floor for ever.
        if (lower.row > lowestRow) {
            lowestRow = lower.row
            groundTime = 0
        }
        return true
    }

    /** Puts the piece in a new place, if the game is running and the place is free. */
    private fun moveTo(place: Piece) {
        if (state.phase != Phase.Playing || !state.board.fits(place)) return
        // Moving on the ground buys time, but not forever.
        if (onGround() && groundMoves < MAX_GROUND_MOVES) {
            groundMoves++
            groundTime = 0
        }
        state = state.copy(piece = place)
    }

    /**
     * The piece becomes part of the board. Full rows leave, the score grows, and the next piece comes, or the game
     * ends because the piece never reached the visible board.
     */
    private fun settle() {
        val now = state
        val placed = now.board.place(now.piece)
        val cleared = placed.fullRows()
        state = now.copy(
            board = placed.clearFullRows(),
            score = now.score + LINE_SCORES[cleared.size] * now.level,
            lines = now.lines + cleared.size,
            cleared = cleared,
            canHold = true,
        )
        if (now.piece.cells.all { it.row < Board.HIDDEN }) {
            state = state.copy(phase = Phase.Over)
        } else {
            enter(draw())
        }
    }

    /** Brings a piece in at the top. If there is no room for it, the game is over. */
    private fun enter(kind: Kind) {
        fallTime = 0
        groundTime = 0
        groundMoves = 0
        val piece = Piece.spawn(kind)
        lowestRow = piece.row
        val fits = state.board.fits(piece)
        state = state.copy(piece = piece, next = upcoming(), phase = if (fits) state.phase else Phase.Over)
    }

    /** Pieces come in shuffled sets of seven, so none stays away for long. */
    private fun draw(): Kind {
        refill()
        return queue.removeFirst()
    }

    /** The next pieces, as the player sees them. */
    private fun upcoming(): List<Kind> {
        refill()
        return queue.take(PREVIEW)
    }

    /** Keeps enough pieces in the queue to fill the preview after one is taken. */
    private fun refill() {
        while (queue.size <= PREVIEW) queue += Kind.entries.shuffled(random)
    }

    companion object {
        /** How many coming pieces the player sees. */
        const val PREVIEW = 3
        /** Milliseconds a resting piece can still be moved before it settles. */
        const val LOCK_DELAY = 500L
        /** After this many moves on the ground, moving no longer buys time. */
        const val MAX_GROUND_MOVES = 15
        /** Points for 0, 1, 2, 3 and 4 rows at once, multiplied by the level. Four together pay best. */
        private val LINE_SCORES = listOf(0, 100, 300, 500, 800)

        /** Milliseconds a piece takes to fall one row. */
        fun fallInterval(level: Int): Long = FALL[(level - 1).coerceIn(FALL.indices)]
        private val FALL = listOf<Long>(1000, 793, 618, 473, 355, 262, 190, 135, 94, 64, 43, 28, 18, 11, 7)
    }
}
