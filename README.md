# MTG Launcher

An offline life counter for Magic: The Gathering that turns an old Android tablet into a
dedicated game-night device. The app replaces the home screen: turn on the tablet, lay it on
the table, play.

Runs on Android 6.0 and up (tested on 6.0.1; targets Android 14, so recent versions accept it):
no network, no permissions, no ads.

Free to use. Built mainly for a 4:3 landscape tablet (8", 2048x1536): on screens with other
proportions, such as phones or 16:9 tablets, some layouts may look off.

<img src="docs/mascot.svg" alt="Arcanoide, the app's mascot" width="96">

Meet **arcanoide**, the Android robot under a wizard hat: app icon and mascot.

## Screenshots

| New game | Table (4 players) |
|---|---|
| ![New game: players and starting life](docs/screenshots/setup.png) | ![Four tiles facing their players, with a running -7 delta](docs/screenshots/table.png) |
| **Menu** | **Player screen** |
| ![Menu: game, dice and system actions](docs/screenshots/menu.png) | ![Commander damage from each opponent and extra counters](docs/screenshots/player.png) |

## Design

Flat and type-first, inspired by Microsoft's **Metro** design language (the Windows Phone look):
Roboto Light for big numbers and titles, lowercase labels, no shadows or gradients, line icons.
Player colors come from [Color Hunt](https://colorhunt.co)'s most liked palettes. Rules and tokens:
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
- Round menu button where the tiles meet: new game, restart, dice, Android settings, exit to
  launcher, reset all
- Survives restarts, screen stays on during play

## What's new in 1.0.1

- **Menu and player screen** more opaque: the table no longer shows through
- **Wallpaper** to match the app (see below)

## What's new in 1.0.0

- **Arcanoide**: new app icon, and a mascot on the new game screen, the menu and the player screen
  (in the player's own color)
- **Colors**: 18 livelier presets
  and a "custom" strip of 48 hues on the player screen
- **Mini map**: drawn on black like the table, so a color like the tile's stays apart
- **Reset all**: clears names, colors, the game and the setup choices, after a confirm dialog
- **Exit to launcher** opens any other home app
- **Kill** shows only on the player screen's game tab
- **Version** shown in the menu
- Installs on recent Android (target SDK 34)

## Download

Get `mtg-launcher-<version>.apk` from the [latest release](https://github.com/BlazeRed/mtg-launcher/releases/latest),
then follow "Install on another device" below. No need to build.

## Build

```sh
./build.sh install
```

Needs JDK 17 and the Android SDK. Gradle is not required.

## Install on another device

`./build.sh` writes `build/mtg-launcher-<version>.apk`. Install it with `adb install -r`, or copy it to the
device and open it (allow installs from unknown sources first). The first time you press Home,
Android asks which launcher to use: pick MTG Launcher for kiosk mode, or your usual one to keep it
as a normal app.

Updates must be signed with the same `debug.keystore` that `build.sh` created on first build:
keep a backup of it, or reinstall from scratch (saved names and colors are lost).

## Wallpaper

<img src="docs/wallpaper.png" alt="Wallpaper: arcanoide peeking from the right, mtg launcher, FNM · game night" width="480">

A matching wallpaper (2048x1536) for the lock screen and the fallback launcher:
`docs/wallpaper.png`, rendered from `docs/wallpaper.html`. To set it, copy it to the device and
use Android's "Set as wallpaper" (from a gallery or photo app, or the launcher's wallpaper picker).
