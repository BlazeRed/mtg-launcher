# Design

Metro-inspired look. Tokens live in code: `src/it/mtglauncher/Ui.kt` (colors, type, space) and
`Icons.kt` (line icons as `Path`). New UI takes every value from there.

Mockup (canvas, private to the owner): https://claude.ai/artifact/5BYtZxgLe2iAQ66HEidMsF

## Rules

- Type first: hierarchy by size and weight (Roboto Light for big numbers and titles), lowercase
  labels, section headers in `TEXT_DIM`. Left-aligned on `PAGE`/`MARGIN`; tile life stays centered
  (read from across the table).
- Flat: no shadows, gradients or rounded corners. Circles only for icon buttons and ±.
- Player colors: lively, not neon, white text at least 3:1 (large text). 18 presets (`Ui.PLAYER`,
  from Color Hunt's most liked palettes, the first 6 = seat defaults), never the mascot's hat lavender; plus "custom": 48 flat hue tiles, the page's full width
  (`HueStrip`), each darkened in code until white text reaches 3:1.
- Icons: white lines on a 24-unit grid, stroke `ICON_STROKE`. No emoji, no image files.
- Mascot "arcanoide" (`Mascot.kt`): Android robot under a wizard hat, the only filled, colored
  figure. Head only = launcher icon (`docs/mascot.svg` → `res/mipmap-*`); full body on screens:
  peeking from the right edge in setup, in the player's color on the player tab (no name: the name
  goes only with the head, in the menu's title row, ending before the divider). The tile mini map sits on black like the table.
- Wallpaper: `docs/wallpaper.html` (source, render command inside) → `docs/wallpaper.png` (2048x1536),
  set by hand on the tablet (lock screen / fallback launcher).
- Primary button: white fill, black text. Secondary: white outline. Selected: white fill.
- Confirm dialog (`confirm()`), only for what cannot be undone: Metro message dialog, a full-width
  `SURFACE` band across the middle of the scrim; `TITLE` Light question, `BODY` message in `TEXT_DIM`
  saying what is lost; buttons on the right, `cancel` outlined, the action filled. Scrim tap = cancel.
- No animations (old tablet).
- Sizes in dp (`Ui.dp`); the tablet is 2x, so mockup px = dp.
  On a screen smaller than the tablet's 1024x768 dp (phones) `Ui.dp` scales every size down by
  the same factor (smaller of width/1024 and height/768, floor 0.5), so the popups fit.
