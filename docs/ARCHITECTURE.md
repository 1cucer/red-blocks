# How Red Blocks is built

Every part is explained twice. First so simply that nobody needs to have programmed before, and right below it for engineers who want the reasons, the costs and the limits. [The briefing](BRIEFING.md) has the short version.

```mermaid
flowchart TD
    shells["Android · iPhone · computer · browser<br>thin shells"] --> app
    app["app<br>screens, clock, keyboard, best score"] --> game
    game["game<br>the rules, without screen or clock"]
```

The arrows point one way only. The rules do not know that screens exist.

## 1. The board

**Simply:** think of ten light switches in a row, each on or off. That is one row of the board. To see whether a piece fits, the computer lays its switches over those of the board. If two are on at the same place, there is no room.

**For seniors:** [`Board`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Board.kt) keeps an `IntArray` with one bit for each column, and a `ByteArray` with the colours, which only drawing reads. `fits` looks at no more than four rows, each with a shift and an AND, and allocates nothing. The two walls need care: a piece's box may hang over the edge as long as its filled cells do not, so bits that a shift would lose are checked first. `filled` can always be derived from `kinds`, and therefore `equals` compares only `kinds`. The cost is code that is harder to read. [`BoardTest`](../game/src/commonTest/kotlin/com/cucer/redblocks/game/BoardTest.kt) pays for it with a second, plain board that must give the same answer for every piece, turn and place.

## 2. The pieces

**Simply:** each of the seven pieces is described once. The other three ways it can lie are worked out by turning it, so nobody can make a mistake in one of them.

**For seniors:** [`Kind`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Piece.kt) builds its four turns and their bit rows when the program starts, and they are only looked up afterwards. When a turned piece does not fit, [`Kicks`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Kicks.kt) gives five places to try. Turning back uses the same table with the signs reversed, so there is no second table to keep in step.

## 3. The rules

**Simply:** the game is like a board game with a strict referee. You ask for a move, the referee says yes or no, and then shows you a fresh photograph of the board. Nobody can change a photograph.

**For seniors:** [`Game`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Game.kt) changes inside and gives out an immutable `GameState`. Time comes in through `tick(millis)`, and chance through a seed, so each game can be repeated exactly. Three rules are less obvious than they look:

- **Nobody can stall for ever.** A move on the ground renews the delay of 500 ms, but only 15 times for each piece. Falling renews it only when the piece reaches a new lowest row, because a turn can lift a piece and let it fall again.
- **Slow frames lose no time.** `tick` falls as many rows as the time is worth and keeps the rest.
- **No piece stays away for long.** Pieces come in shuffled sets of seven.

## 4. The running game and the screen

**Simply:** the screen is a painter. After each move it gets a new photograph and paints it. It never decides anything.

**For seniors:** [`Session`](../app/src/commonMain/kotlin/com/cucer/redblocks/Session.kt) is the only place where a move meets the screen. `play { … }` makes the move, publishes the state to Compose and saves a new best score at once, because a phone may close an app without a word. [`App`](../app/src/commonMain/kotlin/com/cucer/redblocks/App.kt) owns the clock: one tick for each frame, and never more than 100 ms, so a phone that slept does not drop a piece through the gap. [`BoardView`](../app/src/commonMain/kotlin/com/cucer/redblocks/BoardView.kt) reads the state while it draws. A move therefore repaints the board without building the outline again.

## 5. Keys and fingers

**Simply:** holding an arrow keeps the piece moving. Holding the space bar drops only one piece. Otherwise one long press would throw away all the next ones.

**For seniors:** [`Keyboard`](../app/src/commonMain/kotlin/com/cucer/redblocks/Keyboard.kt) remembers which keys are down and tells a first press from a repeat. A window that loses the focus never hears the release, so the set is emptied then, and the game pauses. Touch is in [`Layouts.kt`](../app/src/commonMain/kotlin/com/cucer/redblocks/Layouts.kt), and a simulated finger plays it in [`TouchTest`](../app/src/jvmTest/kotlin/com/cucer/redblocks/TouchTest.kt).

## 6. Four platforms

**Simply:** the game is one machine. Each platform only builds a door to it and has a drawer for the best score.

**For seniors:** what differs is one `expect` function that gives a [`ScoreStore`](../app/src/commonMain/kotlin/com/cucer/redblocks/ScoreStore.kt), and the way in. On Android, the manifest says that the app handles a change of size, text size, language or direction itself. Without that line, Android starts the screen again and the running game is gone. What it does not cover: when Android closes an app in the background for memory, the game is lost and only the best score stays.

## 7. Checks after every change

**Simply:** a robot builds the game for every platform and plays it, before anybody is allowed to say "done".

**For seniors:** [`check.yml`](../.github/workflows/check.yml) runs four jobs side by side: tests, web, Android as it is released (shrunk by R8), and the whole iPhone app with its Swift shell on a Mac. No job signs or publishes anything.

## Where I would go next

1. Tell a blind player what happens on the board ([issue 5](https://github.com/houseofcucer/red-blocks/issues/5)).
2. Keep a running game when the phone closes the app. `GameState` is a plain value, but the queue and the timers of `Game` would have to be saved with it.
