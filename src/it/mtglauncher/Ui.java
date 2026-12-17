package it.mtglauncher;

import android.app.Activity;
import android.graphics.Typeface;
import android.util.DisplayMetrics;

/**
 * Design tokens (Metro-inspired: type first, flat, no shadows/gradients, radius 0, white line
 * icons). Sizes are dp (the tablet is 2x: 1 dp = 2 px), scaled down on smaller screens (see
 * init). Mockup: docs/DESIGN.md.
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
    static final int SCRIM = 0xF5000000;    // behind popups (96%)

    /**
     * Player palette: lively colors picked from Color Hunt's most liked palettes (some darkened a
     * little): white text on each is at least 3:1 (large text). The first 6 are the seats' defaults.
     * Never the mascot's hat lavender.
     */
    static final int[] PLAYER = {
        0xFFD45060, // red
        0xFF3368A0, // blue
        0xFF4AA74E, // green
        0xFFCA7842, // orange
        0xFFD6336C, // pink
        0xFF33A39A, // teal
        0xFF5B9DBA, // sky
        0xFF2C687B, // petrol
        0xFFC08552, // caramel
        0xFF8B9B4B, // olive
        0xFF403D88, // indigo
        0xFF800020, // burgundy
        0xFFC654C3, // magenta
        0xFFBD5579, // rose
        0xFF2A835F, // emerald
        0xFF8C5A3C, // brown
        0xFFB58F43, // mustard
        0xFF5E5E66, // graphite
    };

    /** Mascot (and launcher icon, docs/mascot.svg): Android green robot, lavender hat, cream star. */
    static final int MASCOT = 0xFF3DDC84;
    static final int MASCOT_HAT = 0xFF8A6FB8;
    static final int MASCOT_STAR = 0xFFF2E6C2;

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

    /**
     * Tokens are sized for the tablet's 1024x768 dp screen: on a smaller one (a phone) every dp
     * shrinks by the same factor so the popups still fit. Never grows; floor 0.5 keeps touch
     * targets usable. Real size (bars included), so the tablet stays at exactly 1.
     */
    static void init(Activity a) {
        DisplayMetrics m = new DisplayMetrics();
        a.getWindowManager().getDefaultDisplay().getRealMetrics(m);
        float longDp = Math.max(m.widthPixels, m.heightPixels) / m.density;
        float shortDp = Math.min(m.widthPixels, m.heightPixels) / m.density;
        float scale = Math.max(0.5f, Math.min(1, Math.min(longDp / 1024, shortDp / 768)));
        density = m.density * scale;
    }

    static int dp(float v) {
        return Math.round(v * density);
    }
}
