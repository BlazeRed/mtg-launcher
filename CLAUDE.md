# Wizādo

Native life counter for Magic: The Gathering, built for an old tablet dedicated to game nights,
running in kiosk mode (the app is the launcher/Home).

## Why it exists
- Lifetap (the usual app) requires Android 7+ → cannot be installed.
- lifecounter.app (web version `?force=true`): no offline support (the bundle deliberately
  unregisters its service worker and clears the `lotus-*` caches) and its CSS is not supported
  by the tablet's Chrome → unusable. Discarded.
- Reverse engineering Lifetap discarded (third-party code/ToS); own app is simpler.

## Target device
- ASUS ZenPad S 8.0 Z580CA, model `P01MA`, adb serial `F9NPFP155111`.
- Android **6.0.1 (API 23)**, CPU **x86** (abilist: x86, armeabi-v7a, armeabi via Houdini).
- System Chrome 55 (old). No third-party apps installed.
- 8" 2048x1536 display, used flat on the table (players sit around the tablet).

## Debloat already done (session 2026-12-16)
- On Android 6 `pm disable-user` gives `Permission Denial` and `pm hide` needs root:
  only `pm uninstall -k --user 0 <pkg>` works. Restore = **factory reset**
  (`install-existing` does not exist on API 23).
- Removed (40): com.facebook.katana com.facebook.appmanager com.facebook.orca
  com.facebook.system com.instagram.android com.ironsource.appcloud.oobe.asus
  android.autoinstalls.config.asus.pai com.asus.calculator com.asus.camera com.asus.contacts
  com.asus.deskclock com.asus.DLNA com.asus.ephotoburst com.asus.filemanager com.asus.gallery
  com.asus.ia.asusapp com.asus.instantpage com.asus.kidslauncher com.asus.easylauncher
  com.asus.livedemo com.asus.livedemoservice com.asus.loguploader com.asus.playto
  com.asus.quickmemo com.asus.quickmemoservice com.asus.sharerim com.asus.linkrim.service
  com.asus.smartcrop com.asus.soundrecorder com.asus.task com.asus.taskwidget
  com.asus.userfeedback com.asus.visualmaster com.asus.weathertime com.asus.UpdateLauncher
  com.asus.systemupdate com.android.galaxy4 com.android.noisefield com.android.phasebeam
  com.android.wallpaper.holospiral
- Google apps **left on purpose**: the user disables them by hand from Settings → Apps
  (reversible). Do not remove them via adb without asking.
- Kept: system, ASUS launcher (`com.asus.launcher`, fallback), keyboard, Settings, Play Store,
  GMS, WebView, Chrome.

## Requirements agreed with the user
- Players: **2 to 6**, chosen at game start; layout around the table (tiles rotated toward
  each player: 180° for the opposite side, 90° for the short sides with 5-6 players).
- Selectable starting life: **20 / 30 / 40**.
- Features:
  - +1 / -1 on tap (right/left half of the tile, in the player's frame, with faint "−"/"+" hints),
    long press ±10.
  - **Commander damage** from each opponent (loss at 21; the damage also reduces life).
  - **Poison** (loss at 10).
  - **d20 / coin / random first player**.
  - **Life history**: temporary visible delta (e.g. "-7") that resets after ~2 s without taps,
    plus a browsable log.
- **Kiosk**: the app is a launcher (category HOME). Back disabled. Needs a hidden menu
  (e.g. long press in a corner / gesture) for: new game, settings, opening
  Android Settings (Wi-Fi, etc.).
- Screen always on while in use (`FLAG_KEEP_SCREEN_ON`, already present).
- Fully offline, no permissions.

## Current state
Installed on the tablet and set as Home. Setup screen (2-6 players, life 20/30/40) → table of
`TileView`s (custom View, canvas rotated 0/90/180/270 toward each seat, tap right/left half in the
player's own frame = +1/-1). Rules in plain-Kotlin `GameState`, checked at build time.
Square menu button where the tiles meet: new game, restart, high roll, coin/dice, Android
Settings and exit to any other launcher (long press), reset all (confirm dialog). Player screen
per tile: commander damage map, poison, extra counters, kill (game tab only), name, color
(18 presets + custom hue strip).
Full screen (immersive sticky). "Metro block" look (squared, JetBrains Mono): every color/size from
`Ui.kt` (tokens), icons from `Icons.kt`, mascot "gamadōshi" from `Mascot.kt`; rules in `docs/DESIGN.md`.
Game, seat names/colors and setup choices saved to `SharedPreferences` (restored after a kill).
`./tablet-setup.sh` applies the kiosk settings via adb (screen on while plugged, rotation
locked landscape, no heads-up notifications).
Task plan and progress: `docs/TASKS.md` (M0–M6 done, release 1.0.0; M8 restyle
in progress).

## Build (no Gradle)
- Toolchain: JDK 17, `kotlinc` 2.5.0 in `KOTLIN_HOME` (default `~/.local/kotlinc`), `~/Android/Sdk` with build-tools 36.1.0 and platform android-36
  (used only as compile jar: **use API ≤ 23 only**).
- minSdk 23, **targetSdk 34**: installable on Android 15+ (needs ≥ 24). Not 35/36: they force
  edge-to-edge and predictive Back (`onBackPressed` not called on Android 16), breaking the kiosk.
  Target ≥ 31 needs `android:exported`; ≥ 30 needs `<queries>` to see other Home apps.
- Version: `versionName` (semver, shown in the menu under "wizādo") and `versionCode` (+1 every
  release) in `AndroidManifest.xml`, the only place.
- The APK runs on other devices too (no native code). Updates need the same `debug.keystore`
  (git-ignored: keep a backup). "exit to launcher" finds any other Home app (chooser if several).
- `./build.sh` → `build/wizado-<versionName>.apk` (aapt2 link with `-A assets` → kotlinc →
  R8 --min-api 23, shrink without obfuscation → zipalign → apksigner with `debug.keystore` generated on first build).
- `./build.sh install` → build + `adb install -r`. If it hangs on the tablet: `adb push` the APK
  to `/data/local/tmp` and `adb shell pm install -r` it.
- UI built entirely in code (Kotlin; no XML layouts, no AndroidX,
  only library `kotlin-stdlib`). Only resource: the
  launcher icon PNGs in `res/mipmap-*`, rendered from
  `assets/images/gamadoshi-head.svg`. Only assets: the JetBrains Mono fonts and their `OFL.txt` in
  `assets/fonts/`, the mascot SVGs in `assets/images/`.
- After the first install: press Home on the tablet and pick "Wizādo" → "Always".
