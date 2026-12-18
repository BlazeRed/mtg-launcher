package it.wizado

import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

// ---- Setup (not a hot path: plain widgets are fine here) ----

internal fun MainActivity.showSetup() {
    game = null // a kill while here comes back to setup, not to the old game
    val root = linear(LinearLayout.VERTICAL)
    root.clipChildren = false // block shadows
    val pad = Ui.dp(Ui.PAGE) * 2
    root.addView(text("new game", Ui.TITLE, Ui.REGULAR, Ui.TEXT))
    root.addView(section("players"), spaced())
    root.addView(choices(intArrayOf(2, 3, 4, 5, 6), true))
    root.addView(section("starting life"), spaced())
    root.addView(choices(intArrayOf(20, 30, 40), false))
    val start = tileButton("start", true)
    start.setOnClickListener { showTable() }
    val lp = LinearLayout.LayoutParams(Ui.dp(280f), Ui.dp(64f))
    lp.topMargin = Ui.dp(Ui.PAGE)
    root.addView(start, lp)
    // Form and mascot share one row, so the name under its feet lines up with the start button.
    val screen = linear(LinearLayout.HORIZONTAL)
    screen.clipChildren = false
    screen.setPadding(pad, 0, pad, 0)
    screen.addView(root, LinearLayout.LayoutParams(0, -2, 1f))
    val figure = linear(LinearLayout.VERTICAL)
    figure.gravity = Gravity.BOTTOM
    val art = LinearLayout.LayoutParams(-1, Ui.dp(220f)) // the art's aspect
    art.bottomMargin = -Ui.dp(18f) // feet close to the name
    figure.addView(Mascot(this, true), art)
    val name = text(Mascot.NAME, Ui.BODY, Ui.REGULAR, Ui.TEXT)
    name.gravity = Gravity.CENTER
    figure.addView(name, LinearLayout.LayoutParams(-1, Ui.dp(64f))) // as tall as start
    screen.addView(figure, LinearLayout.LayoutParams(Ui.dp(320f), -1))
    val page = linear(LinearLayout.VERTICAL) // centers the row, which is as tall as the form
    page.gravity = Gravity.CENTER_VERTICAL
    page.clipChildren = false
    page.addView(screen, LinearLayout.LayoutParams(-1, -2))
    setContentView(page)
}

private fun MainActivity.choices(values: IntArray, isPlayers: Boolean): LinearLayout {
    val row = linear(LinearLayout.HORIZONTAL)
    row.clipChildren = false
    for (value in values) {
        val b = tileButton(value.toString(), value == (if (isPlayers) store.players else store.startingLife))
        b.setOnClickListener { v ->
            if (isPlayers) store.players = value else store.startingLife = value
            for (i in 0 until row.childCount) select(row.getChildAt(i) as TextView, row.getChildAt(i) === v)
        }
        val lp = LinearLayout.LayoutParams(Ui.dp(96f), Ui.dp(96f))
        lp.rightMargin = Ui.dp(8f)
        row.addView(b, lp)
    }
    return row
}
