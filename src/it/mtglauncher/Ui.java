package it.mtglauncher;

import android.content.Context;
import android.graphics.Typeface;

/**
 * Design tokens (Metro-inspired: type first, flat, no shadows/gradients, radius 0, white line
 * icons). Sizes are dp (the tablet is 2x: 1 dp = 2 px). Mockup: docs/DESIGN.md.
 */
final class Ui {

    private Ui() { }

    // ---- Color ----
    static final int GROUND = 0xFF000000;
    static final int SURFACE = 0xFF1F1F1F;
    static final int DIVIDER = 0xFF333333;
    static final int TEXT = 0xFFFFFFFF;
    static final int TEXT_DIM = 0xFF9E9E9E;
    static final int HINT = 0x99FFFFFF;     // faint "−"/"+" on tiles
    static final int FIELD = 0xFFBFBFBF;    // text field background (black text)
    static final int OUT = 0xA1000000;      // over a tile whose player is out
    static final int SCRIM = 0xEB000000;    // behind popups

    /** Player palette, muted pastels; white text on each is at least 3:1 (large text). */
    static final int[] PLAYER = {
        0xFFB0596B, // rose
        0xFF5B7DB8, // blue
        0xFF558F69, // sage
        0xFFB5714A, // apricot
        0xFF8A6FB8, // lavender
        0xFF468E8C, // teal
        0xFFB0628F, // mauve
        0xFF6E7F90, // slate
        0xFF7A8A4A, // olive
        0xFF4A8AB0, // sky
        0xFFC0645A, // coral
        0xFF7A5C8E, // plum
    };

    // ---- Type (Roboto, the system font) ----
    static final Typeface THIN = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    static final float TITLE = 64;          // Light: popup titles
    static final float PIVOT = 48;          // Light: tab headers (active TEXT, others TEXT_DIM)
    static final float DELTA = 40;          // Light: temporary life change, dice results caption
    static final float BODY = 24;           // Regular: buttons, counters
    static final float SECTION = 22;        // Regular, TEXT_DIM: section headers
    static final float CAPTION = 16;        // Medium: small labels
    static final float LIFE = 0.44f;        // Light: life total, fraction of the tile height

    // ---- Space and shape ----
    static final float GAP = 4;             // between tiles and cells
    static final float MARGIN = 24;         // inside tiles
    static final float PAGE = 48;           // popup padding
    static final float STROKE = 2;          // outlines, rings
    static final float RING = 6;            // starter border on a tile
    static final float TOUCH = 48;          // smallest touch target
    static final float ICON = 32;           // icon size in popups
    static final float ICON_STROKE = 1.6f;  // in icon units (24-unit grid)

    private static float density = 2;

    static void init(Context ctx) {
        density = ctx.getResources().getDisplayMetrics().density;
    }

    static int dp(float v) {
        return Math.round(v * density);
    }
}
