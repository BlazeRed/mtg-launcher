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

- **T6 Long press ±10.** Repeat while the finger stays down. Tap zones: right half +1, left half -1
  (player's frame), with faint "−"/"+" hints on the sides.
  *Test:* on device.
- **T7 Temporary delta.** Shows e.g. "-7"; taps add up; resets after ~2 s without taps
  (`postDelayed`, no fade).
  *Test:* fast taps sum, pause clears.
- **T8 Numeric keypad.** Tap on the middle band of the tile (20% of its width, around the life
  total) opens a keypad, rotated toward the player, to set life directly.
  *Test:* entered value replaces life; cancel keeps the old value.

## M3 — Counters

- **T9 Poison.** Poison counter on each tile; at 10 the player is out (tile dimmed).
  *Test:* rule in T2 + visual check.
- **T10 Commander damage (table map).** Each tile shows a mini map of the table under the life
  total (as seen by that player): every opponent's seat in their color with the damage they dealt.
  Tap on the mini map opens the player screen: a big map on top (priority), "−"/"+" buttons in
  each opponent's seat, same use as the tile (tap ±1, hold ±10); damage also reduces life; loss at 21 from one source.
  *Test:* rules in T2 + map correct at every rotation and player count.
- **T11 Kill / unkill.** Manual concede/eliminate and undo.
  *Test:* tile dimmed/restored, state kept.
- **T12 Extra counters.** Commander tax, energy, experience, storm. A counter shows on the
  tile only when it is above 0 (no per-player show/hide setting).
  *Test:* values change and persist; hidden counters take no space.

Done as one player screen per tile (tap on the mini map opens it): commander damage map on top,
then poison, extra counters, Kill/Revive, Close. Seat geometry comes from `Seats` (one source for
the table layout and the maps, checked at build time). Future per-player settings go in this
screen.

## M4 — Tools and kiosk

- **T13 Central menu button.** Small round button drawn at the center of the screen, where the
  tiles meet (overlay, does not take space from tiles). Tap opens the game/settings menu:
  - Game: new game (back to setup), restart with same settings, high roll, coin/dice.
  - General settings: show/hide extra counters by default, Android Settings (Wi-Fi etc.),
    exit to the ASUS launcher. Android Settings and exit need a long press (or confirm) so
    players do not leave the kiosk by mistake.
  The menu opens fixed toward one long side of the tablet (no rotation per player).
  The button stays out of the tiles' touch areas so a life tap never opens the menu.
  *Test:* button visible and reachable with every player count; life taps near it never
  open the menu; Android Settings/exit not triggered by a single tap.
- **T14 High roll d20.** One roll per tile, winner highlighted, ties reroll.
  *Test:* always exactly one winner.
- **T15 Coin and dice.** Coin flip, d4/d6/d8/d10/d12/d20 from the menu.
  *Test:* results shown in the menu, readable from all sides.
- **T16 Player color and name.** Pick a color from a fixed palette and an optional name per tile.
  *Test:* change is shown and persists.

## M5 — Robustness

- **T17 State saving.** Save to `SharedPreferences` on change/`onPause`, restore on start.
  *Test:* `adb shell am force-stop it.mtglauncher`, reopen → game unchanged.
- **T18 adb setup script.** `settings put global stay_on_while_plugged_in 3`, rotation locked,
  notifications off.
  *Test:* run on the tablet, settings applied.
- **T19 Performance check.** `adb shell dumpsys gfxinfo it.mtglauncher reset`, play for a while,
  dump again.
  *Test:* zero janky frames during taps.

## Open points

- Android nav bar (back/home/recents) still visible and takes ~100 px: consider immersive
  sticky mode (`SYSTEM_UI_FLAG_IMMERSIVE_STICKY`, API 19) together with T13/T18.
