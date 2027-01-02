package com.cucer.redblocks

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.cucer.redblocks.game.Board
import com.cucer.redblocks.game.Game
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Draws the real screens without a window and leaves the pictures in build/screenshots. */
class ScreenshotTest {
    /** A game in the middle, so the pictures show more than an empty board. */
    private val stack = Board.parse(
        """
        .......T..
        S.....TTT.
        SSJ..LLLII
        ZSJJJLOOI.
        ZZTTT.OOI.
        IZSTLLLJ..
        ISSZZLJJJ.
        """,
    )

    /** Draws one screen at the given size and saves it. An almost empty file means that nothing was drawn. */
    private fun shoot(name: String, width: Int, height: Int, density: Float, setup: Session.() -> Unit = {}) {
        val session = Session { Game(seed = 21, board = stack) }.apply(setup)
        val scene = ImageComposeScene(width, height, Density(density)) { App(session = session) }
        try {
            var image = scene.render(0)
            // Fonts load in the background: give them a few frames.
            for (frame in 1..20) { Thread.sleep(10); image = scene.render(frame * 1_000_000L) }
            val file = File("build/screenshots/$name.png").apply { parentFile.mkdirs() }
            file.writeBytes(image.encodeToData()!!.bytes)
            assertTrue(file.length() > 5_000)
        } finally {
            scene.close()
        }
    }

    /** The board draws from remembered state, so prove that a move really reaches the screen. */
    @Test fun aMoveChangesThePicture() {
        val session = Session { Game(seed = 21, board = stack) }
        val scene = ImageComposeScene(600, 900, Density(1f)) { App(session = session) }
        try {
            fun picture(frame: Int) = scene.render(frame * 1_000_000L).encodeToData()!!.bytes
            for (frame in 0..20) { Thread.sleep(10); picture(frame) }
            val before = picture(21)
            assertContentEquals(before, picture(22), "nothing moved, so nothing should change")
            session.play { left() }
            assertFalse(before.contentEquals(picture(23)), "the piece moved, but the picture did not")
        } finally {
            scene.close()
        }
    }

    /** The three pictures. The first two are shown in the README. */
    @Test fun desktop() = shoot("desktop", 1920, 1640, 2f) { play { hold() }; play { left() } }
    @Test fun phone() = shoot("phone", 1170, 2532, 3f)
    @Test fun paused() = shoot("paused", 1170, 2532, 3f) { play { togglePause() } }
}
