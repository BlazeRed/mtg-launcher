# Design

"Metro block" look: Metro, squared and monospace. Tokens live in code:
`src/it/mtglauncher/Ui.kt` (colors, type, space) and `Icons.kt` (line icons as `Path`). New UI takes
every value from there.

Mockups (canvas, private to the owner): https://claude.ai/artifact/8tXPoEZmy3K2eh71TrYeus

## Rules

- Type: JetBrains Mono (OFL, `assets/fonts/`), Regular, and Bold for names, counter values and small
  labels. Hierarchy by size and weight, lowercase labels, section headers in `TEXT_DIM` with a `//`
  before them (only through `section()`). Left-aligned on `PAGE`/`MARGIN`; tile life stays centered
  (read from across the table). Monospace is wide: check long texts with 5-6 players.
- Flat and square: no gradients, rounded corners or circles. Icon buttons, the close "✕" and the
  menu button are squares. The one shadow is the hard block shadow (`SHADOW`, `SHADOW_OFFSET`)
  under a selected button (setup choices, picked die); its parents need `clipChildren = false`.
- Player colors: lively, not neon, white text at least 3:1 (large text). 18 presets (`Ui.PLAYER`,
  from Color Hunt's most liked palettes, the first 6 = seat defaults), never the mascot's hat purple; plus "custom": 48 flat hue tiles, the page's full width
  (`HueStrip`), each darkened in code until white text reaches 3:1.
- Icons: white lines on a 24-unit grid, stroke `ICON_STROKE`, square caps and miter joins. No emoji,
  no image files.
- Mascot "gamadōshi" (`Mascot.kt`): frog wizard, the only filled, colored figure. Drawn from
  `assets/images/`: full body (`gamadoshi.svg`) on the right side of setup and on the player tab,
  where the skin (`#695b42` in the SVG) takes the player's color; head only
  (`gamadoshi-head.svg`) in the menu's title row and as launcher icon (`res/mipmap-*`, rendered
  from it). The name goes in the menu's title row and, on setup, under the mascot's feet, level with "start". The tile mini map sits on black like the table.
- Wallpaper: `docs/wallpaper.html` (source, render command inside) → `docs/wallpaper.png` (2048x1536),
  set by hand on the tablet (lock screen / fallback launcher).
- Primary button: white fill, black text. Secondary: white outline. Selected: white fill (buttons
  add the block shadow, toggle cells do not).
- Tile (player's frame): markers top left, name top right, life centered, mini map bottom center,
  starter flag bottom right. A tap on the mini map wins over the keypad band. On narrow tiles the
  markers wrap and the name goes under them; the top corner under the menu button is indented.
  Default names are `P1`…`P6` (`defaultName`).
- Counter cell: at zero, icon over label. Counting, it stays `SURFACE` and adds the value and a
  full-height "−" strip on the right; a tap elsewhere is +1. In portrait, two rows of three.
- Menu: title row with the signature ending before the divider; game and system actions in three
  equal columns; actions that leave the kiosk say "(hold)".
- Confirm dialog (`confirm()`), only for what cannot be undone: Metro message dialog, a full-width
  `SURFACE` band across the middle of the scrim; `TITLE` question, `BODY` message in `TEXT_DIM`
  saying what is lost; buttons on the right, `cancel` outlined, the action filled. Scrim tap = cancel.
- No animations (old tablet).
- Sizes in dp (`Ui.dp`); the tablet is 2x, so mockup px = dp.
  On a screen smaller than the tablet's 1024x768 dp (phones) `Ui.dp` scales every size down by
  the same factor (smaller of width/1024 and height/768, floor 0.5), so the popups fit.
