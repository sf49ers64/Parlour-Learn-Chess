# Parlour - Learn Chess

An interactive chess-learning app for Android and the web, set on a warm walnut-and-maple parlour study table with **Prof Barnaby** as your sole instructor.

Android app requires Android 7.0 or later.

---

## Learning Path

Ten ordered, interactive lessons take learners from the fundamentals of the board to tactics and beginner endgames. Each lesson combines clear explanations, step-through board demonstrations, live chessboard exercises validated by the built-in full-rules `ChessEngine`, and a short knowledge check.

| Stage | Lesson | Topics |
|-------|--------|--------|
| **Foundations** | 1. The Board, Coordinates & Objective | 8×8 layout, light square on h1, files a–h, ranks 1–8, starting position, and checkmate |
| **The Pieces** | 2. Pawns & the King | Single/double pawn steps, diagonal captures, and safe King movement |
| **The Pieces** | 3. Rooks, Bishops & the Queen | Ranks, files, diagonals, and long-range sliding captures |
| **The Pieces** | 4. The Knight | L-shaped jumps and leaping over intervening pieces |
| **Core & Special Rules** | 5. Check, Checkmate & Stalemate | Move/Block/Capture escapes, delivering checkmate, and avoiding stalemate draws |
| **Core & Special Rules** | 6. Castling & King Safety | Kingside/queenside castling conditions and King safety |
| **Core & Special Rules** | 7. En Passant & Pawn Promotion | Capturing en passant on the immediate next turn and promoting on the 8th rank |
| **Opening & Tactics** | 8. Basic Opening Principles | Center control, rapid minor-piece development, and early castling |
| **Opening & Tactics** | 9. Tactics: Forks, Pins & Discovered Attacks | Double attacks, absolute pins, and discovered checks |
| **Endgame Fundamentals** | 10. Beginner Endgame Fundamentals | Active King, key squares, opposition, and mating cleanly without stalemate |

## Features

- **Guided by Prof Barnaby.** Prof Barnaby leads every lesson, reacts to legal and illegal exercise moves, offers hints, and sits across the Practice Table.
- **Full-rules interactive chessboard.** Legal move validation, check alerts, castling, en passant, pawn promotion chooser, stalemate, insufficient material, threefold repetition, and fifty-move rule detection.
- **Progress tracking.** See completed lessons, what comes next, and revisit or restart any lesson anytime. Progress persists locally via Android DataStore and browser `localStorage`.
- **Practice Table.** Play full practice chess games against Prof Barnaby (Novice, Club, or Master) or Pass & Play, with undo, hints, and draw offers.
- **Chess Rulebook & Table Customization.** Quick piece-value reference, four baize table finishes (Emerald Baize, Crimson Velvet, Admiralty Navy, Walnut Study), Evening Parlour lighting, board coordinates, haptics, and original soundtrack controls.
- **No ads, no account, no internet needed.**

## Building from source

Built with Kotlin and Compose Multiplatform (`:composeApp` shared module targeting Android and Kotlin/Wasm, plus the `:app` Android shell). You'll need JDK 21 and the Android SDK (platform 37).

### Android

```sh
./gradlew :app:assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`.

### Tests

```sh
./gradlew :app:testDebugUnitTest
```

### Web (Browser / WebAssembly)

```sh
./gradlew :composeApp:wasmJsBrowserDistribution
```

The static web app lands in `composeApp/build/dist/wasmJs/productionExecutable/`.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
