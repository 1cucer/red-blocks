package com.cucer.redblocks.game

import kotlin.test.*

class GameTest {
    private fun gameWith(kind: Kind, board: Board = Board()): Game =
        (0L..500L).firstNotNullOf { seed -> Game(seed, board).takeIf { it.state.piece.kind == kind } }

    @Test fun everyTurnKeepsFourCellsInsideTheBox() {
        for (kind in Kind.entries) for (turn in 0..3) {
            val cells = kind.cells(turn)
            assertEquals(4, cells.toSet().size)
            assertTrue(cells.all { it.row in 0 until kind.box && it.col in 0 until kind.box })
        }
    }

    @Test fun piecesComeInSetsOfSeven() {
        val game = Game(seed = 7)
        val seen = mutableListOf(game.state.piece.kind)
        seen += game.state.next
        // Hold draws one new piece without touching the board.
        game.hold()
        seen += game.state.next.last()
        assertEquals(5, seen.toSet().size)
    }

    @Test fun sameSeedSameGame() {
        val a = Game(seed = 42); val b = Game(seed = 42)
        repeat(8) { a.hardDrop(); b.hardDrop() }
        assertEquals(a.state.piece, b.state.piece)
        assertEquals(a.state.score, b.state.score)
    }

    @Test fun wallsStopThePiece() {
        val game = Game(seed = 1)
        repeat(20) { game.left() }
        assertEquals(0, game.state.piece.cells.minOf { it.col })
        repeat(20) { game.right() }
        assertEquals(Board.WIDTH - 1, game.state.piece.cells.maxOf { it.col })
    }

    @Test fun uprightLongPieceTurnsAwayFromTheWall() {
        val game = gameWith(Kind.I)
        game.softDrop(); game.softDrop()
        game.turn()
        repeat(20) { game.left() }
        assertEquals(setOf(0), game.state.piece.cells.map { it.col }.toSet())
        game.turn()
        assertEquals(listOf(0, 1, 2, 3), game.state.piece.cells.map { it.col }.sorted())
    }

    @Test fun turningThereAndBackReturnsToTheSamePlace() {
        for (kind in Kind.entries) {
            val game = gameWith(kind)
            repeat(5) { game.softDrop() }
            val before = game.state.piece
            repeat(3) { game.turn() }
            repeat(3) { game.turn(clockwise = false) }
            assertEquals(before, game.state.piece, kind.name)
        }
    }

    @Test fun fourRowsAtOnce() {
        val well = Board.parse(List(4) { "TTTTTTTTT." }.joinToString("\n"))
        val game = gameWith(Kind.I, well)
        game.softDrop(); game.softDrop()
        game.turn()
        repeat(9) { game.right() }
        val before = game.state
        val rows = before.ghost.row - before.piece.row
        game.hardDrop()
        assertEquals(4, game.state.lines)
        assertEquals(before.score + 2 * rows + 800, game.state.score)
        for (col in 0 until Board.WIDTH) assertNull(game.state.board[Board.HEIGHT - 1, col])
    }

    @Test fun rowsAboveAClearedRowMoveDown() {
        val board = Board.parse("S.........\nTTTTTTTTTT").clearFullRows()
        assertEquals(Kind.S, board[Board.HEIGHT - 1, 0])
        assertNull(board[Board.HEIGHT - 2, 0])
    }

    @Test fun holdWorksOncePerPiece() {
        val game = Game(seed = 3)
        val first = game.state.piece.kind
        game.hold()
        val second = game.state.piece.kind
        assertEquals(first, game.state.held)
        game.hold()
        assertEquals(second, game.state.piece.kind)
        game.hardDrop()
        game.hold()
        assertEquals(first, game.state.piece.kind)
    }

    @Test fun pieceFallsWithTimeAndSettlesAfterTheDelay() {
        val game = Game(seed = 5)
        val start = game.state.piece.row
        game.tick(Game.fallInterval(1))
        assertEquals(start + 1, game.state.piece.row)
        repeat(30) { game.tick(Game.fallInterval(1)) }
        assertTrue((0 until Board.WIDTH).any { game.state.board[Board.HEIGHT - 1, it] != null })
    }

    @Test fun movingOnTheGroundCannotStallForever() {
        val game = gameWith(Kind.T)
        while (game.state.ghost != game.state.piece) game.softDrop()
        var time = 0
        while (game.state.board[Board.HEIGHT - 1, 4] == null && time < 60_000) {
            game.left(); game.right(); game.tick(100); time += 100
        }
        assertTrue(time < 5_000, "still loose after $time ms")
    }

    @Test fun spinningOnTheGroundCannotStallForever() {
        // A turn can lift a piece off the floor. The short fall back must not buy a new delay each time.
        for (kind in Kind.entries) {
            val game = gameWith(kind)
            while (game.state.ghost != game.state.piece) game.softDrop()
            val next = game.state.next
            var time = 0
            while (game.state.next == next && time < 60_000) {
                game.turn(); game.softDrop(); game.softDrop(); game.tick(50); time += 50
            }
            assertTrue(time < 30_000, "$kind still loose after $time ms")
        }
    }

    @Test fun droppingToALowerRowGivesTheFullDelayAgain() {
        // The piece rests on a ledge, then slides off it: the lower floor is a new landing.
        val game = gameWith(Kind.O, Board.parse("TTTTTT....\nTTTTTT...."))
        while (game.state.ghost != game.state.piece) game.softDrop()
        game.tick(Game.LOCK_DELAY - 1)
        repeat(2) { game.right() }
        game.softDrop(); game.softDrop()
        val next = game.state.next
        game.tick(Game.LOCK_DELAY - 1)
        assertEquals(next, game.state.next, "settled too early")
        game.tick(1)
        assertNotEquals(next, game.state.next, "did not settle in time")
    }

    @Test fun everySevenPiecesHoldAllSevenKinds() {
        // Holding is off, so the kinds come out exactly in the order they were drawn.
        for (seed in 0L until 50L) {
            var game = Game(seed)
            val drawn = mutableListOf<Kind>()
            while (drawn.size < 14 && game.state.phase == Phase.Playing) {
                drawn += game.state.piece.kind
                // Spread the pieces so the game lasts.
                val aim = (drawn.size * 3) % Board.WIDTH
                repeat(Board.WIDTH) { game.left() }
                repeat(aim) { game.right() }
                game.hardDrop()
            }
            drawn.chunked(7).filter { it.size == 7 }.forEach { assertEquals(7, it.toSet().size, "seed $seed: $drawn") }
            assertTrue(drawn.size >= 7)
        }
    }

    @Test fun theGhostIsWhereTheDropLands() {
        for (seed in 0L until 30L) {
            val game = Game(seed)
            repeat(seed.toInt() % 5) { game.right() }
            val ghost = game.state.ghost
            game.hardDrop()
            for (cell in ghost.cells) assertEquals(ghost.kind, game.state.board[cell.row, cell.col])
        }
    }

    @Test fun lineScoresGrowWithTheLevel() {
        // Ten lines, one at a time, reach level 2. The next line is worth twice as much.
        val oneShort = Board.parse("TTTTTT....")
        val first = gameWith(Kind.I, oneShort)
        repeat(9) { first.right() }
        val before = first.state
        first.hardDrop()
        val rows = Board.HEIGHT - 1 - before.piece.cells.first().row
        assertEquals(1, first.state.lines)
        assertEquals(100 + 2 * rows, first.state.score)
        assertEquals(1, GameState(Board(), Piece.spawn(Kind.I), emptyList(), lines = 9).level)
        assertEquals(2, GameState(Board(), Piece.spawn(Kind.I), emptyList(), lines = 10).level)
    }

    @Test fun nothingMovesAfterTheEnd() {
        val game = Game(seed = 11)
        repeat(60) { game.hardDrop() }
        val end = game.state
        game.left(); game.right(); game.turn(); game.softDrop(); game.hardDrop(); game.hold(); game.tick(5_000)
        game.togglePause()
        assertEquals(end, game.state)
    }

    @Test fun pauseStopsEverything() {
        val game = Game(seed = 9)
        game.togglePause()
        val before = game.state
        game.tick(10_000); game.left(); game.turn(); game.hardDrop(); game.hold()
        assertEquals(before, game.state)
        game.togglePause()
        assertEquals(Phase.Playing, game.state.phase)
    }

    @Test fun stackingToTheTopEndsTheGame() {
        val game = Game(seed = 11)
        repeat(60) { game.hardDrop() }
        assertEquals(Phase.Over, game.state.phase)
    }

    @Test fun speedNeverDropsWithLevel() {
        val speeds = (1..30).map(Game::fallInterval)
        assertEquals(speeds.sortedDescending(), speeds)
        assertTrue(speeds.all { it > 0 })
    }
}
