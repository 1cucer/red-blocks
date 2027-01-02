# Red Blocks, explained

For anyone who wants to understand this project without reading the code first: leaders, recruiters, interviewers, and people who have never programmed. Five minutes.

## In one minute

Red Blocks is a falling blocks game. Pieces drop, full rows disappear, and it gets faster. Anyone can learn it in seconds, so it is a good place to see how software is built.

It runs on Android phones, iPhones, computers and in the browser. It was not written four times. It was written once, and about 9 of every 10 lines of its code are the same everywhere.

It is a free game. It has no users to report, earns no money and collects no data. It is here to show how the work is done.

## For leaders: what this way of building changes

| Question | Answer in this project |
| :-- | :-- |
| What does a second platform cost? | A thin shell. Each one is between 19 and 31 lines of code. The shared part is about 740. |
| What happens when a rule changes? | It changes in one place, and every platform gets it. Nobody has to keep four versions equal. |
| How do we know that a change broke nothing? | 53 automatic tests play the game: the rules, the keyboard, a finger on the screen, and the picture itself. |
| What does the player give up? | Nothing personal. The best score stays on the device. |
| What is the price of sharing? | The project depends on Kotlin and Compose Multiplatform. Features that only one platform has still need their own code. |

## For engineers: the decisions, and what they cost

| Decision | Why | What it costs |
| :-- | :-- | :-- |
| The rules know no screen and no clock ([`Game.kt`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Game.kt)) | Time is handed in as a number, so a test can play an hour in an instant and always get the same result | The screen has to run the clock itself ([`App.kt`](../app/src/commonMain/kotlin/com/cucer/redblocks/App.kt)) |
| The state never changes, each move makes a new one | The screen can never show half a move, and two moments can be compared | A little memory for each move |
| A row of the board is one number ([`Board.kt`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Board.kt)) | "Does this piece fit?" compares a few numbers and allocates nothing | The code is harder to read, so a plain second version in the tests checks it |
| The platform part is one small interface ([`ScoreStore.kt`](../app/src/commonMain/kotlin/com/cucer/redblocks/ScoreStore.kt)) | Saving a number is the only thing the platforms do differently | Four short implementations |
| No framework for the structure of the app | One screen and one state do not need one | A larger app would |

## How it is tested

- **The fast version against the obvious one.** The board is fast because it packs its rows into numbers. The tests keep a second board, written in the plainest way, and ask both the same questions for every piece, turn and place.
- **Rules as sentences.** Each test is named after what must be true, such as `movingOnTheGroundCannotStallForever`.
- **A finger and a keyboard.** Taps, drags, flicks and long presses are played on the real screen.
- **The picture.** The screens are drawn without a window, and one test proves that a move really changes the picture.

Speed is measured and not tested, because a time limit in a test fails on a busy computer and says nothing about the code. Run `./gradlew :game:benchmark`.

## What is missing

- A blind player can press every button, but is not told what happens on the board.
- A running game is lost when the phone closes the app in the background. Only the best score stays.
- It is in no app store.

## Questions worth asking in an interview

1. **Why is there a second, slow board in the tests?** A trick that makes code fast is only worth it if the answers stay right. Start at [`BoardTest.kt`](../game/src/commonTest/kotlin/com/cucer/redblocks/game/BoardTest.kt).
2. **How can a player be stopped from keeping a piece alive for ever?** By counting moves on the ground, and by renewing the delay only when the piece reaches a new low. See `moveTo` and `fall` in [`Game.kt`](../game/src/commonMain/kotlin/com/cucer/redblocks/game/Game.kt).
3. **What happens when the phone sleeps for a minute?** The clock counts at most a tenth of a second for one frame, so the piece does not fall through the gap. See [`App.kt`](../app/src/commonMain/kotlin/com/cucer/redblocks/App.kt).
4. **When would you not build an app this way?** When it lives from features of one platform, or when a team already has two good native apps.

Every part of the code, explained first very simply and then for seniors: [the architecture](ARCHITECTURE.md).
