package com.cucer.redblocks

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.Phase

/** Holds the running game and republishes its state to the screen after every move. */
class Session(private val newGame: () -> Game = { Game() }) {
    private var game = newGame()
    var state by mutableStateOf(game.state)
        private set
    var best by mutableStateOf(0)
        private set

    fun play(move: Game.() -> Unit) {
        game.move()
        state = game.state
        if (state.score > best) best = state.score
    }

    fun restart() {
        game = newGame()
        state = game.state
    }
}

@Composable
fun App(session: Session = remember { Session() }) {
    val focus = remember { FocusRequester() }
    val window = LocalWindowInfo.current

    LaunchedEffect(session) {
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            // A long gap means the app was asleep: do not let the piece drop through it.
            val passed = (now - last).coerceAtMost(100)
            last = now
            session.play { tick(passed) }
        }
    }
    // The button of a closed notice takes the keyboard focus away with it.
    LaunchedEffect(session.state.phase) { focus.requestFocus() }
    LaunchedEffect(window) {
        var wasFocused = false
        snapshotFlow { window.isWindowFocused }.collect { focused ->
            if (wasFocused && !focused && session.state.phase == Phase.Playing) session.play { togglePause() }
            wasFocused = focused
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Palette.Ground)
            .focusRequester(focus)
            .onPreviewKeyEvent { session.onKey(it) }
            .focusable()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        if (maxWidth > 640.dp && maxWidth > maxHeight * .8f) WideLayout(session) else TallLayout(session)
    }
}

private fun Session.onKey(event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (state.phase == Phase.Over) {
        if (event.key != Key.Enter) return false
        restart()
        return true
    }
    when (event.key) {
        Key.DirectionLeft, Key.A -> play { left() }
        Key.DirectionRight, Key.D -> play { right() }
        Key.DirectionDown, Key.S -> play { softDrop() }
        Key.DirectionUp, Key.X, Key.W -> play { turn() }
        Key.Z -> play { turn(clockwise = false) }
        Key.Spacebar -> play { hardDrop() }
        Key.C -> play { hold() }
        Key.P, Key.Escape -> play { togglePause() }
        else -> return false
    }
    return true
}
