package com.cucer.redblocks

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.cucer.redblocks.game.Board
import com.cucer.redblocks.game.Game
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Draws the real screens without a window and leaves the pictures in build/screenshots. */
class ScreenshotTest {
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

    private fun shoot(name: String, width: Int, height: Int, density: Float, setup: Session.() -> Unit = {}) {
        val session = Session { Game(seed = 21, board = stack) }.apply(setup)
        val scene = ImageComposeScene(width, height, Density(density)) { App(session) }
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

    @Test fun desktop() = shoot("desktop", 1920, 1640, 2f) { play { hold() }; play { left() } }
    @Test fun phone() = shoot("phone", 1170, 2532, 3f)
    @Test fun paused() = shoot("paused", 1170, 2532, 3f) { play { togglePause() } }
}
