# Battleship – LAN & Hot-Seat Naval Combat

A two-player naval strategy game written in **Java** with **libGDX**. Play on one computer (hot-seat) or on two PCs over your local network.

![Battle screen](docs/screenshots/battle.png)

## Features

- **Two game modes.** Hot-seat on one PC, or LAN multiplayer with automatic game discovery.
- **Real Battleship turn rules.** A hit lets you fire again; a miss or a timeout passes the turn.
- **Move clock.** A countdown bar for every shot that turns from green to gold to red, pulses in the last 5 seconds and pauses while your shell is in the air.
- **Hit, miss and sink effects.** Explosions, water splashes, screen shake and sounds. A sunk ship blows up along its whole length and its wreck stays on the board.
- **Keyboard fleet placement** with live feedback for invalid positions.
- **Scoring and leaderboard.** Hits score more the faster you aim and the more accurate you are, and the winner gets a bonus.

## Screenshots

| Main menu | Fleet setup |
|:---:|:---:|
| ![Main menu](docs/screenshots/main-menu.png) | ![Placing the fleet](docs/screenshots/fleet-setup.png) |

| Sinking a ship | Miss splash |
|:---:|:---:|
| ![Explosion when a ship is sunk](docs/screenshots/sink-explosion.png) | ![Splash on a miss](docs/screenshots/miss-splash.png) |

| Hand-over between turns | Game over |
|:---:|:---:|
| ![Pass the computer screen](docs/screenshots/handover.png) | ![Game over screen](docs/screenshots/game-over.png) |

| LAN lobby | Settings |
|:---:|:---:|
| ![LAN lobby](docs/screenshots/lan-lobby.png) | ![Settings](docs/screenshots/settings.png) |

## How to play

### Setup
- The board is a 10×10 grid.
- Each player has 5 ships (17 cells in total): **Battleship 5, Cruiser 4, Destroyer 3, Submarine 3, Patrol Boat 2**.
- Ships can't overlap or leave the board.

### Turns
1. Click a cell on the enemy grid to fire.
2. **Hit:** the cell explodes, is marked, and you fire again with a full clock.
3. **Miss:** the shell splashes, the cell is marked, and the turn passes to your opponent.
4. The first player to sink the whole enemy fleet wins.

### Move clock
- Every shot has a time limit (**Settings → Move Time**: 10s, 30s or 60s).
- The clock pauses while your shell is in the air, and a hit refills it.
- If you run out of time, your turn passes.
- **Hot-seat:** between turns a "pass the computer" screen hides the board. The next player's clock starts only when they press **I'm ready** (or ENTER).

### Controls

| Action | Input |
|---|---|
| Move ship during setup | Arrow keys |
| Rotate ship | `R` |
| Place ship | `ENTER` |
| Fire | Click a cell on the enemy grid |
| Look at your own fleet (LAN) | Hold `TAB` |

## Playing over LAN

1. On both PCs open **Settings**, turn on **Play over LAN**, then go back.
2. **Play** opens the LAN lobby. Enter your name.
3. One player types a game name and presses **Host**.
4. The other player picks the game from the list (the search box filters by game or host name). If your network blocks discovery, type the host's IP under **Or by IP** and press **Join**.
5. Both players place their fleets. The host fires first, and both screens show the clock of the player whose turn it is.
6. Each PC only knows its own ships, so there's no way to peek.

**Firewall:** allow Java through the Windows firewall on *private* networks: UDP port **45454** for discovery and TCP port **45455** for the game.

## Running

Requires a JDK (8 or newer).

```bash
./gradlew lwjgl3:run     # start the desktop game
./gradlew core:test      # run the unit tests
./gradlew lwjgl3:jar     # build a runnable jar in lwjgl3/build/libs
```

On Windows use `gradlew.bat` instead of `./gradlew`.

## Tech & architecture

- **Java 8**, **libGDX 1.12.1** (scene2d UI, actions for animations, AssetManager), **Gradle**, **JUnit 5**.
- **Networking:** plain TCP sockets with a small line-based text protocol (`HELLO`, `READY`, `SHOT r c`, `RESULT r c HIT|MISS [SUNK]`, `PASS`, `LEAVE`), plus UDP broadcast for finding games on the LAN. A background reader thread passes messages to the game thread through a thread-safe queue.
- **Input hardening:** everything that arrives from the network is validated: line length is capped, coordinates are range-checked, and player names go through an allowlist.
- **Testable core:** the game rules (`Fleet`), the move clock (`TurnClock`) and the board geometry are plain Java classes with no rendering code, covered by unit tests.

```
core/src/main/java/si/um/feri/momcilovic/
├── model/    game rules: Fleet, ShipType, TurnClock, PlayerNames
├── net/      LAN connection, protocol and discovery
├── screen/   menus, fleet setup, hot-seat and LAN game screens
├── ui/       board layout, HUD, timer bar, battle effects, palette
├── config/   saved settings
└── assets/   asset descriptors
lwjgl3/       desktop launcher
android/      Android launcher
```
