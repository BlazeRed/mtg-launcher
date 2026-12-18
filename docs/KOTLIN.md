# Kotlin migration plan

Branch: `feature/kotlin`. Goal: same app, written in Kotlin, with `MainActivity` split by screen.

## Rules

- **No visible or behavior change.** Themes and animations come after this plan.
- One step = one commit (made by hand). The app builds, installs and works after every step.
- Conversion (Java → Kotlin, 1:1) and restructuring are **never in the same step**.
- Platform only: no Gradle, AndroidX, Compose or coroutines. The only new runtime library is
  `kotlin-stdlib`, shrunk by R8.
- Unchanged: package and class names, `SharedPreferences` keys, the `GameState.save()` format,
  `debug.keystore`. An update must keep the saved game.
- A step that fails its check is fixed or discarded before the next one starts.

## Check run after every step (gate)

1. `./build.sh` passes (includes `GameStateCheck`).
2. `./build.sh install` over the previous version: the saved game is still there.
3. `test/shots.py compare`: screenshots match the baseline, no crash.
4. The manual checks listed in the step.

## Steps

### K0 — Baseline (no app change) — done

- `test/shots.py`: drives the tablet with `adb shell input` and captures 22 screens (setup, table
  2-6, menu, confirm dialog, dice, keypad, player screen with counters / kill / player tab, rotated
  popups, game restored after a kill). `record` saves to `test/shots/base` (git-ignored), `compare`
  reports the screens that differ and any crash in logcat. About 3 minutes. Dice results are masked.
  **It wipes the app's data on the tablet.** Needs Python 3 with Pillow.
- `test/CHECKLIST.md`: what screenshots cannot see.
- `GameStateCheck`: loads a literal 1.0.1 `save()` string, so saved games survive the conversion.
- Baseline: APK 54 075 bytes, `./build.sh` 4.3 s, cold start (`am start -S -W`, setup screen)
  about 300 ms.

*Test:* `compare` on the same build reports no difference. Full checklist passes.

### K1 — R8 replaces D8 (still all Java) — done

- `build.sh`: R8 (`com.android.tools.r8.R8` in `build-tools/36.1.0/lib/d8.jar`), keep rules from
  `aapt2 link --proguard`, plus `-dontobfuscate` for readable stack traces.

*Test:* gate + full checklist (the shrinker can break things only at runtime).

### K2 — Kotlin in the build, first file: `Seats` — done

- Install `kotlinc` outside the repo (`KOTLIN_HOME`), version fixed and verified by `build.sh`.
- Order: `kotlinc` (reads `.kt` and `.java`) → `javac` (with the Kotlin classes) → R8. The JVM check
  gets the same treatment, with `kotlin-stdlib.jar` on its classpath.
- `Seats` → `object`, with `const` / `@JvmStatic` so that Java callers do not change.

*Test:* gate. `GameStateCheck.java` unchanged and green. Compare size and build time with K0.
**Go/no-go:** if the build or R8 is a problem, stop here; nothing else has changed.

### K3 — Game rules: `GameState` — done

- 1:1 conversion, public API unchanged for Java callers (`@JvmField`, `@JvmStatic`).

*Test:* gate, `GameStateCheck.java` unchanged (including the old save string). Checklist: counters
and loss rules.

### K4 — Leaf UI files: `Ui`, `Icons` — done

*Test:* gate. Screenshots identical.

### K5 — Small views: `Mascot`, `HueStrip` — done

*Test:* gate. Checklist: custom color by tap and drag.

### K6 — `SeatMap` — done

*Test:* gate. Checklist: commander damage on the mini map and on the player screen, 5-6 players.

### K7 — `TileView` — done

- No new allocations in `onDraw` (no lambdas, ranges or collection chains there).

*Test:* gate. Checklist: all touch gestures on every rotation (6 players).

### K8 — `MainActivity`, 1:1 — done

- Converted as it is, long functions included. Restructuring starts at K9.

*Test:* gate + full checklist. After this step there is no Java left in `src/`.

### K9 — Split `MainActivity`, one screen per step

Order, smallest risk first. Each one is its own commit and passes the gate:

1. K9a: shared widgets (text, buttons, popup, confirm, header) → `Widgets.kt` — done
2. K9b: saved state (colors, names, game, setup choices) → `Store.kt` — done
3. K9c: setup screen — done
4. K9d: menu, high roll, coin/dice, system actions — done
5. K9e: keypad — done
6. K9f: player screen, moved as it is — done
7. K9g: `showPlayer` (231 lines) broken into one function per section — done

`MainActivity` ends with lifecycle, window flags and navigation between screens.

*Test:* gate + the checklist lines of the screen that moved.

### K10 — Idioms and cleanup — done

- `Seats` arrays → `data class Seat`; `-1` / int flags → nullable or `enum` where clearer.
- Null safety: remove `!!` left by the conversion.
- `GameStateCheck` → Kotlin.
- Update `CLAUDE.md`, `README.md` (toolchain) and `docs/DESIGN.md` if needed; `versionName` /
  `versionCode` (not done yet: the version bump comes later).

*Test:* gate + full checklist on the tablet, popup layout on a phone, update install from the
released 1.0.1 with a game in progress.

## Rollback

Each step is one commit: `git revert`, or return to `develop`. `versionCode` does not change before
K10, so the `develop` APK installs over the branch one with `adb install -r` and keeps the saved
game.
