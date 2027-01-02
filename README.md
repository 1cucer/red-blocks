# Red Blocks

[![Check](https://github.com/houseofcucer/red-blocks/actions/workflows/check.yml/badge.svg)](https://github.com/houseofcucer/red-blocks/actions/workflows/check.yml)

A falling blocks game in one colour. The sun behind the board climbs as you clear lines, and a new day starts with every level.

One Kotlin codebase, built with Compose Multiplatform for Android, iOS, desktop and web.

<img src="docs/desktop.png" alt="The game on desktop: an arched board with red blocks and a dark red sun behind them" width="68%"> <img src="docs/phone.png" alt="The game on a phone, with buttons under the board" width="20%">

## Play

| | Keyboard | Touch |
| :-- | :-- | :-- |
| Move | Left, Right | Drag sideways |
| Turn | Up (Z turns back) | Tap |
| Down | Down | Drag down |
| Drop | Space | Flick down |
| Hold | C | Hold button |
| Pause | P | Pause button |

## Run

| Target | Command |
| :-- | :-- |
| Desktop | `./gradlew :app:run` |
| Web | `./gradlew :app:wasmJsBrowserDevelopmentRun` |
| Android | `./gradlew :androidApp:installDebug` |
| iOS | Open `iosApp/iosApp.xcodeproj` in Xcode and run |
| Tests | `./gradlew :game:jvmTest :app:jvmTest` |
| Speed | `./gradlew :game:benchmark` |

## How it is built

- `game` holds the rules in plain Kotlin. It has no screen and no clock, so every rule can be tested.
- `app` holds the shared screens, the keyboard and the best score, which stays on the device.
- `androidApp` and `iosApp` are thin shells that open the shared screen.

New to code, leading a team or preparing an interview? [The briefing](docs/BRIEFING.md) explains the project in plain words: what it does, what was decided and why, and what is still missing. How each part works, first very simply and then for seniors: [the architecture](docs/ARCHITECTURE.md).

## Fast, and checked

A row of the board is one number with a bit for each filled column, so "does this piece fit?" compares a few numbers and allocates nothing.

| On an M5 Pro Mac | Before | Now |
| :-- | --: | --: |
| One move in a full game | 797 ns | 95 ns |

A trick like this is only worth it if it is right. The tests keep a second board, written in the plainest way, and compare the two for every piece, turn and place while the board fills up.

The touch controls are played too: a simulated finger taps, drags, flicks and changes its mind on the real phone screen, and a screen reader presses the buttons.

The title font is Italiana, under the [SIL Open Font License](licenses/Italiana-OFL.txt).

## The family

Red Blocks comes from the house of [CUCER](https://github.com/thecucer), like [Cucer Bank](https://github.com/thecucer/cucer-bank), a demo that shows what a payment does to your next months ([download](https://github.com/thecucer/cucer-bank/releases/latest)), and [Cucer Intelligence](https://github.com/thecucer/cucer-intelligence).
