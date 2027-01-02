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
import com.cucer.redblocks.game.Phase

/**
 * The whole app: it runs the clock, listens to the keyboard and picks the layout that fits the window. Tests pass
 * their own [session], so they can play a game that is known in advance.
 */
@Composable
fun App(scores: ScoreStore = rememberScoreStore(), session: Session = remember(scores) { Session(scores) }) {
    val keyboard = remember(session) { Keyboard(session) }
    val focus = remember { FocusRequester() }
    val window = LocalWindowInfo.current

    // The clock of the game. Once for each frame of the screen, it tells the rules how much time has passed.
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
    // A player who switches to another window comes back to a paused game, not to a lost one.
    LaunchedEffect(window, session) {
        var wasFocused = false
        snapshotFlow { window.isWindowFocused }.collect { focused ->
            if (!focused) keyboard.releaseAll()
            if (wasFocused && !focused && session.state.phase == Phase.Playing) session.play { togglePause() }
            wasFocused = focused
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Palette.Ground)
            .focusRequester(focus)
            .onPreviewKeyEvent { keyboard.onKey(it.key, pressed = it.type == KeyEventType.KeyDown) }
            .focusable()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        // Room on both sides of the board: figures left and right. Otherwise: figures above, buttons below.
        if (maxWidth > 640.dp && maxWidth > maxHeight * .8f) WideLayout(session) else TallLayout(session)
    }
}
