# Manual checks

What `test/shots.py` cannot see. Run the lines named by the step in `docs/KOTLIN.md`; "full" = all.

## Table and tiles

- [ ] Tap right / left half = +1 / -1, in the player's frame, on every rotation (6 players).
- [ ] Long press = ±10, repeating while held. Release adds nothing.
- [ ] The delta adds up across taps and clears about 2 s after the last one.
- [ ] A new game and a restart crown one random player; the crown goes at the first life change.
- [ ] High roll from the menu crowns a player.
- [ ] 2-6 players with all markers and a 12-letter name: nothing overlaps, none under the menu button.
- [ ] Tap on the mini map opens the player screen; the middle band above it opens the keypad.

## Player screen

- [ ] Commander damage lowers life; lowering the damage gives it back.
- [ ] A player is out at 21 damage from one source, at 10 poison, at 0 life, or when killed.
- [ ] Monarch and initiative have one holder; ascend is per player.
- [ ] Counter cell: a tap is +1 (tax +2), the "−" strip -1, at zero the strip goes. Also from a side
  seat (portrait).
- [ ] Name: typing updates tile and mini maps; the keyboard goes away on close, the bars stay hidden.
- [ ] Color: a preset, a tap and a drag on the custom strip.

## Menu

- [ ] Coin and every die give results in range, shown on both sides; 6 and 9 have a dot.
- [ ] "new game" and "restart" work.
- [ ] "reset all": cancel keeps everything, "reset" returns to a clean setup screen.
- [ ] "settings" and "exit" open on long press only.

## Kiosk and persistence

- [ ] Back does nothing. Home returns to the app.
- [ ] After a reboot the app is the Home screen.
- [ ] The screen stays on.
- [ ] Without a name a player is `P1`…`P6`; a saved name survives an app update.
- [ ] Game, names, colors and setup choices survive `adb shell am force-stop it.mtglauncher`.
