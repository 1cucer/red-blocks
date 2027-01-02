package com.cucer.redblocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cucer.redblocks.game.Board
import com.cucer.redblocks.game.Game
import com.cucer.redblocks.game.Phase
import com.cucer.redblocks.resources.Res
import com.cucer.redblocks.resources.italiana
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.Font
import kotlin.math.abs

/** For computers and tablets: the board in the middle, help on the left, figures on the right. */
@Composable
fun WideLayout(session: Session) {
    Row(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
    ) {
        Column(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
                Title("RED\nBLOCKS", 46.sp)
                Slot("Hold") { PieceView(session.state.held, Modifier.size(96.dp, 48.dp), !session.state.canHold) }
            }
            Label("Arrows move and turn\nSpace drops\nC holds\nP pauses")
        }
        Playfield(session, Modifier.fillMaxHeight())
        Column(Modifier.width(150.dp).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Slot("Next") {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    session.state.next.forEach { PieceView(it, Modifier.size(96.dp, 48.dp)) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Figure("Score", session.state.score, 40.sp)
                Figure("Best", session.best)
                Figure("Lines", session.state.lines)
                Figure("Level", session.state.level)
            }
        }
    }
}

/** For phones: figures on top, the board, and large buttons where the thumbs are. */
@Composable
fun TallLayout(session: Session) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
            Figure("Score", session.state.score)
            Figure("Level", session.state.level)
            Slot("Hold") { PieceView(session.state.held, Modifier.size(56.dp, 28.dp), !session.state.canHold) }
            Slot("Next") { PieceView(session.state.next.first(), Modifier.size(56.dp, 28.dp)) }
            PressButton("II", Modifier.width(48.dp).semantics { contentDescription = "Pause" }) {
                session.play { togglePause() }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Playfield(session, Modifier.fillMaxHeight()) }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            val key = Modifier.weight(1f)
            HoldButton("‹", "Move left", key) { session.play { left() } }
            HoldButton("›", "Move right", key) { session.play { right() } }
            PressButton("Turn", Modifier.weight(1.3f)) { session.play { turn() } }
            PressButton("Hold", Modifier.weight(1.3f)) { session.play { hold() } }
            PressButton("Drop", Modifier.weight(1.3f), filled = true) { session.play { hardDrop() } }
        }
    }
}

/** Milliseconds a finger may rest before it lifts and still count as a flick. */
private const val FLICK_PAUSE = 100L

/** The board with its touch gestures: drag to move, tap to turn, flick down to drop. */
@Composable
private fun Playfield(session: Session, modifier: Modifier) {
    Box(modifier.aspectRatio(1 / DOOR_RATIO, matchHeightConstraintsFirst = true), contentAlignment = Alignment.Center) {
        BoardView(
            session.state,
            Modifier.fillMaxSize().semantics { contentDescription = "Board" }.pointerInput(session) {
                // One column of the board. The piece follows the finger, column by column.
                val step = size.width / Board.WIDTH.toFloat()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var x = 0f
                    var y = 0f
                    var moved = false
                    var lastTime = down.uptimeMillis
                    var speed = 0f
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            // A finger that rested before it lifted has changed its mind: that is no flick.
                            if (change.uptimeMillis - lastTime > FLICK_PAUSE) speed = 0f
                            break
                        }
                        val delta = change.positionChange()
                        x += delta.x
                        y += delta.y
                        speed = delta.y / (change.uptimeMillis - lastTime).coerceAtLeast(1)
                        lastTime = change.uptimeMillis
                        // Use up the distance in whole columns and keep the rest for the next movement.
                        while (abs(x) >= step) {
                            session.play { if (x > 0) right() else left() }
                            x -= if (x > 0) step else -step
                            y = 0f
                            moved = true
                        }
                        while (y >= step) {
                            // A fast flick is left for the end of the gesture.
                            if (speed < step / 12f) session.play { softDrop() }
                            y -= step
                            moved = true
                        }
                        change.consume()
                    }
                    // The finger is up. No movement was a tap, a fast end was a flick.
                    if (!moved) session.play { turn() } else if (speed >= step / 12f) session.play { hardDrop() }
                }
            },
        )
        when (session.state.phase) {
            Phase.Playing -> Unit
            Phase.Paused -> Notice("Paused", "Continue") { session.play { togglePause() } }
            Phase.Over -> Notice("Game over", "Play again") { session.restart() }
        }
    }
}

/** A band over the board with a message and one button: "Paused" or "Game over". */
@Composable
private fun Notice(title: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Ground.copy(alpha = .94f)).padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Title(title, 34.sp)
        PressButton(action, Modifier.width(150.dp), filled = true, onPress = onAction)
    }
}

/** A small heading with something under it, such as the next pieces. */
@Composable
private fun Slot(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label(label)
        content()
    }
}

/** A small heading with a number under it, such as the score. */
@Composable
private fun Figure(label: String, value: Int, size: TextUnit = 26.sp) {
    Column {
        Label(label)
        BasicText(value.toString(), style = TextStyle(Palette.Ink, size))
    }
}

/** Small, quiet text. */
@Composable
private fun Label(text: String) = BasicText(text, style = TextStyle(Palette.Muted, 14.sp, lineHeight = 20.sp))

/** Large text in the typeface of the house. */
@Composable
private fun Title(text: String, size: TextUnit) = BasicText(
    text, style = TextStyle(Palette.Ink, size, fontFamily = FontFamily(Font(Res.font.italiana)), lineHeight = size * 1.1f),
)

private val shape = RoundedCornerShape(8.dp)

/** The look that all buttons share. The one filled with red is the most important one. */
private fun Modifier.key(filled: Boolean) = height(56.dp).clip(shape)
    .background(if (filled) Palette.Red else Palette.Floor)
    .border(1.dp, if (filled) Color.Transparent else Palette.Edge, shape)

/** A button that acts once for each press. */
@Composable
private fun PressButton(text: String, modifier: Modifier, filled: Boolean = false, onPress: () -> Unit) {
    Box(modifier.key(filled).clickable(role = Role.Button, onClick = onPress), Alignment.Center) {
        BasicText(text, style = TextStyle(if (filled) Color.White else Palette.Ink, 16.sp))
    }
}

/** Acts at once, then keeps going while the finger stays down. */
@Composable
private fun HoldButton(sign: String, description: String, modifier: Modifier, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    Box(
        modifier.key(false).semantics {
            contentDescription = description
            role = Role.Button
            // A screen reader does not touch the screen, it asks for one step.
            onClick { step(); true }
        }.pointerInput(Unit) {
            coroutineScope {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    val repeat = launch {
                        step()
                        delay(180)
                        while (true) { step(); delay(45) }
                    }
                    while (awaitPointerEvent().changes.any { it.pressed }) Unit
                    repeat.cancel()
                }
            }
        },
        Alignment.Center,
    ) { BasicText(sign, style = TextStyle(Palette.Ink, 28.sp)) }
}
