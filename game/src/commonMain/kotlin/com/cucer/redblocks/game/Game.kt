package com.cucer.redblocks.game

import kotlin.random.Random

enum class Phase { Playing, Paused, Over }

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
    val level: Int get() = lines / LINES_PER_LEVEL + 1

    /** Where the piece would land if dropped now. */
    val ghost: Piece get() = piece.copy(row = board.landingRow(piece))

    companion object {
        const val LINES_PER_LEVEL = 10
    }
}

/**
 * The rules of the game. It knows nothing about screens or clocks: the caller
 * reports how much time has passed through [tick] and draws [state].
 */
class Game(seed: Long = Random.nextLong(), board: Board = Board()) {
    private val random = Random(seed)
    private val queue = ArrayDeque<Kind>()
    private var fallTime = 0L
    private var groundTime = 0L
    private var groundMoves = 0

    /** The lowest row the piece has reached. Only a new low earns a fresh delay. */
    private var lowestRow = 0

    var state: GameState = GameState(board, Piece.spawn(draw()), upcoming())
        private set

    fun left() = move { it.moved(cols = -1) }
    fun right() = move { it.moved(cols = 1) }

    fun turn(clockwise: Boolean = true) {
        val from = state.piece
        val turned = from.copy(turn = (from.turn + if (clockwise) 1 else 3) % 4)
        val kick = Kicks.of(from.kind, from.turn, clockwise)
            .firstOrNull { state.board.fits(turned.moved(it.row, it.col)) } ?: return
        move { turned.moved(kick.row, kick.col) }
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

    fun togglePause() {
        state = when (state.phase) {
            Phase.Playing -> state.copy(phase = Phase.Paused)
            Phase.Paused -> state.copy(phase = Phase.Playing)
            Phase.Over -> state
        }
    }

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

    private fun onGround(): Boolean {
        val piece = state.piece
        return !state.board.fits(piece.kind, piece.turn, piece.row + 1, piece.col)
    }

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

    private fun move(change: (Piece) -> Piece) {
        if (state.phase != Phase.Playing) return
        val moved = change(state.piece)
        if (!state.board.fits(moved)) return
        // Moving on the ground buys time, but not forever.
        if (onGround() && groundMoves < MAX_GROUND_MOVES) {
            groundMoves++
            groundTime = 0
        }
        state = state.copy(piece = moved)
    }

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

    private fun upcoming(): List<Kind> {
        refill()
        return queue.take(PREVIEW)
    }

    private fun refill() {
        while (queue.size <= PREVIEW) queue += Kind.entries.shuffled(random)
    }

    companion object {
        const val PREVIEW = 3
        const val LOCK_DELAY = 500L
        const val MAX_GROUND_MOVES = 15
        private val LINE_SCORES = listOf(0, 100, 300, 500, 800)

        /** Milliseconds a piece takes to fall one row. */
        fun fallInterval(level: Int): Long = FALL[(level - 1).coerceIn(FALL.indices)]
        private val FALL = listOf<Long>(1000, 793, 618, 473, 355, 262, 190, 135, 94, 64, 43, 28, 18, 11, 7)
    }
}
