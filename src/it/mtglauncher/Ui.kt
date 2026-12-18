package it.mtglauncher

import android.app.Activity
import android.graphics.Typeface
import android.util.DisplayMetrics

/**
 * Design tokens (Metro-inspired: type first, flat, no shadows/gradients, radius 0, white line
 * icons). Sizes are dp (the tablet is 2x: 1 dp = 2 px), scaled down on smaller screens (see
 * init). Mockup: docs/DESIGN.md.
 */
object Ui {

    // ---- Color ----
    const val GROUND = 0xFF000000.toInt()
    const val SURFACE = 0xFF1F1F1F.toInt()
    const val DIVIDER = 0xFF333333.toInt()
    const val TEXT = 0xFFFFFFFF.toInt()
    const val TEXT_DIM = 0xFF9E9E9E.toInt()
    const val HINT = 0x99FFFFFF.toInt()     // faint "−"/"+" on tiles
    const val FIELD = 0xFFBFBFBF.toInt()    // text field background (black text)
    const val OUT = 0xA1000000.toInt()      // over a tile whose player is out
    const val SCRIM = 0xF5000000.toInt()    // behind popups (96%)

    /**
     * Player palette: lively colors picked from Color Hunt's most liked palettes (some darkened a
     * little): white text on each is at least 3:1 (large text). The first 6 are the seats' defaults.
     * Never the mascot's hat lavender.
     */
    @JvmField
    val PLAYER = intArrayOf(
        0xFFD45060.toInt(), // red
        0xFF3368A0.toInt(), // blue
        0xFF4AA74E.toInt(), // green
        0xFFCA7842.toInt(), // orange
        0xFFD6336C.toInt(), // pink
        0xFF33A39A.toInt(), // teal
        0xFF5B9DBA.toInt(), // sky
        0xFF2C687B.toInt(), // petrol
        0xFFC08552.toInt(), // caramel
        0xFF8B9B4B.toInt(), // olive
        0xFF403D88.toInt(), // indigo
        0xFF800020.toInt(), // burgundy
        0xFFC654C3.toInt(), // magenta
        0xFFBD5579.toInt(), // rose
        0xFF2A835F.toInt(), // emerald
        0xFF8C5A3C.toInt(), // brown
        0xFFB58F43.toInt(), // mustard
        0xFF5E5E66.toInt(), // graphite
    )

    /** Mascot (and launcher icon, docs/mascot.svg): Android green robot, lavender hat, cream star. */
    const val MASCOT = 0xFF3DDC84.toInt()
    const val MASCOT_HAT = 0xFF8A6FB8.toInt()
    const val MASCOT_STAR = 0xFFF2E6C2.toInt()

    // ---- Type (Roboto, the system font) ----
    @JvmField val THIN: Typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
    @JvmField val LIGHT: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    @JvmField val REGULAR: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    @JvmField val MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    const val TITLE = 64f          // Light: popup titles
    const val PIVOT = 48f          // Light: tab headers (active TEXT, others TEXT_DIM)
    const val DELTA = 40f          // Light: temporary life change, dice results caption
    const val BODY = 24f           // Regular: buttons, counters
    const val SECTION = 22f        // Regular, TEXT_DIM: section headers
    const val CAPTION = 16f        // Medium: small labels
    const val LIFE = 0.44f        // Light: life total, fraction of the tile height

    // ---- Space and shape ----
    const val GAP = 4f             // between tiles and cells
    const val MARGIN = 24f         // inside tiles
    const val PAGE = 48f           // popup padding
    const val STROKE = 2f          // outlines, rings
    const val RING = 6f            // starter border on a tile
    const val TOUCH = 48f          // smallest touch target
    const val ICON = 32f           // icon size in popups
    const val ICON_STROKE = 1.6f  // in icon units (24-unit grid)

    private var density = 2f

    /**
     * Tokens are sized for the tablet's 1024x768 dp screen: on a smaller one (a phone) every dp
     * shrinks by the same factor so the popups still fit. Never grows; floor 0.5 keeps touch
     * targets usable. Real size (bars included), so the tablet stays at exactly 1.
     */
    @JvmStatic
    fun init(a: Activity) {
        val m = DisplayMetrics()
        a.windowManager.defaultDisplay.getRealMetrics(m)
        val longDp = maxOf(m.widthPixels, m.heightPixels) / m.density
        val shortDp = minOf(m.widthPixels, m.heightPixels) / m.density
        val scale = maxOf(0.5f, minOf(1f, longDp / 1024, shortDp / 768))
        density = m.density * scale
    }

    @JvmStatic
    fun dp(v: Float): Int = Math.round(v * density)
}
