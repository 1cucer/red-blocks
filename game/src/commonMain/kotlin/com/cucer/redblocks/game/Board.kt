package com.cucer.redblocks.game

/**
 * The settled blocks. Immutable: every change returns a new board.
 *
 * A row is a single number with one bit for each filled column, so asking "does
 * this piece fit?" compares a few numbers and allocates nothing. The colours sit
 * beside it in [kinds], and are read only to draw.
 */
class Board private constructor(
    /** One number a row. Bit 0 is the left column. */
    private val filled: IntArray,
    /** One byte a cell: 0 for empty, otherwise the kind's position plus one. */
    private val kinds: ByteArray,
) {
    constructor() : this(IntArray(HEIGHT), ByteArray(HEIGHT * WIDTH))

    /** What lies in one cell, or null when it is empty. Written `board[row, col]`. */
    operator fun get(row: Int, col: Int): Kind? {
        require(row in 0 until HEIGHT && col in 0 until WIDTH) { "No cell at row $row, column $col" }
        val stored = kinds[row * WIDTH + col].toInt()
        return if (stored == 0) null else Kind.entries[stored - 1]
    }

    /** True when every block of the piece is on the board and on a free cell. */
    fun fits(piece: Piece): Boolean = fits(piece.kind, piece.turn, piece.row, piece.col)

    /** The same question without building a [Piece] first, for the checks that run on every frame. */
    internal fun fits(kind: Kind, turn: Int, row: Int, col: Int): Boolean {
        // Farther out than this, no cell of the box can be on the board. It also keeps the shifts below valid.
        if (col <= -kind.box || col >= WIDTH) return false
        for (line in 0 until kind.box) {
            val cells = kind.rowBits(turn, line)
            if (cells == 0) continue // An empty line of the box may hang outside the board.
            if (row + line !in 0 until HEIGHT) return false
            // Left of the wall, the bits that would be shifted away must be empty.
            if (col < 0 && cells and ((1 shl -col) - 1) != 0) return false
            val placed = if (col < 0) cells ushr -col else cells shl col
            if (placed and FULL_ROW.inv() != 0) return false // Past the right wall.
            if (placed and filled[row + line] != 0) return false // On top of a settled block.
        }
        return true
    }

    /** The row where a falling piece stops. The piece itself must fit. */
    internal fun landingRow(piece: Piece): Int {
        var row = piece.row
        while (fits(piece.kind, piece.turn, row + 1, piece.col)) row++
        return row
    }

    /** Settles a piece. It must fit: a piece outside the board or on other blocks is a fault in the caller. */
    fun place(piece: Piece): Board {
        require(fits(piece)) { "$piece does not fit" }
        val newFilled = filled.copyOf()
        val newKinds = kinds.copyOf()
        val stored = (piece.kind.ordinal + 1).toByte()
        for (cell in piece.kind.cells(piece.turn)) {
            val row = piece.row + cell.row
            val col = piece.col + cell.col
            newFilled[row] = newFilled[row] or (1 shl col)
            newKinds[row * WIDTH + col] = stored
        }
        return Board(newFilled, newKinds)
    }

    /** The complete rows, from top to bottom. */
    fun fullRows(): List<Int> {
        // Most pieces complete nothing, so the usual answer costs no list.
        if (filled.none { it == FULL_ROW }) return emptyList()
        return filled.indices.filter { filled[it] == FULL_ROW }
    }

    /** Takes the complete rows out and lets everything above them move down. */
    fun clearFullRows(): Board {
        if (filled.none { it == FULL_ROW }) return this
        val newFilled = IntArray(HEIGHT)
        val newKinds = ByteArray(HEIGHT * WIDTH)
        // From the floor up, copy each row that stays to the lowest free place.
        var target = HEIGHT - 1
        for (row in HEIGHT - 1 downTo 0) {
            if (filled[row] == FULL_ROW) continue
            newFilled[target] = filled[row]
            kinds.copyInto(newKinds, target * WIDTH, row * WIDTH, (row + 1) * WIDTH)
            target--
        }
        return Board(newFilled, newKinds)
    }

    // Two boards with the same blocks are the same board. [filled] follows from [kinds].
    override fun equals(other: Any?) = this === other || other is Board && kinds.contentEquals(other.kinds)
    override fun hashCode() = kinds.contentHashCode()

    /** The rows as text, in the form [parse] reads. Failed tests print it. */
    override fun toString() = (0 until HEIGHT).joinToString("\n") { row ->
        (0 until WIDTH).joinToString("") { col -> this[row, col]?.name ?: "." }
    }

    /** The size of the board, and a way to write one down in a test. */
    companion object {
        const val WIDTH = 10
        const val VISIBLE = 20

        /** Rows above the visible area, where new pieces appear. */
        const val HIDDEN = 2
        const val HEIGHT = VISIBLE + HIDDEN

        /** Ten filled columns: ten bits set. */
        private const val FULL_ROW = (1 shl WIDTH) - 1

        /** Reads the lowest rows of a board from text. The last line is the floor; "." is empty. */
        fun parse(text: String): Board {
            val lines = text.trimIndent().trim().lines()
            require(lines.size <= HEIGHT) { "A board has $HEIGHT rows, not ${lines.size}" }
            val filled = IntArray(HEIGHT)
            val kinds = ByteArray(HEIGHT * WIDTH)
            lines.forEachIndexed { index, line ->
                require(line.length == WIDTH) { "A row needs $WIDTH characters: '$line'" }
                val row = HEIGHT - lines.size + index
                line.forEachIndexed { col, sign ->
                    if (sign != '.') {
                        filled[row] = filled[row] or (1 shl col)
                        kinds[row * WIDTH + col] = (Kind.valueOf(sign.toString()).ordinal + 1).toByte()
                    }
                }
            }
            return Board(filled, kinds)
        }
    }
}
