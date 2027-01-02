package com.cucer.redblocks.game

/**
 * Offsets to try, in order, when a turned piece does not fit where it is.
 * They let a piece slide off a wall or into a gap instead of refusing to turn.
 */
internal object Kicks {
    /** Lets the tables below be written the usual way, column first. */
    private fun offsets(vararg colRow: Pair<Int, Int>) = colRow.map { (col, row) -> Cell(row, col) }

    // Indexed by the turn the piece starts from, for a clockwise turn. Rows grow downwards.
    private val standard = listOf(
        offsets(0 to 0, -1 to 0, -1 to -1, 0 to 2, -1 to 2),
        offsets(0 to 0, 1 to 0, 1 to 1, 0 to -2, 1 to -2),
        offsets(0 to 0, 1 to 0, 1 to -1, 0 to 2, 1 to 2),
        offsets(0 to 0, -1 to 0, -1 to 1, 0 to -2, -1 to -2),
    )
    // The long piece has a table of its own, because it turns in a larger box.
    private val long = listOf(
        offsets(0 to 0, -2 to 0, 1 to 0, -2 to 1, 1 to -2),
        offsets(0 to 0, -1 to 0, 2 to 0, -1 to -2, 2 to 1),
        offsets(0 to 0, 2 to 0, -1 to 0, 2 to -1, -1 to 2),
        offsets(0 to 0, 1 to 0, -2 to 0, 1 to 2, -2 to -1),
    )

    /** The places to try for one turn of [kind], best first. The square looks the same after a turn, so it stays. */
    fun of(kind: Kind, from: Int, clockwise: Boolean): List<Cell> {
        if (kind == Kind.O) return listOf(Cell(0, 0))
        val table = if (kind == Kind.I) long else standard
        if (clockwise) return table[from]
        // Turning back undoes the clockwise turn that would have led here.
        return table[(from + 3) % 4].map { Cell(-it.row, -it.col) }
    }
}
