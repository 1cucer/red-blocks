package com.cucer.redblocks

import androidx.compose.ui.graphics.Color
import com.cucer.redblocks.game.Kind

/** Every colour of the game, in one place. */
object Palette {
    /** The one red of the house. */
    val Red = Color(0xFFE00000)
    /** Behind everything. */
    val Ground = Color(0xFF1A110E)
    /** Buttons that are not the main one. */
    val Floor = Color(0xFF241712)
    /** The inside of the board. */
    val Door = Color(0xFF2B1C16)
    /** Outlines and column lines. */
    val Edge = Color(0xFF5A3E33)
    /** Figures and titles. */
    val Ink = Color(0xFFF6EEE8)
    /** Small headings and help. */
    val Muted = Color(0xFFCDB9AE)

    /** One red, seven strengths. Neighbours differ in lightness, so shape is never the only clue. */
    fun of(kind: Kind): Color = when (kind) {
        Kind.I -> Color(0xFFFFE3DC)
        Kind.O -> Color(0xFFFFAFA2)
        Kind.T -> Red
        Kind.S -> Color(0xFFFF7468)
        Kind.Z -> Color(0xFFA80000)
        Kind.J -> Color(0xFF7C0000)
        Kind.L -> Color(0xFFFF4A42)
    }
}
