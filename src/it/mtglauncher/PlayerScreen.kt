package it.mtglauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

// ---- Player screen ----

/**
 * Player screen, full screen, rotated toward the tile's player. Two tabs (pivot headers):
 * "game": commander damage map (own commander included; left half of a seat -1, right half +1,
 * hold ±10) with the markers in a column beside it; "player": name and color.
 * Kill/revive and close stay in the header. ponytail: one markers column; a second fits later.
 */
internal fun MainActivity.showPlayer(tile: TileView) {
    val p = tile.player()
    val sideways = tile.rotation() == 90 || tile.rotation() == 270
    val w = if (sideways) table.height else table.width
    val h = if (sideways) table.width else table.height
    val portrait = w < h
    val panel = page()
    val overlay = popup(panel, tile.rotation(), w, h)

    val top = playerHeader(tile)
    panel.addView(header(top.view, overlay))

    val pages = FrameLayout(this)
    val pgl = weighted(false, 1f)
    pgl.topMargin = Ui.dp(Ui.MARGIN)
    panel.addView(pages, pgl)

    // ---- game tab: map + markers column ----
    val gamePage = clear(if (portrait) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL)
    val map = damageMap(tile)
    gamePage.addView(map, weighted(!portrait, 1f))
    val mkl = if (portrait) LinearLayout.LayoutParams(-1, Ui.dp(190f)) // two rows of cells
        else LinearLayout.LayoutParams(Ui.dp(170f), -1)
    if (portrait) mkl.topMargin = Ui.dp(Ui.MARGIN) else mkl.leftMargin = Ui.dp(Ui.MARGIN)
    gamePage.addView(markerColumn(tile, portrait), mkl)

    val playerPage = lookPage(
        p,
        onName = {
            top.name.text = displayName(p)
            for (q in 0 until store.players) (table.getChildAt(q) as TileView).refresh() // mini maps too
            map.invalidate()
        },
        onColor = { color ->
            top.square.setBackgroundColor(color)
            for (k in 0 until store.players) table.getChildAt(k).invalidate() // mini maps too
            map.invalidate()
        })

    playerPage.visibility = View.GONE
    pages.addView(gamePage, FrameLayout.LayoutParams(-1, -1))
    pages.addView(playerPage, FrameLayout.LayoutParams(-1, -1))
    top.gameTab.setOnClickListener {
        showTab(gamePage, playerPage, top.gameTab, top.playerTab)
        top.kill.visibility = View.VISIBLE // kill belongs to the game, not to the look
    }
    top.playerTab.setOnClickListener {
        showTab(playerPage, gamePage, top.playerTab, top.gameTab)
        top.kill.visibility = View.GONE
    }
}

/** The header row and the parts of it that change while the screen is open. */
private class PlayerHeader(
    val view: View, val square: View, val name: TextView,
    val gameTab: TextView, val playerTab: TextView, val kill: TextView,
)

/** Name line (color square + name), pivot headers under it; kill on the right. */
private fun MainActivity.playerHeader(tile: TileView): PlayerHeader {
    val game = tile.game
    val p = tile.player()
    val top = clear(LinearLayout.HORIZONTAL)
    top.gravity = Gravity.CENTER_VERTICAL
    val titles = clear(LinearLayout.VERTICAL)
    top.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
    val nameLine = clear(LinearLayout.HORIZONTAL)
    nameLine.gravity = Gravity.CENTER_VERTICAL
    titles.addView(nameLine)
    val square = View(this)
    square.setBackgroundColor(store.colors[p])
    val sq = LinearLayout.LayoutParams(Ui.dp(20f), Ui.dp(20f))
    sq.rightMargin = Ui.dp(10f)
    nameLine.addView(square, sq)
    val nameText = text(displayName(p), Ui.SECTION, Ui.REGULAR, Ui.TEXT)
    nameLine.addView(nameText)
    val pivots = clear(LinearLayout.HORIZONTAL)
    titles.addView(pivots)
    val gameTab = text("game", Ui.PIVOT, Ui.REGULAR, Ui.TEXT)
    val playerTab = text("player", Ui.PIVOT, Ui.REGULAR, Ui.TEXT_DIM)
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
    return PlayerHeader(top, square, nameText, gameTab, playerTab, kill)
}

/** Commander damage taken by the tile's player, per seat: the big map. */
private fun MainActivity.damageMap(tile: TileView): View {
    val game = tile.game
    val p = tile.player()
    val map = SeatMap(game, p, tile.rotation(), seats, store.colors, store.names, true)
    return object : View(this) {
        override fun onSizeChanged(vw: Int, vh: Int, ow: Int, oh: Int) {
            map.layout(0f, 0f, vw.toFloat(), vh.toFloat())
        }

        override fun onDraw(c: Canvas) {
            map.draw(c)
        }

        // Same as the tile: tap a button ±1, hold it ±10 every LONG_PRESS_MS.
        var src: Int? = null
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
            val source = src ?: return
            val before = game.life[p]
            game.changeCommander(p, source, d)
            tile.lifeChanged(game.life[p] - before)
            tile.refresh() // mini map, even when life did not change (damage already 0)
            map.update()
            invalidate()
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    src = map.seatAt(e.x, e.y)
                    step = src?.let { map.buttonAt(it, e.x, e.y) } ?: 0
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
}

/** Monarch, initiative, ascend and the counters, beside the map (under it in portrait). */
private fun MainActivity.markerColumn(tile: TileView, portrait: Boolean): View {
    val game = tile.game
    val p = tile.player()
    // Portrait (side seats): two rows of three, a counting cell needs the width.
    val markers = clear(LinearLayout.VERTICAL)
    var line = markers
    val labels = arrayOf("monarch", "initiative", "ascend", "poison", "exp", "tax")
    val icons = arrayOf(Icons.CROWN, Icons.DOOR, Icons.CITY, Icons.POISON, Icons.EXP, Icons.TAX)
    val cells = Array(labels.size) { Marker(this, labels[it], icons[it]) }
    val showAll = {
        cells[0].show(game.monarch == p, 0)
        cells[1].show(game.initiative == p, 0)
        cells[2].show(game.ascended[p], 0)
        cells[3].show(false, game.poison[p])
        cells[4].show(false, game.experience[p])
        cells[5].show(false, game.tax[p])
    }
    for (i in labels.indices) {
        // Toggles: monarch and initiative have one holder (taking one clears every other
        // tile), ascend is per player. Counters: tap +1 (tax +2), "−" strip on the right.
        cells[i].root.setOnClickListener {
            if (i == 0) game.toggleMonarch(p)
            else if (i == 1) game.toggleInitiative(p)
            else if (i == 2) game.toggleAscended(p)
            else game.count(p, i, 1)
            showAll()
            for (q in 0 until store.players) (table.getChildAt(q) as TileView).refresh()
        }
        cells[i].minus.setOnClickListener {
            game.count(p, i, -1)
            showAll()
            tile.refresh()
        }
        if (portrait && i % 3 == 0) {
            line = clear(LinearLayout.HORIZONTAL)
            val rl = weighted(false, 1f)
            if (i > 0) rl.topMargin = Ui.dp(8f)
            markers.addView(line, rl)
        }
        val lp = weighted(portrait, 1f)
        if (portrait) { if (i % 3 > 0) lp.leftMargin = Ui.dp(8f) }
        else if (i > 0) lp.topMargin = Ui.dp(8f)
        line.addView(cells[i].root, lp)
    }
    showAll()
    return markers
}

/** Player tab: name + presets with the mascot in the player's color beside, custom strip below. */
private fun MainActivity.lookPage(p: Int, onName: () -> Unit, onColor: (Int) -> Unit): View {
    val playerPage = clear(LinearLayout.VERTICAL)
    val look = clear(LinearLayout.HORIZONTAL)
    playerPage.addView(look)
    val form = clear(LinearLayout.VERTICAL)
    look.addView(form)
    val mascot = Mascot(this, true)
    mascot.setBody(store.colors[p])
    val mal = weighted(true, 1f)
    mal.leftMargin = Ui.dp(Ui.PAGE)
    look.addView(mascot, mal)
    form.addView(section("name"), spaced())
    form.addView(nameField(p, onName), LinearLayout.LayoutParams(Ui.dp(400f), Ui.dp(56f)))

    form.addView(section("color"), spaced())
    val ring = Ui.dp(4f)
    val size = Ui.dp(72f)
    val gap = Ui.dp(12f)
    val perRow = 6
    val swatches = Array(Ui.PLAYER.size) { GradientDrawable() }
    lateinit var strip: HueStrip // set below: the strip and the swatches ring each other's pick
    fun pick(color: Int) {
        store.colors[p] = color
        mascot.setBody(color)
        for (k in Ui.PLAYER.indices) swatches[k].setStroke(if (Ui.PLAYER[k] == color) ring else 0, Ui.TEXT)
        strip.show(color)
        onColor(color)
    }
    for (indices in Ui.PLAYER.indices.chunked(perRow)) {
        val swatchRow = clear(LinearLayout.HORIZONTAL)
        form.addView(swatchRow, LinearLayout.LayoutParams(-2, -2))
        for (i in indices) {
            val color = Ui.PLAYER[i]
            swatches[i].setColor(color)
            swatches[i].setStroke(if (color == store.colors[p]) ring else 0, Ui.TEXT) // white ring = chosen
            val swatch = View(this)
            swatch.background = swatches[i]
            swatch.setOnClickListener { pick(color) }
            val lp = LinearLayout.LayoutParams(size, size)
            lp.bottomMargin = gap
            lp.rightMargin = gap
            swatchRow.addView(swatch, lp)
        }
    }

    playerPage.addView(section("custom"), spaced())
    strip = HueStrip(this) { pick(it) }
    strip.show(store.colors[p])
    playerPage.addView(strip, LinearLayout.LayoutParams(-1, Ui.dp(56f))) // the page's full width
    return playerPage
}

private fun MainActivity.nameField(p: Int, onChange: () -> Unit): EditText {
    val name = EditText(this)
    name.setText(store.names[p] ?: "")
    name.hint = defaultName(p)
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
            store.names[p] = if (t.isEmpty()) null else t
            onChange()
        }
    })
    return name
}

private fun MainActivity.displayName(p: Int): String = store.names[p] ?: defaultName(p)

/** Counter k (3 poison, 4 experience, 5 commander tax: steps of 2) moved by d steps. */
private fun GameState.count(p: Int, k: Int, d: Int) {
    if (k == 3) changePoison(p, d)
    else if (k == 4) changeExperience(p, d)
    else changeTax(p, 2 * d)
}

private fun MainActivity.showTab(show: View, hide: View, on: TextView, off: TextView) {
    show.visibility = View.VISIBLE
    hide.visibility = View.GONE
    on.setTextColor(Ui.TEXT)
    off.setTextColor(Ui.TEXT_DIM)
    (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(table.windowToken, 0)
}

/**
 * Marker cell: icon over its label. A toggle that is on is white with black content. A counter
 * above 0 adds its value and a full-height "−" strip on the right.
 */
private class Marker(ctx: Context, name: String, path: Path) {
    val root = ctx.clear(LinearLayout.HORIZONTAL)
    private val icon = Icons.drawable(path, Ui.dp(30f), false)
    private val label = ctx.text(name, Ui.CAPTION, Ui.BOLD, Ui.TEXT)
    private val value = ctx.text("", 34f, Ui.BOLD, Ui.TEXT)
    private val edge = View(ctx) // black line before the strip
    val minus = ctx.text("−", 32f, Ui.REGULAR, Ui.TEXT)

    init {
        root.gravity = Gravity.CENTER_VERTICAL
        val column = ctx.clear(LinearLayout.VERTICAL)
        column.gravity = Gravity.CENTER
        val iconView = View(ctx)
        iconView.background = icon
        column.addView(iconView, LinearLayout.LayoutParams(Ui.dp(30f), Ui.dp(30f)))
        val ll = LinearLayout.LayoutParams(-2, -2)
        ll.topMargin = Ui.dp(8f)
        column.addView(label, ll)
        root.addView(column, weighted(true, 1f))
        val vl = LinearLayout.LayoutParams(-2, -2)
        vl.rightMargin = Ui.dp(10f)
        root.addView(value, vl)
        edge.setBackgroundColor(Ui.GROUND)
        root.addView(edge, LinearLayout.LayoutParams(Ui.dp(Ui.STROKE), -1))
        minus.gravity = Gravity.CENTER
        minus.setBackgroundColor(Ui.DIVIDER)
        root.addView(minus, LinearLayout.LayoutParams(Ui.dp(56f), -1))
    }

    fun show(on: Boolean, count: Int) {
        val fg = if (on) Ui.GROUND else Ui.TEXT
        root.setBackgroundColor(if (on) Ui.TEXT else Ui.SURFACE)
        icon.setTint(fg)
        label.setTextColor(fg)
        value.text = count.toString()
        val counting = if (count > 0) View.VISIBLE else View.GONE
        value.visibility = counting
        edge.visibility = counting
        minus.visibility = counting
    }
}
