package com.cucer.redblocks.game

/** The settled blocks. Immutable: every change returns a new board. */
class Board private constructor(private val rows: List<List<Kind?>>) {
    constructor() : this(List(HEIGHT) { EMPTY_ROW })

    operator fun get(row: Int, col: Int): Kind? = rows[row][col]

    fun fits(piece: Piece): Boolean = piece.cells.all { (row, col) ->
        row in 0 until HEIGHT && col in 0 until WIDTH && rows[row][col] == null
    }

    fun place(piece: Piece): Board {
        val filled = piece.cells.toSet()
        return Board(rows.mapIndexed { row, line ->
            line.mapIndexed { col, old -> if (Cell(row, col) in filled) piece.kind else old }
        })
    }

    fun fullRows(): List<Int> = rows.indices.filter { row -> rows[row].all { it != null } }

    fun clearFullRows(): Board {
        val kept = rows.filter { line -> line.any { it == null } }
        return Board(List(HEIGHT - kept.size) { EMPTY_ROW } + kept)
    }

    companion object {
        const val WIDTH = 10
        const val VISIBLE = 20

        /** Rows above the visible area, where new pieces appear. */
        const val HIDDEN = 2
        const val HEIGHT = VISIBLE + HIDDEN

        private val EMPTY_ROW: List<Kind?> = List(WIDTH) { null }

        /** Reads the lowest rows of a board from text. The last line is the floor; "." is empty. */
        fun parse(text: String): Board {
            val lines = text.trimIndent().trim().lines()
            val read = lines.map { line ->
                require(line.length == WIDTH) { "A row needs $WIDTH characters: '$line'" }
                line.map { c -> if (c == '.') null else Kind.valueOf(c.toString()) }
            }
            return Board(List(HEIGHT - read.size) { EMPTY_ROW } + read)
        }
    }
}
