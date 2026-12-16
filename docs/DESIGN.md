# Design

Metro-inspired look. Tokens live in code: `src/it/mtglauncher/Ui.java` (colors, type, space) and
`Icons.java` (line icons as `Path`). New UI takes every value from there.

Mockup (canvas, private to the owner): https://claude.ai/artifact/5BYtZxgLe2iAQ66HEidMsF

## Rules

- Type first: hierarchy by size and weight (Roboto Light for big numbers and titles), lowercase
  labels, section headers in `TEXT_DIM`. Left-aligned on `PAGE`/`MARGIN`; tile life stays centered
  (read from across the table).
- Flat: no shadows, gradients or rounded corners. Circles only for icon buttons and ±.
- Player colors: muted pastels, white text at least 3:1 (large text).
- Icons: white lines on a 24-unit grid, stroke `ICON_STROKE`. No emoji, no image files.
- Primary button: white fill, black text. Secondary: white outline. Selected: white fill.
- No animations (old tablet).
- Sizes in dp (`Ui.dp`); the tablet is 2x, so mockup px = dp.
