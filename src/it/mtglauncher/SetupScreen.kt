package it.mtglauncher

import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

// ---- Setup (not a hot path: plain widgets are fine here) ----

internal fun MainActivity.showSetup() {
    game = null // a kill while here comes back to setup, not to the old game
    val root = linear(LinearLayout.VERTICAL)
    root.gravity = Gravity.CENTER_VERTICAL
    root.clipChildren = false // block shadows
    val pad = Ui.dp(Ui.PAGE) * 2
    root.setPadding(pad, 0, pad, 0)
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
