# MTG Launcher — Task plan

> Living document: updated as the project goes. Done tasks are marked ✅.

Small tasks, each one buildable and testable on its own. Do them in order inside a milestone;
milestones in order. Feature ideas taken from lifecounter.app (Lotus) landing page, filtered by
our constraints (offline, no permissions, old hardware).

## Performance rules (apply to every task)

The tablet is old (Android 6, x86). The app must never lag or stall.

- One custom `View` per tile that draws text and counters on a Canvas. No nested `TextView` trees.
- A tap calls only `invalidate()` on the touched tile. No `requestLayout()`, no view rebuild.
- No allocations in `onDraw` (preallocate `Paint`, `Rect`, strings/char buffers).
- Animations only where needed and short. Plain colors, no images, no gradients.
- Save with `SharedPreferences.apply()` (async), never block the UI thread.
- Check with T19 after every milestone.

## Out of scope

Game timer, turn tracker, partner commanders, end-game recap, browsable life log, Cast to TV,
card search, Planechase / Archenemy / Bounty, custom images, anything online.

## M0 — Base

- ✅ **T1 Install + Home.** Install the skeleton on the tablet, set it as Home ("Always").
  *Test:* Home key returns to the app; Back does nothing.
- ✅ **T2 `GameState` in plain Java.** No Android imports: life, poison, commander damage matrix,
  loss rules (life ≤ 0, poison ≥ 10, commander damage ≥ 21 from one source,
  manual kill). Commander damage also reduces life. Self-check with `assert`s run by `build.sh`.
  *Test:* `./build.sh` fails if a rule breaks.

## M1 — Setup and layout

- ✅ **T3 Setup screen.** Players 2–6, starting life 20/30/40, Start.
  *Test:* chosen values reach the game screen.
- ✅ **T4 Rotatable tile view.** Custom `View` that rotates its canvas by 0/90/180/270°, swapping
  width/height for 90/270, and maps touches into the rotated frame.
  *Test:* a 90° tile is readable; "upper half = +1" follows the player's point of view.
- ✅ **T5 Layouts for 2–6 players.** Seats around the table; 180° for the opposite side,
  90°/270° for the short sides with 5–6 players.
  *Test:* for each count, every tile faces its side.

## M2 — Life

- ✅ **T6 Long press ±10.** Repeat while the finger stays down. Tap zones: right half +1, left half -1
  (player's frame), with faint "−"/"+" hints on the sides.
  *Test:* on device.
- ✅ **T7 Temporary delta.** Shows e.g. "-7"; taps add up; resets after ~2 s without taps
  (`postDelayed`, no fade).
  *Test:* fast taps sum, pause clears.
- ✅ **T8 Numeric keypad.** Tap on the middle band of the tile (20% of its width, around the life
  total) opens a keypad, rotated toward the player, to set life directly.
  *Test:* entered value replaces life; cancel keeps the old value.

## M3 — Counters

- ✅ **T9 Poison.** Poison counter on each tile; at 10 the player is out (tile dimmed).
  *Test:* rule in T2 + visual check.
- ✅ **T10 Commander damage (table map).** Each tile shows a mini map of the table under the life
  total (as seen by that player): every opponent's seat in their color with the damage they dealt.
  Tap on the mini map opens the player screen: a big map on top (priority), "−"/"+" buttons in
  each opponent's seat, same use as the tile (tap ±1, hold ±10); damage also reduces life; loss at 21 from one source.
  *Test:* rules in T2 + map correct at every rotation and player count.
- ✅ **T11 Kill / unkill.** Manual concede/eliminate and undo.
  *Test:* tile dimmed/restored, state kept.
- ✅ **T12 Markers.** Monarch and initiative (one holder at a time: taking one moves it),
  ascend (per player) as toggles; poison, experience, commander tax (+2 per tap), never below 0. Shown on the tile as icons
  (top-left) only when active / above 0; poison and experience with their number.
  *Test:* rules in T2 (monarch/initiative move) + visual check.

Done as one player screen per tile (tap on the mini map opens it), two tabs: "game" = commander
damage map (left half of a seat -1, right half +1, hold ±10) with a markers column beside it
(room for a second column), "player" = name and color (12 colors). Kill/Revive and Close in the
header. Tiles show "player N" until a name is set. Seat geometry comes from `Seats` (one source
for the table layout and the maps, checked at build time).

## M4 — Tools and kiosk

- ✅ **T13 Central menu button.** Small round button drawn at the center of the screen, where the
  tiles meet (overlay, does not take space from tiles). Tap opens the game/settings menu:
  - Game: new game (back to setup), restart with same settings, high roll, coin/dice.
  - General settings: Android Settings (Wi-Fi etc.), exit to the ASUS launcher.
    (Show/hide extra counters dropped: T12 already hides counters at 0.) Android Settings and exit need a long press (or confirm) so
    players do not leave the kiosk by mistake.
  The menu opens fixed toward one long side of the tablet (no rotation per player).
  The button stays out of the tiles' touch areas so a life tap never opens the menu.
  *Test:* button visible and reachable with every player count; life taps near it never
  open the menu; Android Settings/exit not triggered by a single tap.
- ✅ **T14 High roll d20.** One roll per tile, winner highlighted, ties reroll.
  *Test:* always exactly one winner.
- ✅ **T15 Coin and dice.** Coin flip, d4/d6/d8/d10/d12/d20 from the menu.
  *Test:* results shown in the menu, readable from all sides.
- ✅ **T16 Player color and name.** Pick a color from a fixed palette and an optional name per tile.
  *Test:* change is shown and persists.

Done as one menu popup from the round button at `Seats.center` (checked at build time).
Android Settings / exit: a tap only shows "Hold to open", a long press starts them. High roll:
runs by itself on every new game and restart (menu button to reroll); shows only who starts
(crown + white border, no roll values, so it is one uniform pick) until the first life change.
Commander damage also from one's own commander (own seat in the map). Chosen color has a white
ring in the palette. Name and color live in the player screen; they are kept across Restart and New game
(saved to disk only with T17).

## M5 — Robustness

- ✅ **T17 State saving.** Save to `SharedPreferences` on change/`onPause`, restore on start.
  (Saved 1 s after the last touch-up, plus `onPause`; seat names/colors and setup choices too.)
  *Test:* `adb shell am force-stop it.mtglauncher`, reopen → game unchanged.
- ✅ **T18 adb setup script.** `./tablet-setup.sh` (prints the old values). `settings put global stay_on_while_plugged_in 3`, rotation locked,
  notifications off.
  *Test:* run on the tablet, settings applied.
- ✅ **T19 Performance check.** Result 2026-12-16: 30 taps, 30 frames, 0 janky. `adb shell dumpsys gfxinfo it.mtglauncher reset`, play for a while,
  dump again.
  *Test:* zero janky frames during taps.

## M6 — Release 1.0.0

- ✅ **T20 Mascot and launcher icon.** "arcanoide": Android robot head under a wizard hat
  (`Mascot.java`, drawn in code). Head = launcher icon (`res/mipmap-*` rendered from
  `docs/mascot.svg`, the only resource); full body peeking from the right edge of the setup screen
  and in the player's color on the player tab; head + name + version at the bottom left of the menu.
  *Test:* icon in the launcher; mascot on the three screens, star with five points.
- ✅ **T21 Mini map on black.** The tile mini map sits on a black ground like the table, so a seat
  color like the tile's stays apart. *Test:* two players with the same color, cells still distinct.
- ✅ **T22 Reset all.** Menu action, after a Metro confirm dialog (`confirm()`: full-width band, cancel
  outlined, action filled): clears names, colors, game and setup choices, back to setup.
  New game and restart still keep names and colors (same people at the table).
  *Test:* cancel and scrim tap change nothing; reset ends on setup with default seats.
- ✅ **T23 Player colors.** Replaces T16's fixed palette: 18 livelier presets from Color Hunt's most
  liked palettes (real red first, never the hat lavender) plus a "custom" strip of 48 flat hue
  tiles (`HueStrip`), each darkened until white text reaches 3:1. Mascot smaller beside the presets,
  strip at the page's full width. *Test:* every preset and strip tile ≥ 3:1; tap and drag pick.
- ✅ **T24 Kill only on the game tab.** Hidden on the player tab. *Test:* switch tabs, it follows.
- ✅ **T25 Other devices.** Target SDK 34 (installs on Android 15+; not 35/36: edge-to-edge and
  predictive Back would break the kiosk), activity exported, `<queries>` for Home apps. "Exit to
  launcher" opens any other Home app (chooser if several), not only the ASUS one.
  *Test:* on the tablet it opens the ASUS launcher; APK installs as an update without data loss.
- ✅ **T26 Version in the menu.** `versionName` 1.0.0 / `versionCode` 2 in the manifest, read at
  runtime and shown under "mtg launcher". *Test:* menu shows v1.0.0.
- ✅ `build.sh` fails when javac fails (it could write partial classes and still print OK).

## M7 — Phones and 16:9 screens

- ✅ **T27 Popups scaled to the screen.** Tokens are sized for the tablet (1024x768 dp): on a 16:9
  phone (OnePlus 5, 731x411 dp) setup, menu and player screen ran off the screen (start button,
  system actions, colors and hue strip unreachable). `Ui.init` scales every dp by
  min(width/1024, height/768), never above 1, floor 0.5: the tablet stays at exactly 1 (real size,
  bars included). *Test:* on the phone every popup fits, in both orientations of the player screen.
- ✅ **T28 Readable mini map with 5-6 players.** The mini map kept the table's proportions, so on
  side seats it was a sliver with ~8 px numbers. Now it is stretched to its box (like the player
  screen's map), and side seats get a taller, narrower box (30% of the tile height instead of 26%,
  28% of the width instead of 34%). *Test:* on the phone the side seat's numbers go from ~12 px
  to ~30 px; the box stays clear of the life total.
- ⬜ Check T27/T28 on the tablet: popups unchanged, 4-player mini map still looks right.

## M8 — "Metro block" restyle

Metro, squared and monospace. It **replaces** the current look (no theme switch: decide that when
the second style is designed). `GameState` does not change. Mockups (canvas, private to the owner):
https://claude.ai/artifact/8tXPoEZmy3K2eh71TrYeus

Decisions: JetBrains Mono (OFL); flat colors, radius 0; selected item = white fill with a hard
block shadow; `//` before section headers (no `_`); current mascot stays. Keypad and confirm
dialog are not in the mockups: same rules.

- ✅ **T29 Font.** JetBrains Mono Regular + Bold in `assets/fonts/` with `OFL.txt` (from the
  official JetBrains repository); `-A assets` on `aapt2 link` in `build.sh`; typefaces loaded in
  `Ui.init`. *Test:* the tablet shows the new font.
- ✅ **T30 Square shapes.** Menu button, icon buttons and close "✕" square; icons with square caps
  and miter joins; block shadow on selected (`Ui.kt`, `MainActivity.kt`, `Icons.kt`,
  `Widgets.kt`). *Test:* no circular button left.
- ✅ **T31 `//` headers.** Only in `section()` (`Widgets.kt`).
- ✅ **T32 Default names `P1`…`P6`.** One function instead of the three copies (`TileView.kt`,
  `SeatMap.kt`, `PlayerScreen.kt`). *Test:* saved names are kept.
- ✅ **T33 Tile layout.** Mini map centered at the bottom, name top right (shrinks beside the
  counters), starter flag bottom right, counters stay top left. The mini map wins the tap over the
  keypad band: the keypad stays reachable above it. *Test:* 2-6 players, all counters and a
  12-letter name.
- ✅ **T34 Counter cells.** While counting: icon left, number right, full-height "−" strip; tap
  elsewhere in the cell = +1; at zero, centered as now. Remove `roundButton` (`PlayerScreen.kt`,
  `Widgets.kt`). *Test:* +1, -1, back to zero, also in portrait.
- ✅ **T35 Menu.** Labels `settings` and `exit`; game and system actions in three equal columns
  (`Menu.kt`). *Test:* long press still works.
- ✅ **T36 Docs.** New rules in `docs/DESIGN.md`, `CLAUDE.md`, `test/CHECKLIST.md`.
- ⬜ **T37 Final check.** `./build.sh install`, checklist on the tablet and on a phone. Monospace
  is wider: look at texts with 5-6 players and on the phone.

Later, not part of M8: new mascot, wallpaper, the second (rounded, iOS/Material-like) style.

## Open points

- ✅ Full screen: immersive sticky; the keyboard brings the nav bar back, closing a popup hides it.
- ✅ Metro-inspired restyle: tokens in `Ui.java`, icons in `Icons.java`, see `docs/DESIGN.md`.
