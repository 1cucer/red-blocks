package com.cucer.redblocks

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.cucer.redblocks.game.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaletteTest {
    @Test fun theRedIsTheRedOfTheHouse() = assertEquals(Color(0xFFE00000), Palette.Red)

    /** Shapes must be told apart without seeing the hue, so every strength is a clear step in lightness. */
    @Test fun everyStrengthIsAStepInLightness() {
        val light = Kind.entries.map { Palette.of(it).luminance() }.sorted()
        light.zipWithNext { dark, bright -> assertTrue((bright + .05f) / (dark + .05f) > 1.25f, "$dark and $bright are too close") }
    }

    @Test fun theDarkestPieceStandsOutFromTheBoard() {
        val dark = Kind.entries.minOf { Palette.of(it).luminance() }
        assertTrue((dark + .05f) / (Palette.Ground.luminance() + .05f) > 1.5f)
    }
}
