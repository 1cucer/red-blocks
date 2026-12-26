# Red Blocks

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

## How it is built

- `game` holds the rules in plain Kotlin. It has no screen and no clock, so every rule can be tested.
- `app` holds the shared screens.
- `androidApp` and `iosApp` are thin shells that open the shared screen.

The title font is Italiana, under the [SIL Open Font License](licenses/Italiana-OFL.txt).
