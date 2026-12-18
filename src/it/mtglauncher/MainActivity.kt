package it.mtglauncher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale
import java.util.Random

/**
 * Setup screen (players, starting life), then the table with one TileView per seat.
 * Look: Metro-inspired, every value from Ui (tokens) and Icons. Popups are full screen.
 */
class MainActivity : Activity() {

    private var players = DEFAULT_PLAYERS
    private var startingLife = DEFAULT_LIFE
    private lateinit var table: FrameLayout // tiles (child p = player p), menu button, popups on top
    private var game: GameState? = null
    private lateinit var seats: Array<FloatArray>
    private val random = Random()
    // Per seat, kept across restarts and new games (same people at the table). Shared with tiles/maps.
    private val colors = IntArray(6)
    private val names = arrayOfNulls<String>(6)
    private lateinit var prefs: SharedPreferences
    private val saver = Runnable { save() }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        Ui.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getPreferences(MODE_PRIVATE)
        players = prefs.getInt("players", players)
        startingLife = prefs.getInt("life", startingLife)
        for (i in colors.indices) {
            colors[i] = prefs.getInt("color$i", Ui.PLAYER[i])
            names[i] = prefs.getString("name$i", null)
        }
        var saved: GameState? = null
        try {
            val s = prefs.getString("game", null)
            if (s != null) saved = GameState.load(s)
        } catch (e: RuntimeException) {
            // ponytail: broken save (e.g. older format) -> start from setup, nothing else to recover
        }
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
        save()
    }

    private fun save() {
        val e = prefs.edit().putInt("players", players).putInt("life", startingLife)
            .putString("game", game?.save()) // null removes the key
        for (i in colors.indices) e.putInt("color$i", colors[i]).putString("name$i", names[i])
        e.apply()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    /**
     * Full screen: nav and status bars hidden; a swipe from the edge shows them for a moment.
     * The keyboard brings the nav bar back: closing a popup hides it again.
     */
    private fun hideBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    // ponytail: Home key returns here since we are the launcher; Back does nothing on purpose.
    override fun onBackPressed() { }

    // ---- Setup (not a hot path: plain widgets are fine here) ----

    private fun showSetup() {
        game = null // a kill while here comes back to setup, not to the old game
        val root = linear(LinearLayout.VERTICAL)
        root.gravity = Gravity.CENTER_VERTICAL
        val pad = Ui.dp(Ui.PAGE) * 2
        root.setPadding(pad, 0, pad, 0)
        root.addView(text("new game", Ui.TITLE, Ui.LIGHT, Ui.TEXT))
        root.addView(section("players"), spaced())
        root.addView(choices(intArrayOf(2, 3, 4, 5, 6), true))
        root.addView(section("starting life"), spaced())
        root.addView(choices(intArrayOf(20, 30, 40), false))
        val start = tileButton("start", true)
        start.setOnClickListener { showTable() }
        val lp = LinearLayout.LayoutParams(Ui.dp(280f), Ui.dp(64f))
        lp.topMargin = Ui.dp(Ui.PAGE)
        root.addView(start, lp)
        val screen = FrameLayout(this)
        screen.addView(root, FrameLayout.LayoutParams(-1, -1))
        // The full mascot peeks in from the right edge, leaning toward the choices.
        val mascot = Mascot(this, true)
        val mh = Ui.dp(560f)
        val mw = mh * 40 / 67 // FULL_BOX aspect
        mascot.pivotX = mw / 2f
        mascot.pivotY = mh.toFloat()
        mascot.rotation = -14f
        mascot.translationX = mw * 0.35f
        screen.addView(mascot, FrameLayout.LayoutParams(mw, mh, Gravity.BOTTOM or Gravity.RIGHT))
        setContentView(screen)
    }

    private fun choices(values: IntArray, isPlayers: Boolean): LinearLayout {
        val row = linear(LinearLayout.HORIZONTAL)
        for (value in values) {
            val b = tileButton(value.toString(), value == (if (isPlayers) players else startingLife))
            b.setOnClickListener { v ->
                if (isPlayers) players = value else startingLife = value
                for (i in 0 until row.childCount) select(row.getChildAt(i) as TextView, row.getChildAt(i) === v)
            }
            val lp = LinearLayout.LayoutParams(Ui.dp(96f), Ui.dp(96f))
            lp.rightMargin = Ui.dp(8f)
            row.addView(b, lp)
        }
        return row
    }

    // ---- Table ----

    /** One tile per seat (see Seats), placed by SeatLayout, plus the menu button where they meet. */
    private fun showTable() {
        showTable(GameState(players, startingLife))
        highRoll() // every new game and restart starts by picking who goes first
    }

    /** Also used to restore a saved game: no high roll here. */
    private fun showTable(g: GameState) {
        game = g
        players = g.players
        seats = Seats.of(players)
        table = SeatLayout(this, seats)
        table.setBackgroundColor(Ui.GROUND)
        for (p in 0 until players) table.addView(TileView(this, g, p, seats, colors, names))
        table.addView(menuButton())
        setContentView(table)
    }

    /** Child i < seats.length goes in seat i (GAP/2 inset); later children (popups) fill the table. */
    private class SeatLayout(ctx: Context, private val seats: Array<FloatArray>) : FrameLayout(ctx) {
        private val inset = Ui.dp(Ui.GAP) / 2

        override fun onMeasure(widthSpec: Int, heightSpec: Int) {
            super.onMeasure(widthSpec, heightSpec)
            val w = measuredWidth
            val h = measuredHeight
            var i = 0
            while (i < seats.size && i < childCount) {
                val s = seats[i]
                getChildAt(i).measure(
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.W] * w) - 2 * inset, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.H] * h) - 2 * inset, MeasureSpec.EXACTLY))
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
                val x = Math.round(s[Seats.X] * w) + inset
                val y = Math.round(s[Seats.Y] * h) + inset
                val v = getChildAt(i)
                v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
                i++
            }
        }
    }

    /**
     * Round button where the tiles meet (Seats.center), drawn over them: black, white ring, "•••".
     * It takes only touches inside its circle: everything else falls through to the tile below.
     */
    private fun menuButton(): View {
        val center = Seats.center(seats)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val white = Paint(Paint.ANTI_ALIAS_FLAG)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = Ui.GROUND
        white.color = Ui.TEXT
        ring.color = Ui.TEXT
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = Ui.dp(Ui.STROKE).toFloat()
        return object : View(this) {
            var cx = 0f
            var cy = 0f
            var r = 0f

            override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
                cx = center[0] * w
                cy = center[1] * h
                r = minOf(w, h) * 0.04f
            }

            override fun onDraw(c: Canvas) {
                c.drawCircle(cx, cy, r, fill)
                c.drawCircle(cx, cy, r - ring.strokeWidth / 2f, ring)
                for (i in -1..1) c.drawCircle(cx + i * r * 0.4f, cy, r * 0.09f, white)
            }

            override fun onTouchEvent(e: MotionEvent): Boolean {
                val dx = e.x - cx
                val dy = e.y - cy
                val inside = dx * dx + dy * dy <= r * r
                if (e.actionMasked == MotionEvent.ACTION_DOWN) return inside // false: tile gets it
                if (e.actionMasked == MotionEvent.ACTION_UP && inside) showMenu()
                return true
            }
        }
    }

    // ---- Menu ----

    /**
     * Game menu, fixed toward the bottom long side. Left: game actions, dice, system actions.
     * Right: last die result, normal and upside down so both long sides can read it.
     * Android Settings and exit start only on a long press.
     */
    private fun showMenu() {
        val panel = page()
        val overlay = popup(panel, 0, table.width, table.height)
        panel.addView(header(text("menu", Ui.TITLE, Ui.LIGHT, Ui.TEXT), overlay))

        val body = clear(LinearLayout.HORIZONTAL)
        panel.addView(body, weighted(false, 1f))
        val left = clear(LinearLayout.VERTICAL)
        body.addView(left, weighted(true, 3f))
        val divider = View(this)
        divider.setBackgroundColor(Ui.DIVIDER)
        val dl = LinearLayout.LayoutParams(Ui.dp(Ui.STROKE), -1)
        dl.rightMargin = Ui.dp(32f)
        dl.leftMargin = dl.rightMargin
        body.addView(divider, dl)
        val right = clear(LinearLayout.VERTICAL)
        body.addView(right, weighted(true, 1f)) // one number at a time: the buttons get the room

        val upside = resultBlock(right, true)
        val normal = resultBlock(right, false)

        left.addView(section("game"), spaced())
        var row = clear(LinearLayout.HORIZONTAL)
        left.addView(row)
        row.addView(action("new game", Icons.PLUS) { showSetup() })
        row.addView(action("restart", Icons.RESTART) { showTable() })
        row.addView(action("high roll", Icons.CROWN) {
            closePopup(overlay)
            highRoll()
        })

        left.addView(section("dice"), spaced())
        val dice = clear(LinearLayout.HORIZONTAL)
        left.addView(dice, LinearLayout.LayoutParams(-1, Ui.dp(100f)))
        val sides = intArrayOf(2, 4, 6, 8, 10, 12, 20) // 2 = coin
        val icons = arrayOf(Icons.COIN, Icons.D4, Icons.D6, Icons.D8, Icons.D10, Icons.D12, Icons.D20)
        for (i in sides.indices) {
            val n = sides[i]
            val label = if (n == 2) "coin" else "d$n"
            val die = tileButton(label, false)
            die.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(Ui.CAPTION).toFloat())
            die.typeface = Ui.MEDIUM
            die.setCompoundDrawables(null, Icons.drawable(icons[i], Ui.dp(40f), false), null, null)
            die.compoundDrawablePadding = Ui.dp(6f)
            die.setPadding(0, Ui.dp(14f), 0, Ui.dp(12f)) // air between the die and the button's edge
            die.setOnClickListener { v ->
                for (k in 0 until dice.childCount) select(dice.getChildAt(k) as TextView, dice.getChildAt(k) === v)
                val roll = 1 + random.nextInt(n)
                // "6." and "9." as on real dice: the upside-down copy must not read as the other one
                val value = if (n == 2) (if (roll == 1) "heads" else "tails")
                    else if (roll == 6 || roll == 9) "$roll." else roll.toString()
                showResult(upside, label, value)
                showResult(normal, label, value)
            }
            val lp = weighted(true, 1f)
            lp.rightMargin = Ui.dp(8f)
            dice.addView(die, lp)
        }

        left.addView(section("system"), spaced())
        row = clear(LinearLayout.HORIZONTAL)
        left.addView(row)
        row.addView(holdAction("android settings", Icons.COG, Intent(Settings.ACTION_SETTINGS)))
        row.addView(holdAction("exit to launcher", Icons.EXIT, otherLauncher()))
        row.addView(action("reset all", Icons.BIN) {
            confirm("reset everything?",
                "Names, colors, counters and results are deleted, and the game ends. This cannot be undone.",
                "reset") { resetAll() }
        })

        // Signature at the bottom left, apart from the actions: mascot head, its name, the app.
        left.addView(View(this), weighted(false, 1f))
        row = clear(LinearLayout.HORIZONTAL)
        row.gravity = Gravity.CENTER_VERTICAL
        left.addView(row)
        row.addView(Mascot(this, false), LinearLayout.LayoutParams(Ui.dp(72f), Ui.dp(72f)))
        val sign = clear(LinearLayout.VERTICAL)
        val gl = LinearLayout.LayoutParams(-2, -2)
        gl.leftMargin = Ui.dp(16f)
        row.addView(sign, gl)
        sign.addView(text(Mascot.NAME, Ui.BODY, Ui.REGULAR, Ui.TEXT))
        sign.addView(text("mtg launcher", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM))
        sign.addView(text("v" + versionName(), Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM))
    }

    /** versionName from the manifest (the one place to bump it, with versionCode). */
    private fun versionName(): String? =
        try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: PackageManager.NameNotFoundException) {
            "?" // ponytail: cannot happen for our own package
        }

    /** Back to a fresh install: default seats, setup choices and no game; ends on the setup screen. */
    private fun resetAll() {
        players = DEFAULT_PLAYERS
        startingLife = DEFAULT_LIFE
        for (i in colors.indices) {
            colors[i] = Ui.PLAYER[i]
            names[i] = null
        }
        prefs.edit().clear().apply()
        showSetup()
    }

    /** Caption + big value, aligned to the bottom (upside down: to the top, facing the far side). */
    private fun resultBlock(parent: LinearLayout, upsideDown: Boolean): Array<TextView> {
        val block = clear(LinearLayout.VERTICAL)
        block.gravity = Gravity.BOTTOM
        if (upsideDown) block.rotation = 180f
        val caption = text("", Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM)
        val value = text("", 160f, Ui.THIN, Ui.TEXT)
        value.setSingleLine()
        block.addView(caption)
        block.addView(value)
        parent.addView(block, weighted(false, 1f))
        return arrayOf(caption, value)
    }

    private fun showResult(block: Array<TextView>, caption: String, value: String) {
        block[0].text = caption
        block[1].text = value
        // "tails" fits the narrow column
        block[1].setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(if (value.length > 3) 64f else 160f).toFloat())
    }

    /** Icon in a ring with its label under it. */
    private fun action(label: String, icon: Path, click: View.OnClickListener?): TextView {
        val t = text(label, Ui.BODY, Ui.REGULAR, Ui.TEXT)
        t.gravity = Gravity.CENTER
        t.setCompoundDrawables(null, Icons.drawable(icon, Ui.dp(80f), true), null, null)
        t.compoundDrawablePadding = Ui.dp(8f)
        t.setPadding(0, 0, Ui.dp(40f), 0)
        if (click != null) t.setOnClickListener(click)
        return t
    }

    /**
     * Any Home app but this one: that app directly when it is the only one, else Android's chooser
     * (on Android 6 it lists this app too). Null when there is none.
     */
    private fun otherLauncher(): Intent? {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        var only: Intent? = null
        var others = 0
        for (r in packageManager.queryIntentActivities(home, 0)) {
            if (r.activityInfo.packageName == packageName) continue
            others++
            only = Intent(home).setClassName(r.activityInfo.packageName, r.activityInfo.name)
        }
        return if (others == 0) null else if (others == 1) only else Intent.createChooser(home, "launcher")
    }

    /** Leaves the kiosk: only a long press starts the intent (null: "not available"); the caption says so. */
    private fun holdAction(label: String, icon: Path, intent: Intent?): LinearLayout {
        val box = clear(LinearLayout.VERTICAL)
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.setPadding(0, 0, Ui.dp(40f), 0)
        val t = action(label, icon, null)
        t.setPadding(0, 0, 0, 0)
        val caption = text("hold to open", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM)
        t.setOnLongClickListener {
            try {
                if (intent == null) throw ActivityNotFoundException()
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: ActivityNotFoundException) {
                caption.text = "not available"
            }
            true
        }
        box.addView(t)
        box.addView(caption)
        return box
    }

    /** Picks who starts and crowns that tile (a d20 each with tie rerolls gives the same odds). */
    private fun highRoll() {
        val starter = random.nextInt(players)
        for (p in 0 until players) (table.getChildAt(p) as TileView).setStarter(p == starter)
    }

    /** Called on any life change: the crown has done its job. */
    fun clearStarter() {
        for (p in 0 until players) (table.getChildAt(p) as TileView).setStarter(false)
    }

    // ---- Keypad ----

    /**
     * Keypad to set life directly, rotated toward the tile's player. OK applies the difference
     * through the tile (so the temporary delta shows it); empty OK or cancel keep the old value.
     */
    fun showKeypad(tile: TileView) {
        val pad = linear(LinearLayout.VERTICAL)
        val size = (minOf(table.width, table.height) * 0.85f).toInt()
        val overlay = popup(pad, tile.rotation(), size, size)
        val textPx = size / 6f * 0.45f

        val digits = StringBuilder()
        val display = sized(text(tile.life().toString(), 0f, Ui.THIN, Ui.TEXT_DIM), textPx * 1.6f)
        display.gravity = Gravity.CENTER
        pad.addView(display, cell(false))

        val keys = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "<")
        for (r in 0 until 4) {
            val row = linear(LinearLayout.HORIZONTAL)
            for (k in r * 3 until r * 3 + 3) {
                val key = keys[k]
                val b = sized(tileButton(key, false), textPx)
                b.typeface = Ui.LIGHT
                b.setOnClickListener {
                    if (key == "C") digits.setLength(0)
                    else if (key == "<") { if (digits.isNotEmpty()) digits.setLength(digits.length - 1) }
                    else if (digits.length < 3) digits.append(key)
                    val empty = digits.isEmpty()
                    display.text = if (empty) tile.life().toString() else digits
                    display.setTextColor(if (empty) Ui.TEXT_DIM else Ui.TEXT) // dim = current value
                }
                row.addView(b, cell(true))
            }
            pad.addView(row, cell(false))
        }

        val actions = linear(LinearLayout.HORIZONTAL)
        val cancel = sized(outlined("cancel"), textPx * 0.7f)
        cancel.setOnClickListener { closePopup(overlay) }
        val ok = sized(tileButton("ok", true), textPx * 0.7f)
        ok.setOnClickListener {
            if (digits.isNotEmpty()) tile.applyLife(digits.toString().toInt() - tile.life())
            closePopup(overlay)
        }
        actions.addView(cancel, cell(true))
        actions.addView(ok, cell(true))
        pad.addView(actions, cell(false))
    }

    // ---- Player screen ----

    /**
     * Player screen, full screen, rotated toward the tile's player. Two tabs (pivot headers):
     * "game": commander damage map (own commander included; left half of a seat -1, right half +1,
     * hold ±10) with the markers in a column beside it; "player": name and color.
     * Kill/revive and close stay in the header. ponytail: one markers column; a second fits later.
     */
    fun showPlayer(tile: TileView) {
        val game = game!!
        val p = tile.player()
        val sideways = tile.rotation() == 90 || tile.rotation() == 270
        val w = if (sideways) table.height else table.width
        val h = if (sideways) table.width else table.height
        val portrait = w < h
        val panel = page()
        val overlay = popup(panel, tile.rotation(), w, h)

        // Header: name line (color square + name), pivot headers under it; kill on the right.
        val top = clear(LinearLayout.HORIZONTAL)
        top.gravity = Gravity.CENTER_VERTICAL
        val titles = clear(LinearLayout.VERTICAL)
        top.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        val nameLine = clear(LinearLayout.HORIZONTAL)
        nameLine.gravity = Gravity.CENTER_VERTICAL
        titles.addView(nameLine)
        val square = View(this)
        square.setBackgroundColor(colors[p])
        val sq = LinearLayout.LayoutParams(Ui.dp(20f), Ui.dp(20f))
        sq.rightMargin = Ui.dp(10f)
        nameLine.addView(square, sq)
        val nameText = text(displayName(p), Ui.SECTION, Ui.REGULAR, Ui.TEXT)
        nameLine.addView(nameText)
        val pivots = clear(LinearLayout.HORIZONTAL)
        titles.addView(pivots)
        val gameTab = text("game", Ui.PIVOT, Ui.LIGHT, Ui.TEXT)
        val playerTab = text("player", Ui.PIVOT, Ui.LIGHT, Ui.TEXT_DIM)
        pivots.addView(gameTab)
        val pl = LinearLayout.LayoutParams(-2, -2)
        pl.leftMargin = Ui.dp(32f)
        pivots.addView(playerTab, pl)
        val kill = outlined(if (game.killed[p]) "revive" else "kill")
        kill.setCompoundDrawables(Icons.drawable(Icons.SKULL, Ui.dp(26f), false), null, null, null)
        kill.compoundDrawablePadding = Ui.dp(10f)
        kill.setPadding(Ui.dp(20f), 0, Ui.dp(20f), 0)
        kill.setOnClickListener {
            game.setKilled(p, !game.killed[p])
            kill.text = if (game.killed[p]) "revive" else "kill"
            tile.refresh()
        }
        val kl = LinearLayout.LayoutParams(-2, Ui.dp(60f))
        kl.rightMargin = Ui.dp(Ui.MARGIN)
        top.addView(kill, kl)
        panel.addView(header(top, overlay))

        val pages = FrameLayout(this)
        val pgl = weighted(false, 1f)
        pgl.topMargin = Ui.dp(Ui.MARGIN)
        panel.addView(pages, pgl)
        val gamePage = clear(if (portrait) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL)
        val playerPage = clear(LinearLayout.VERTICAL)
        playerPage.visibility = View.GONE
        pages.addView(gamePage, FrameLayout.LayoutParams(-1, -1))
        pages.addView(playerPage, FrameLayout.LayoutParams(-1, -1))
        gameTab.setOnClickListener {
            showTab(gamePage, playerPage, gameTab, playerTab)
            kill.visibility = View.VISIBLE // kill belongs to the game, not to the look
        }
        playerTab.setOnClickListener {
            showTab(playerPage, gamePage, playerTab, gameTab)
            kill.visibility = View.GONE
        }

        // ---- game tab: map + markers column ----
        val map = SeatMap(game, p, tile.rotation(), seats, colors, names, true)
        val mapView = object : View(this) {
            override fun onSizeChanged(vw: Int, vh: Int, ow: Int, oh: Int) {
                map.layout(0f, 0f, vw.toFloat(), vh.toFloat())
            }

            override fun onDraw(c: Canvas) {
                map.draw(c)
            }

            // Same as the tile: tap a button ±1, hold it ±10 every LONG_PRESS_MS.
            var src = 0
            var step = 0
            var held = false
            val repeat = object : Runnable {
                override fun run() {
                    held = true
                    damage(10 * step)
                    postDelayed(this, TileView.LONG_PRESS_MS.toLong())
                }
            }

            fun damage(d: Int) {
                val before = game.life[p]
                game.changeCommander(p, src, d)
                tile.lifeChanged(game.life[p] - before)
                tile.refresh() // mini map, even when life did not change (damage already 0)
                map.update()
                invalidate()
            }

            override fun onTouchEvent(e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        src = map.seatAt(e.x, e.y)
                        step = if (src < 0) 0 else map.buttonAt(src, e.x, e.y)
                        held = false
                        if (step != 0) postDelayed(repeat, TileView.LONG_PRESS_MS.toLong())
                    }
                    MotionEvent.ACTION_UP -> {
                        removeCallbacks(repeat)
                        if (step != 0 && !held) damage(step)
                    }
                    MotionEvent.ACTION_CANCEL -> removeCallbacks(repeat)
                }
                return true
            }
        }
        gamePage.addView(mapView, weighted(!portrait, 1f))

        val markers = clear(if (portrait) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL)
        val mkl = if (portrait) LinearLayout.LayoutParams(-1, Ui.dp(104f))
            else LinearLayout.LayoutParams(Ui.dp(170f), -1)
        if (portrait) mkl.topMargin = Ui.dp(Ui.MARGIN) else mkl.leftMargin = Ui.dp(Ui.MARGIN)
        gamePage.addView(markers, mkl)
        val labels = arrayOf("monarch", "initiative", "ascend", "poison", "exp", "tax")
        val icons = arrayOf(Icons.CROWN, Icons.DOOR, Icons.CITY, Icons.POISON, Icons.EXP, Icons.TAX)
        val cells = Array(labels.size) { Marker(labels[it], icons[it]) }
        val showAll = {
            cells[0].show(game.monarch == p, 0)
            cells[1].show(game.initiative == p, 0)
            cells[2].show(game.ascended[p], 0)
            cells[3].show(game.poison[p] > 0, game.poison[p])
            cells[4].show(game.experience[p] > 0, game.experience[p])
            cells[5].show(game.tax[p] > 0, game.tax[p])
        }
        for (i in labels.indices) {
            // Toggles: monarch and initiative have one holder (taking one clears every other
            // tile), ascend is per player. Counters: tap +1 (tax +2), "−" beside the value.
            cells[i].root.setOnClickListener {
                if (i == 0) game.toggleMonarch(p)
                else if (i == 1) game.toggleInitiative(p)
                else if (i == 2) game.toggleAscended(p)
                else count(p, i, 1)
                showAll()
                for (q in 0 until players) (table.getChildAt(q) as TileView).refresh()
            }
            cells[i].minus.setOnClickListener {
                count(p, i, -1)
                showAll()
                tile.refresh()
            }
            val lp = weighted(portrait, 1f)
            if (i < labels.size - 1) { if (portrait) lp.rightMargin = Ui.dp(8f) else lp.bottomMargin = Ui.dp(8f) }
            markers.addView(cells[i].root, lp)
        }
        showAll()

        // ---- player tab: name + presets with the mascot in the player's color beside, custom strip below ----
        val look = clear(LinearLayout.HORIZONTAL)
        playerPage.addView(look)
        val form = clear(LinearLayout.VERTICAL)
        look.addView(form)
        val mascot = Mascot(this, true)
        mascot.setBody(colors[p])
        val mal = weighted(true, 1f)
        mal.leftMargin = Ui.dp(Ui.PAGE)
        look.addView(mascot, mal)
        form.addView(section("name"), spaced())
        val name = EditText(this)
        name.setText(names[p] ?: "")
        name.hint = "player ${p + 1}"
        name.setSingleLine()
        name.setTextColor(Ui.GROUND)
        name.setHintTextColor(0xFF606060.toInt())
        name.typeface = Ui.REGULAR
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(Ui.BODY).toFloat())
        name.setBackgroundColor(Ui.FIELD)
        name.setPadding(Ui.dp(12f), 0, Ui.dp(12f), 0)
        name.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(12))
        name.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, a: Int, b: Int, c: Int) { }
            override fun onTextChanged(s: CharSequence, a: Int, b: Int, c: Int) { }
            override fun afterTextChanged(s: Editable) {
                val t = s.toString().trim { it <= ' ' }.lowercase(Locale.getDefault())
                names[p] = if (t.isEmpty()) null else t
                nameText.text = displayName(p)
                for (q in 0 until players) (table.getChildAt(q) as TileView).refresh() // mini maps too
                mapView.invalidate()
            }
        })
        form.addView(name, LinearLayout.LayoutParams(Ui.dp(400f), Ui.dp(56f)))

        form.addView(section("color"), spaced())
        val ring = Ui.dp(4f)
        val size = Ui.dp(72f)
        val gap = Ui.dp(12f)
        val perRow = 6
        val swatches = Array(Ui.PLAYER.size) { GradientDrawable() }
        lateinit var strip: HueStrip // set below: the strip and the swatches ring each other's pick
        fun pick(color: Int) {
            colors[p] = color
            square.setBackgroundColor(color)
            mascot.setBody(color)
            for (k in Ui.PLAYER.indices) swatches[k].setStroke(if (Ui.PLAYER[k] == color) ring else 0, Ui.TEXT)
            strip.show(color)
            for (k in 0 until players) table.getChildAt(k).invalidate() // mini maps too
            mapView.invalidate()
        }
        var swatchRow: LinearLayout? = null
        for (i in Ui.PLAYER.indices) {
            val color = Ui.PLAYER[i]
            if (i % perRow == 0) {
                swatchRow = clear(LinearLayout.HORIZONTAL)
                form.addView(swatchRow, LinearLayout.LayoutParams(-2, -2))
            }
            swatches[i].setColor(color)
            swatches[i].setStroke(if (color == colors[p]) ring else 0, Ui.TEXT) // white ring = chosen
            val swatch = View(this)
            swatch.background = swatches[i]
            swatch.setOnClickListener { pick(color) }
            val lp = LinearLayout.LayoutParams(size, size)
            lp.bottomMargin = gap
            lp.rightMargin = gap
            swatchRow!!.addView(swatch, lp)
        }

        playerPage.addView(section("custom"), spaced())
        strip = object : HueStrip(this@MainActivity) {
            override fun onPick(color: Int) {
                pick(color)
            }
        }
        strip.show(colors[p])
        playerPage.addView(strip, LinearLayout.LayoutParams(-1, Ui.dp(56f))) // the page's full width
    }

    private fun displayName(p: Int): String = names[p] ?: "player ${p + 1}"

    /** Counter k (3 poison, 4 experience, 5 commander tax: steps of 2) moved by d steps. */
    private fun count(p: Int, k: Int, d: Int) {
        val game = game!!
        if (k == 3) game.changePoison(p, d)
        else if (k == 4) game.changeExperience(p, d)
        else game.changeTax(p, 2 * d)
    }

    private fun showTab(show: View, hide: View, on: TextView, off: TextView) {
        show.visibility = View.VISIBLE
        hide.visibility = View.GONE
        on.setTextColor(Ui.TEXT)
        off.setTextColor(Ui.TEXT_DIM)
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(table.windowToken, 0)
    }

    /**
     * Marker cell: icon with the value beside it (hidden at 0) and a small "−" after the value,
     * label under. On (toggle on, or counter above 0): white with black content.
     */
    private inner class Marker(name: String, path: Path) {
        val root = clear(LinearLayout.VERTICAL)
        val icon: Drawable
        val value: TextView
        val label: TextView
        val minus: TextView

        init {
            root.gravity = Gravity.CENTER
            val row = clear(LinearLayout.HORIZONTAL)
            row.gravity = Gravity.CENTER // the row is full width: center icon, value and "−"
            val iconView = View(this@MainActivity)
            icon = Icons.drawable(path, Ui.dp(30f), false)
            iconView.background = icon
            row.addView(iconView, LinearLayout.LayoutParams(Ui.dp(30f), Ui.dp(30f)))
            value = text("", 30f, Ui.LIGHT, Ui.TEXT)
            val vl = LinearLayout.LayoutParams(-2, -2)
            vl.leftMargin = Ui.dp(10f)
            row.addView(value, vl)
            minus = roundButton("−")
            val ml = LinearLayout.LayoutParams(Ui.dp(36f), Ui.dp(36f))
            ml.leftMargin = Ui.dp(10f)
            row.addView(minus, ml)
            root.addView(row)
            label = text(name, Ui.CAPTION, Ui.MEDIUM, Ui.TEXT)
            val ll = LinearLayout.LayoutParams(-2, -2)
            ll.topMargin = Ui.dp(8f)
            root.addView(label, ll)
        }

        fun show(on: Boolean, count: Int) {
            val fg = if (on) Ui.GROUND else Ui.TEXT
            root.setBackgroundColor(if (on) Ui.TEXT else Ui.SURFACE)
            icon.setTint(fg)
            value.setTextColor(fg)
            label.setTextColor(fg)
            value.text = count.toString()
            value.visibility = if (count > 0) View.VISIBLE else View.GONE
            minus.visibility = if (count > 0) View.VISIBLE else View.GONE
            minus.setTextColor(fg)
            (minus.background as GradientDrawable).setStroke(Ui.dp(Ui.STROKE), fg)
        }
    }

    // ---- Popups ----

    /**
     * Scrim over the table with content centered and rotated. w/h are in the rotated frame:
     * for 90/270 they may exceed the table's unrotated size. A tap on the scrim closes it.
     */
    private fun popup(content: View, rotation: Int, w: Int, h: Int): FrameLayout {
        val overlay = FrameLayout(this)
        overlay.setBackgroundColor(Ui.SCRIM)
        overlay.setOnClickListener { closePopup(overlay) }
        content.isClickable = true // taps on the content must not reach the overlay
        content.rotation = rotation.toFloat()
        overlay.addView(content, FrameLayout.LayoutParams(w, h, Gravity.CENTER))
        table.addView(overlay)
        return overlay
    }

    /**
     * Metro message dialog: a full-width SURFACE band across the middle of the scrim, title and
     * message on the left, buttons on the right (cancel outlined, the action filled). Only for
     * actions that cannot be undone. Cancel, or a tap on the scrim, closes it.
     */
    private fun confirm(title: String, message: String, action: String, onConfirm: Runnable) {
        val band = linear(LinearLayout.VERTICAL)
        band.setBackgroundColor(Ui.SURFACE)
        val pad = Ui.dp(Ui.PAGE)
        band.setPadding(pad * 2, pad, pad * 2, pad)
        val overlay = popup(band, 0, table.width, -2)
        band.addView(text(title, Ui.TITLE, Ui.LIGHT, Ui.TEXT))
        val body = text(message, Ui.BODY, Ui.REGULAR, Ui.TEXT_DIM)
        body.setLineSpacing(0f, 1.3f)
        val bl = LinearLayout.LayoutParams(-1, -2)
        bl.topMargin = Ui.dp(Ui.MARGIN)
        band.addView(body, bl)
        val buttons = clear(LinearLayout.HORIZONTAL)
        buttons.gravity = Gravity.RIGHT
        val rl = LinearLayout.LayoutParams(-1, -2)
        rl.topMargin = Ui.dp(Ui.PAGE)
        band.addView(buttons, rl)
        val cancel = outlined("cancel")
        cancel.setOnClickListener { closePopup(overlay) }
        val ok = tileButton(action, true)
        ok.setOnClickListener {
            closePopup(overlay)
            onConfirm.run()
        }
        val cl = LinearLayout.LayoutParams(Ui.dp(200f), Ui.dp(64f))
        cl.rightMargin = Ui.dp(16f)
        buttons.addView(cancel, cl)
        buttons.addView(ok, LinearLayout.LayoutParams(Ui.dp(200f), Ui.dp(64f)))
    }

    /** Removes a popup; also hides the keyboard if the name field opened it. */
    private fun closePopup(overlay: View) {
        val ime = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        ime.hideSoftInputFromWindow(table.windowToken, 0)
        table.removeView(overlay)
        hideBars()
    }

    /** Full-screen popup page: transparent (the scrim shows), PAGE padding. */
    private fun page(): LinearLayout {
        val l = clear(LinearLayout.VERTICAL)
        val pad = Ui.dp(Ui.PAGE)
        l.setPadding(pad, Ui.dp(Ui.MARGIN), pad, pad)
        return l
    }

    /** Title on the left, close (×) in a ring on the right. */
    private fun header(title: View, overlay: View): LinearLayout {
        val row = clear(LinearLayout.HORIZONTAL)
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(title, LinearLayout.LayoutParams(0, -2, 1f)) // own height: descenders not cut
        val close = View(this)
        close.background = Icons.drawable(Icons.CLOSE, Ui.dp(60f), true)
        close.setOnClickListener { closePopup(overlay) }
        row.addView(close, LinearLayout.LayoutParams(Ui.dp(60f), Ui.dp(60f)))
        return row
    }

    // ---- Widgets from tokens ----

    private fun text(s: String, sizeDp: Float, face: Typeface, color: Int): TextView {
        val t = TextView(this)
        t.text = s
        t.setTextColor(color)
        t.typeface = face
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(sizeDp).toFloat())
        t.includeFontPadding = false
        return t
    }

    private fun sized(t: TextView, px: Float): TextView {
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
        return t
    }

    private fun section(s: String): TextView = text(s, Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM)

    /** Flat square button: white with black text when selected, SURFACE otherwise. */
    private fun tileButton(s: String, selected: Boolean): TextView {
        val t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT)
        t.gravity = Gravity.CENTER
        select(t, selected)
        return t
    }

    private fun select(t: TextView, selected: Boolean) {
        t.setBackgroundColor(if (selected) Ui.TEXT else Ui.SURFACE)
        t.setTextColor(if (selected) Ui.GROUND else Ui.TEXT)
        for (d in t.compoundDrawables) d?.setTint(if (selected) Ui.GROUND else Ui.TEXT)
    }

    /** Secondary button: white outline, no fill. */
    private fun outlined(s: String): TextView {
        val t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT)
        t.gravity = Gravity.CENTER
        val g = GradientDrawable()
        g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT)
        t.background = g
        return t
    }

    /** Small round −/+ button with a white ring. */
    private fun roundButton(s: String): TextView {
        val t = text(s, 28f, Ui.LIGHT, Ui.TEXT)
        t.gravity = Gravity.CENTER
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT)
        t.background = g
        return t
    }

    /** Section header spacing: some air above, a little below. */
    private fun spaced(): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(-2, -2)
        lp.topMargin = Ui.dp(Ui.MARGIN)
        lp.bottomMargin = Ui.dp(12f)
        return lp
    }

    private fun weighted(horizontal: Boolean, weight: Float): LinearLayout.LayoutParams =
        if (horizontal) LinearLayout.LayoutParams(0, -1, weight)
        else LinearLayout.LayoutParams(-1, 0, weight)

    /** Keypad cell: equal share with a GAP around. */
    private fun cell(horizontal: Boolean): LinearLayout.LayoutParams {
        val lp = weighted(horizontal, 1f)
        val g = Ui.dp(Ui.GAP)
        lp.setMargins(g, g, g, g)
        return lp
    }

    /** Black layout (screens, keypad). */
    private fun linear(orientation: Int): LinearLayout {
        val l = clear(orientation)
        l.setBackgroundColor(Ui.GROUND)
        return l
    }

    /** Transparent layout (inside full-screen popups: the scrim shows through). */
    private fun clear(orientation: Int): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = orientation
        return l
    }

    private companion object {
        const val DEFAULT_PLAYERS = 4
        const val DEFAULT_LIFE = 40
    }
}
