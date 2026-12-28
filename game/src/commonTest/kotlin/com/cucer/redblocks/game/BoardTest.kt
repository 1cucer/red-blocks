package com.cucer.redblocks.game

import kotlin.random.Random
import kotlin.test.*

/**
 * The board packs its rows into numbers to be fast. These tests hold it against
 * [PlainBoard], the slow and obvious version, and expect the same answers.
 */
class BoardTest {
    /** A board as anyone would first write it: a grid of cells and no tricks. */
    private class PlainBoard(val rows: List<List<Kind?>> = List(Board.HEIGHT) { List(Board.WIDTH) { null } }) {
        fun fits(piece: Piece) = piece.cells.all { (row, col) ->
            row in 0 until Board.HEIGHT && col in 0 until Board.WIDTH && rows[row][col] == null
        }

        fun place(piece: Piece) = PlainBoard(rows.mapIndexed { row, line ->
            line.mapIndexed { col, old -> if (Cell(row, col) in piece.cells) piece.kind else old }
        })

        fun fullRows() = rows.indices.filter { row -> rows[row].all { it != null } }

        fun clearFullRows(): PlainBoard {
            val kept = rows.filter { line -> line.any { it == null } }
            return PlainBoard(List(Board.HEIGHT - kept.size) { List(Board.WIDTH) { null } } + kept)
        }
    }

    private fun assertSame(plain: PlainBoard, board: Board) {
        for (row in 0 until Board.HEIGHT) for (col in 0 until Board.WIDTH) {
            assertEquals(plain.rows[row][col], board[row, col], "row $row, column $col of\n$board")
        }
    }

    /** Every kind, turn and place, including the ones that hang over an edge. */
    private fun everyPiece() = sequence {
        for (kind in Kind.entries) for (turn in 0..3) for (row in -5..Board.HEIGHT + 1) for (col in -5..Board.WIDTH + 1) {
            yield(Piece(kind, row, col, turn))
        }
    }

    @Test fun agreesWithThePlainBoardOnEveryPlaceWhileItFills() {
        val random = Random(2026)
        repeat(12) {
            var plain = PlainBoard()
            var board = Board()
            // Low, random placements fill rows often, so clearing is tested too.
            repeat(40) {
                val fitting = everyPiece().filter(plain::fits).toList()
                val lowest = fitting.maxOf { piece -> piece.cells.minOf { it.row } }
                val piece = fitting.filter { p -> p.cells.minOf { it.row } >= lowest - 1 }.random(random)
                plain = plain.place(piece)
                board = board.place(piece)
                assertEquals(plain.fullRows(), board.fullRows())
                plain = plain.clearFullRows()
                board = board.clearFullRows()
                assertSame(plain, board)
            }
            for (piece in everyPiece()) assertEquals(plain.fits(piece), board.fits(piece), "$piece on\n$board")
        }
    }

    @Test fun nothingFitsFarOutside() {
        // Shifting a number by 32 or more wraps around, so distant columns are a trap for packed rows.
        for (kind in Kind.entries) for (col in listOf(-1_000, -64, -33, -32, -31, 31, 32, 33, 64, 1_000)) {
            assertFalse(Board().fits(Piece(kind, 5, col)), "$kind at column $col")
        }
    }

    @Test fun aPieceThatDoesNotFitCannotBePlaced() {
        val board = Board().place(Piece(Kind.O, 20, 0))
        assertFailsWith<IllegalArgumentException> { board.place(Piece(Kind.O, 20, 1)) }
        assertFailsWith<IllegalArgumentException> { board.place(Piece(Kind.O, 21, 5)) }
    }

    @Test fun placingLeavesTheOldBoardAlone() {
        val before = Board()
        before.place(Piece(Kind.T, 10, 3))
        assertEquals(Board(), before)
    }

    @Test fun separateFullRowsAreTakenOutTogether() {
        val board = Board.parse(
            """
            S.........
            TTTTTTTTTT
            .Z........
            LLLLLLLLLL
            """,
        )
        assertEquals(listOf(Board.HEIGHT - 3, Board.HEIGHT - 1), board.fullRows())
        assertEquals(Board.parse("S.........\n.Z........"), board.clearFullRows())
    }

    @Test fun textThereAndBack() {
        val board = Board.parse("IJLOSTZ...\n...ZTSOLJI")
        assertEquals(board, Board.parse(board.toString()))
        assertEquals(board.hashCode(), Board.parse(board.toString()).hashCode())
        assertNotEquals(Board(), board)
    }

    @Test fun badTextIsRefused() {
        assertFailsWith<IllegalArgumentException> { Board.parse("TTT") }
        assertFailsWith<IllegalArgumentException> { Board.parse("TTTTTTTTTQ") }
        assertFailsWith<IllegalArgumentException> { Board.parse(List(23) { ".........." }.joinToString("\n")) }
    }
}
