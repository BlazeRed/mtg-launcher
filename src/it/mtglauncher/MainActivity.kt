package it.mtglauncher

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Setup screen (players, starting life), then the table with one TileView per seat.
 * Look: Metro-inspired, every value from Ui (tokens) and Icons. Popups are full screen.
 */
class MainActivity : Activity() {

    internal lateinit var table: FrameLayout // tiles (child p = player p), menu button, popups on top
        private set
    internal var game: GameState? = null
    internal lateinit var seats: Array<Seat>
        private set
    internal lateinit var store: Store
        private set
    private val saver = Runnable { store.save(game) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        Ui.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        store = Store(getPreferences(MODE_PRIVATE))
        val saved = store.loadGame()
        if (saved != null) showTable(saved) else showSetup()
    }

    // ---- State saving ----

    /**
     * Every change starts from a touch: save shortly after the last finger lifts, off the hot path.
     * Name typing (keyboard) is caught by the touch that closes the popup, or by onPause.
     */
    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP) {
            val d = window.decorView
            d.removeCallbacks(saver)
            d.postDelayed(saver, 1000)
        }
        return super.dispatchTouchEvent(e)
    }

    override fun onPause() {
        super.onPause()
        store.save(game)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    /**
     * Full screen: nav and status bars hidden; a swipe from the edge shows them for a moment.
     * The keyboard brings the nav bar back: closing a popup hides it again.
     */
    internal fun hideBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    // ponytail: Home key returns here since we are the launcher; Back does nothing on purpose.
    override fun onBackPressed() { }

    // ---- Table ----

    /** One tile per seat (see Seats), placed by SeatLayout, plus the menu button where they meet. */
    internal fun showTable() {
        showTable(GameState(store.players, store.startingLife))
        highRoll() // every new game and restart starts by picking who goes first
    }

    /** Also used to restore a saved game: no high roll here. */
    private fun showTable(g: GameState) {
        game = g
        store.players = g.players
        seats = Seats.of(store.players)
        table = SeatLayout(this, seats)
        table.setBackgroundColor(Ui.GROUND)
        for (p in 0 until store.players) table.addView(TileView(this, g, p, seats, store.colors, store.names))
        table.addView(menuButton())
        setContentView(table)
    }

    /** Child i < seats.length goes in seat i (GAP/2 inset); later children (popups) fill the table. */
    private class SeatLayout(ctx: Context, private val seats: Array<Seat>) : FrameLayout(ctx) {
        private val inset = Ui.dp(Ui.GAP) / 2

        override fun onMeasure(widthSpec: Int, heightSpec: Int) {
            super.onMeasure(widthSpec, heightSpec)
            val w = measuredWidth
            val h = measuredHeight
            var i = 0
            while (i < seats.size && i < childCount) {
                val s = seats[i]
                getChildAt(i).measure(
                    MeasureSpec.makeMeasureSpec(Math.round(s.w * w) - 2 * inset, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(s.h * h) - 2 * inset, MeasureSpec.EXACTLY))
                i++
            }
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            super.onLayout(changed, l, t, r, b) // popups
            val w = r - l
            val h = b - t
            var i = 0
            while (i < seats.size && i < childCount) {
                val s = seats[i]
                val x = Math.round(s.x * w) + inset
                val y = Math.round(s.y * h) + inset
                val v = getChildAt(i)
                v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
                i++
            }
        }
    }

    /**
     * Square button where the tiles meet (Seats.center), drawn over them: black, white outline, "•••".
     * It takes only touches inside its square: everything else falls through to the tile below.
     */
    private fun menuButton(): View {
        val center = Seats.center(seats)
        val fill = Paint()
        val white = Paint()
        val outline = Paint()
        fill.color = Ui.GROUND
        white.color = Ui.TEXT
        outline.color = Ui.TEXT
        outline.style = Paint.Style.STROKE
        outline.strokeWidth = Ui.dp(Ui.STROKE).toFloat()
        return object : View(this) {
            var cx = 0f
            var cy = 0f
            var r = 0f

            override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
                cx = center[0] * w
                cy = center[1] * h
                r = minOf(w, h) * MENU_HALF
            }

            override fun onDraw(c: Canvas) {
                val i = outline.strokeWidth / 2f
                c.drawRect(cx - r, cy - r, cx + r, cy + r, fill)
                c.drawRect(cx - r + i, cy - r + i, cx + r - i, cy + r - i, outline)
                val d = r * 0.09f // half side of a dot
                for (k in -1..1) {
                    val x = cx + k * r * 0.4f
                    c.drawRect(x - d, cy - d, x + d, cy + d, white)
                }
            }

            override fun onTouchEvent(e: MotionEvent): Boolean {
                val dx = e.x - cx
                val dy = e.y - cy
                val inside = abs(dx) <= r && abs(dy) <= r
                if (e.actionMasked == MotionEvent.ACTION_DOWN) return inside // false: tile gets it
                if (e.actionMasked == MotionEvent.ACTION_UP && inside) showMenu()
                return true
            }
        }
    }

    companion object {
        const val MENU_HALF = 0.04f // menu button half side, fraction of the table's short side
    }
}
