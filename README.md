# MTG Launcher

An offline life counter for Magic: The Gathering that turns an old Android tablet into a
dedicated game-night device. The app replaces the home screen: turn on the tablet, lay it on
the table, play.

Built for Android 6.0 and up: no network, no permissions, no ads.

## What it does

- 2 to 6 players, seated around the table, each tile facing its player
- Starting life 20, 30 or 40
- Tap to add or remove life, long press for ±10
- Running delta ("-7") that clears after a few seconds
- Commander damage and poison counters
- d20, coin flip, random first player
- Hidden menu for new game and settings
- Survives restarts, screen stays on during play

## Build

```sh
./build.sh install
```

Needs JDK 17 and the Android SDK. Gradle is not required.
