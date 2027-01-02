package com.cucer.redblocks.game

/** One square. Rows count from the top down, columns from left to right. */
data class Cell(val row: Int, val col: Int)

/** The seven pieces. [box] is the side of the square the piece rotates in. */
enum class Kind(val box: Int, private val spawn: List<Cell>) {
    I(4, listOf(Cell(1, 0), Cell(1, 1), Cell(1, 2), Cell(1, 3))),
    O(2, listOf(Cell(0, 0), Cell(0, 1), Cell(1, 0), Cell(1, 1))),
    T(3, listOf(Cell(0, 1), Cell(1, 0), Cell(1, 1), Cell(1, 2))),
    S(3, listOf(Cell(0, 1), Cell(0, 2), Cell(1, 0), Cell(1, 1))),
    Z(3, listOf(Cell(0, 0), Cell(0, 1), Cell(1, 1), Cell(1, 2))),
    J(3, listOf(Cell(0, 0), Cell(1, 0), Cell(1, 1), Cell(1, 2))),
    L(3, listOf(Cell(0, 2), Cell(1, 0), Cell(1, 1), Cell(1, 2)));

    /** Each piece is described once. Its other three turns are worked out from that, so they cannot disagree. */
    private val turns: List<List<Cell>> = generateSequence(spawn) { cells ->
        cells.map { Cell(it.col, box - 1 - it.row) }
    }.take(4).toList()

    /** The same four turns as numbers, one for each line of the box. Bit 0 is the left column. */
    private val bits: Array<IntArray> = Array(4) { turn ->
        IntArray(box) { line -> turns[turn].filter { it.row == line }.fold(0) { row, cell -> row or (1 shl cell.col) } }
    }

    /** The four blocks of this kind after [turn] quarter turns, inside its box. */
    fun cells(turn: Int): List<Cell> = turns[turn]

    /** One line of the box as a number, for the quick check in [Board]. */
    internal fun rowBits(turn: Int, line: Int): Int = bits[turn][line]
}

/** A piece on the board. [row] and [col] locate the top left corner of its box. */
data class Piece(val kind: Kind, val row: Int, val col: Int, val turn: Int = 0) {
    /** The four blocks of this piece, at their places on the board. */
    val cells: List<Cell> get() = kind.cells(turn).map { Cell(it.row + row, it.col + col) }

    /** The same piece somewhere else. Whether it fits there is for the board to say. */
    fun moved(rows: Int = 0, cols: Int = 0) = copy(row = row + rows, col = col + cols)

    companion object {
        /** A new piece, centred above the visible board. */
        fun spawn(kind: Kind) = Piece(kind, row = Board.HIDDEN - 2, col = (Board.WIDTH - kind.box) / 2)
    }
}
