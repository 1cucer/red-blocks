package com.cucer.redblocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.cucer.redblocks.game.Board
import com.cucer.redblocks.game.GameState
import com.cucer.redblocks.game.Kind

/** Height of the doorway around the board, as a share of its width: 20 rows plus the arch. */
const val DOOR_RATIO = 2.32f

/**
 * The board as the player sees it: the doorway, the sun behind it, the settled blocks and the falling piece. Only
 * this view knows colours and pixels. What happened in the game comes in through [state].
 */
@Composable
fun BoardView(state: GameState, modifier: Modifier = Modifier) {
    // Completed rows light up and fade. 1 is full light, 0 is none.
    val flash = remember { Animatable(0f) }
    LaunchedEffect(state.lines) {
        if (state.lines > 0) {
            flash.snapTo(1f)
            flash.animateTo(0f, tween(320))
        }
    }
    // The sun climbs as the level fills up, then a new day starts.
    val progress = (state.lines % GameState.LINES_PER_LEVEL) / GameState.LINES_PER_LEVEL.toFloat()
    val sun by animateFloatAsState(progress, tween(900))

    // Read while drawing, so the outline below is built once for each size and not once for each move.
    val current by rememberUpdatedState(state)
    Spacer(modifier.drawWithCache {
        val door = doorway(size)
        onDrawBehind { drawBoard(current, door, sun, flash.value) }
    })
}

/** Paints one picture, from back to front: door, sun, column lines, landing place, blocks, piece, flash. */
private fun DrawScope.drawBoard(state: GameState, door: Path, sun: Float, flash: Float) {
    // Everything is measured in cells, so the picture is right at every size of screen.
    val cell = size.width / Board.WIDTH
    val top = size.height - cell * Board.VISIBLE
    val shape = state.piece.kind
    drawPath(door, Palette.Door)
    clipPath(door) {
        val radius = size.width * .36f
        drawCircle(
            Palette.Red.copy(alpha = .32f), radius,
            Offset(size.width / 2, size.height * (.72f - .4f * sun)),
        )
        for (col in 1 until Board.WIDTH) {
            drawLine(Palette.Edge.copy(alpha = .22f), Offset(col * cell, top), Offset(col * cell, size.height))
        }
        state.ghost.cells.forEach { ghost(it.row, it.col, cell, top, Palette.of(shape)) }
        for (row in 0 until Board.HEIGHT) for (col in 0 until Board.WIDTH) {
            state.board[row, col]?.let { block(row, col, cell, top, Palette.of(it)) }
        }
        state.piece.cells.forEach { block(it.row, it.col, cell, top, Palette.of(shape)) }
        if (flash > 0f) state.cleared.forEach { row ->
            drawRect(
                Palette.Ink.copy(alpha = flash * .85f),
                Offset(0f, top + (row - Board.HIDDEN) * cell), Size(size.width, cell),
            )
        }
    }
    drawPath(door, Palette.Edge, style = Stroke(cell * .07f))
}

/** A single piece, centred, for the "next" and "hold" boxes. */
@Composable
fun PieceView(kind: Kind?, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    Canvas(modifier) {
        if (kind == null) return@Canvas
        // A piece does not fill its box. Measure what is really there, then centre that.
        val cells = kind.cells(0)
        val rows = cells.maxOf { it.row } + 1
        val firstRow = cells.minOf { it.row }
        val cols = cells.maxOf { it.col } + 1
        val cell = minOf(size.width / 4, size.height / 2)
        val left = (size.width - cols * cell) / 2
        val top = (size.height - (rows - firstRow) * cell) / 2 - firstRow * cell
        val color = Palette.of(kind).copy(alpha = if (dimmed) .35f else 1f)
        cells.forEach { square(Offset(left + it.col * cell, top + it.row * cell), cell, color) }
    }
}

/** The outline of the board: a door with an arch on top. */
private fun doorway(size: Size) = Path().apply {
    // An arch flatter than a half circle, so the top corners of the board stay visible.
    val rise = size.height - size.width / Board.WIDTH * Board.VISIBLE
    moveTo(0f, size.height)
    lineTo(0f, rise)
    arcTo(Rect(0f, 0f, size.width, rise * 2), 180f, 180f, false)
    lineTo(size.width, size.height)
    close()
}

/** One block at its place on the board. The hidden rows are above the picture, so they are subtracted. */
private fun DrawScope.block(row: Int, col: Int, cell: Float, top: Float, color: Color) =
    square(Offset(col * cell, top + (row - Board.HIDDEN) * cell), cell, color)

/** One block with a light upper edge and a dark lower edge, which makes a flat square look solid. */
private fun DrawScope.square(at: Offset, cell: Float, color: Color) {
    val gap = cell * .04f
    val side = cell - 2 * gap
    val corner = CornerRadius(cell * .1f)
    drawRoundRect(color, at + Offset(gap, gap), Size(side, side), corner)
    // Light comes from the upper left, as in the doorway drawings.
    drawRoundRect(Color.White.copy(alpha = .22f * color.alpha), at + Offset(gap, gap), Size(side, side * .14f), corner)
    drawRoundRect(
        Color.Black.copy(alpha = .2f * color.alpha),
        at + Offset(gap, gap + side * .86f), Size(side, side * .14f), corner,
    )
}

/** An outline where the piece would land, so the player can aim. */
private fun DrawScope.ghost(row: Int, col: Int, cell: Float, top: Float, color: Color) {
    val inset = cell * .1f
    drawRoundRect(
        color.copy(alpha = .6f),
        Offset(col * cell + inset, top + (row - Board.HIDDEN) * cell + inset),
        Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * .1f), Stroke(cell * .06f),
    )
}
