package com.cucer.redblocks.game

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

    private val turns: List<List<Cell>> = generateSequence(spawn) { cells ->
        cells.map { Cell(it.col, box - 1 - it.row) }
    }.take(4).toList()

    /** The same four turns as numbers, one for each line of the box. Bit 0 is the left column. */
    private val bits: Array<IntArray> = Array(4) { turn ->
        IntArray(box) { line -> turns[turn].filter { it.row == line }.fold(0) { row, cell -> row or (1 shl cell.col) } }
    }

    fun cells(turn: Int): List<Cell> = turns[turn]

    internal fun rowBits(turn: Int, line: Int): Int = bits[turn][line]
}

/** A piece on the board. [row] and [col] locate the top left corner of its box. */
data class Piece(val kind: Kind, val row: Int, val col: Int, val turn: Int = 0) {
    val cells: List<Cell> get() = kind.cells(turn).map { Cell(it.row + row, it.col + col) }

    fun moved(rows: Int = 0, cols: Int = 0) = copy(row = row + rows, col = col + cols)

    companion object {
        fun spawn(kind: Kind) = Piece(kind, row = Board.HIDDEN - 2, col = (Board.WIDTH - kind.box) / 2)
    }
}
