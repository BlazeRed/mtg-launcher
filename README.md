# Wizādo

An offline life counter for Magic: The Gathering that turns an old Android tablet into a
dedicated game-night device. The app replaces the home screen: turn on the tablet, lay it on
the table, play.

Runs on Android 6.0 and up (tested on 6.0.1; targets Android 14, so recent versions accept it):
no network, no permissions, no ads.

Free to use. Built mainly for a 4:3 landscape tablet (8", 2048x1536): on screens with other
proportions, such as phones or 16:9 tablets, some layouts may look off.

<img src="assets/images/gamadoshi.svg" alt="Gamadōshi, the app's mascot" width="192">

Meet **gamadōshi**. Special thanks to [@MedaiP90](https://github.com/MedaiP90), who created the mascot.

## Screenshots

| New game | Table (4 players) |
|---|---|
| ![New game: players and starting life](docs/screenshots/setup.png) | ![Four tiles facing their players, with a running -7 delta](docs/screenshots/table.png) |
| **Menu** | **Player screen** |
| ![Menu: game, dice and system actions](docs/screenshots/menu.png) | ![Commander damage from each opponent and extra counters](docs/screenshots/player.png) |
| **Name and color** | |
| ![Player tab: name, colors, mascot in the player's color](docs/screenshots/look.png) | |

## Design

Wizādo has its own look, **Metro block**, built for this app. It starts from Microsoft's Metro
(flat, type-first, the Windows Phone look) and makes it squared and monospace:

- **Blocks only**: no gradients, rounded corners or circles. One shadow, a hard block under the
  selected button.
- **Monospace type**, lowercase labels, `//` before section headers.
- **Hand-drawn line icons** on a 24-unit grid, square caps and miter joins. No emoji, no image
  files.
- **gamadōshi**, the mascot, is the only filled, colored figure.
- **Made for the table**: every tile faces its player, life is centered and readable from across
  the table, no animations (old tablet).

**Make it yours**: each player picks a name and a color, from 18 presets or a custom hue,
darkened as needed so white text stays readable.

The whole system lives in code, with no XML themes: colors, type and spacing are tokens in
[`Ui.kt`](src/it/wizado/Ui.kt), icons in [`Icons.kt`](src/it/wizado/Icons.kt). Full rules:
[`docs/DESIGN.md`](docs/DESIGN.md).

## What it does

- 2 to 6 players, seated around the table, each tile facing its player
- Starting life 20, 30 or 40
- Tap to add or remove life, long press for ±10, tap the middle of the tile to type a new total
- Running delta ("-7") that clears after a few seconds
- Commander damage from every opponent, on a mini map of the table
- Poison, experience, commander tax, monarch, initiative and ascend
- Coin, d4 to d20, random first player
- Player names and colors: 18 presets plus a strip of custom hues, all readable with white text
- Square menu button where the tiles meet: new game, restart, dice, Android settings, exit to
  launcher, reset all
- Survives restarts, screen stays on during play

## Download

Get `wizado-<version>.apk` from the [latest release](https://github.com/BlazeRed/wizado/releases/latest),
then follow "Install on another device" below. No need to build.

## Build

```sh
./build.sh install
```

Needs JDK 17, the Android SDK and the Kotlin compiler 2.5.0 (`KOTLIN_HOME`, default `~/.local/kotlinc`).
Gradle is not required.

## Install on another device

`./build.sh` writes `build/wizado-<version>.apk`. Install it with `adb install -r`, or copy it to the
device and open it (allow installs from unknown sources first). The first time you press Home,
Android asks which launcher to use: pick Wizādo for kiosk mode, or your usual one to keep it
as a normal app.

Updates must be signed with the same `debug.keystore` that `build.sh` created on first build:
keep a backup of it, or reinstall from scratch (saved names and colors are lost).

## Wallpaper

<img src="docs/wallpaper.png" alt="Wallpaper: gamadōshi, wizādo, FNM · game night" width="480">

A matching wallpaper (2048x1536) for the lock screen and the fallback launcher:
`docs/wallpaper.png`, rendered from `docs/wallpaper.html`. To set it, copy it to the device and
use Android's "Set as wallpaper" (from a gallery or photo app, or the launcher's wallpaper picker).
