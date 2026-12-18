package it.mtglauncher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Path
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Random

private val random = Random()

// ---- Menu ----

private const val DIVIDER_MARGIN = 32f

/**
 * Game menu, fixed toward the bottom long side. Left: game actions, dice, system actions.
 * Right: last die result, normal and upside down so both long sides can read it.
 * Android Settings and exit start only on a long press.
 */
internal fun MainActivity.showMenu() {
    val panel = page()
    val overlay = popup(panel, 0, table.width, table.height)
    panel.addView(menuHeader(overlay))

    val body = clear(LinearLayout.HORIZONTAL)
    panel.addView(body, weighted(false, 1f))
    val left = clear(LinearLayout.VERTICAL)
    body.addView(left, weighted(true, 3f))
    val divider = View(this)
    divider.setBackgroundColor(Ui.DIVIDER)
    val dl = LinearLayout.LayoutParams(Ui.dp(Ui.STROKE), -1)
    dl.rightMargin = Ui.dp(DIVIDER_MARGIN)
    dl.leftMargin = dl.rightMargin
    body.addView(divider, dl)
    val right = clear(LinearLayout.VERTICAL)
    body.addView(right, weighted(true, 1f)) // one number at a time: the buttons get the room

    val upside = resultBlock(right, true)
    val normal = resultBlock(right, false)

    left.addView(section("game"), spaced())
    var row = clear(LinearLayout.HORIZONTAL)
    left.addView(row)
    row.addView(action("new game", Icons.PLUS) { showSetup() }, weighted(true, 1f))
    row.addView(action("restart", Icons.RESTART) { showTable() }, weighted(true, 1f))
    row.addView(action("high roll", Icons.CROWN) {
        closePopup(overlay)
        highRoll()
    }, weighted(true, 1f))

    left.addView(section("dice"), spaced())
    val dice = clear(LinearLayout.HORIZONTAL)
    left.clipChildren = false // block shadow of the picked die
    dice.clipChildren = false
    left.addView(dice, LinearLayout.LayoutParams(-1, Ui.dp(100f)))
    val sides = intArrayOf(2, 4, 6, 8, 10, 12, 20) // 2 = coin
    val icons = arrayOf(Icons.COIN, Icons.D4, Icons.D6, Icons.D8, Icons.D10, Icons.D12, Icons.D20)
    for (i in sides.indices) {
        val n = sides[i]
        val label = if (n == 2) "coin" else "d$n"
        val die = tileButton(label, false)
        die.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(Ui.CAPTION).toFloat())
        die.typeface = Ui.BOLD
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
    row.addView(holdAction("settings", Icons.COG, Intent(Settings.ACTION_SETTINGS)), weighted(true, 1f))
    row.addView(holdAction("exit", Icons.EXIT, otherLauncher()), weighted(true, 1f))
    row.addView(action("reset all", Icons.BIN) {
        confirm("reset everything?",
            "Names, colors, counters and results are deleted, and the game ends. This cannot be undone.",
            "reset") { resetAll() }
    }, weighted(true, 1f))
}

/** versionName from the manifest (the one place to bump it, with versionCode). */
private fun MainActivity.versionName(): String? =
    try {
        packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        "?" // ponytail: cannot happen for our own package
    }

/** Back to a fresh install: default seats, setup choices and no game; ends on the setup screen. */
private fun MainActivity.resetAll() {
    store.reset()
    showSetup()
}

/** Caption + big value, aligned to the bottom (upside down: to the top, facing the far side). */
private fun MainActivity.resultBlock(parent: LinearLayout, upsideDown: Boolean): Array<TextView> {
    val block = clear(LinearLayout.VERTICAL)
    block.gravity = Gravity.BOTTOM
    if (upsideDown) block.rotation = 180f
    val caption = text("", Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM)
    val value = text("", 160f, Ui.REGULAR, Ui.TEXT)
    value.setSingleLine()
    block.addView(caption)
    block.addView(value)
    parent.addView(block, weighted(false, 1f))
    return arrayOf(caption, value)
}

private fun MainActivity.showResult(block: Array<TextView>, caption: String, value: String) {
    block[0].text = caption
    block[1].text = value
    // "tails" fits the narrow column
    block[1].setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(if (value.length > 3) 64f else 160f).toFloat())
}

/**
 * Title row, split like the body so the signature (mascot head, its name, the app) ends at the
 * left column's edge, before the divider; close on the far right.
 */
private fun MainActivity.menuHeader(overlay: View): LinearLayout {
    val header = clear(LinearLayout.HORIZONTAL)

    val left = clear(LinearLayout.HORIZONTAL)
    left.gravity = Gravity.CENTER_VERTICAL
    header.addView(left, LinearLayout.LayoutParams(0, -2, 3f))
    left.addView(text("menu", Ui.TITLE, Ui.REGULAR, Ui.TEXT), LinearLayout.LayoutParams(0, -2, 1f))
    left.addView(Mascot(this, false), LinearLayout.LayoutParams(Ui.dp(72f), Ui.dp(72f)))
    val sign = clear(LinearLayout.VERTICAL)
    val gl = LinearLayout.LayoutParams(-2, -2)
    gl.leftMargin = Ui.dp(16f)
    left.addView(sign, gl)
    sign.addView(text(Mascot.NAME, Ui.BODY, Ui.REGULAR, Ui.TEXT))
    sign.addView(text("mtg launcher", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM))
    sign.addView(text("v" + versionName(), Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM))

    header.addView(View(this), LinearLayout.LayoutParams(Ui.dp(2 * DIVIDER_MARGIN + Ui.STROKE), 0))
    val right = clear(LinearLayout.HORIZONTAL)
    right.gravity = Gravity.END
    header.addView(right, LinearLayout.LayoutParams(0, -2, 1f))
    right.addView(closeButton(overlay), LinearLayout.LayoutParams(Ui.dp(60f), Ui.dp(60f)))
    return header
}

/** Icon in a square with its label under it. */
private fun MainActivity.action(label: String, icon: Path, click: View.OnClickListener?): TextView {
    val t = text(label, Ui.BODY, Ui.REGULAR, Ui.TEXT)
    t.gravity = Gravity.CENTER
    t.setCompoundDrawables(null, Icons.drawable(icon, Ui.dp(80f), true), null, null)
    t.compoundDrawablePadding = Ui.dp(8f)
    if (click != null) t.setOnClickListener(click)
    return t
}

/**
 * Any Home app but this one: that app directly when it is the only one, else Android's chooser
 * (on Android 6 it lists this app too). Null when there is none.
 */
private fun MainActivity.otherLauncher(): Intent? {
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
private fun MainActivity.holdAction(label: String, icon: Path, intent: Intent?): LinearLayout {
    val box = clear(LinearLayout.VERTICAL)
    box.gravity = Gravity.CENTER_HORIZONTAL
    val t = action(label, icon, null)
    val caption = text("(hold)", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM)
    caption.gravity = Gravity.CENTER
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
internal fun MainActivity.highRoll() {
    val starter = random.nextInt(store.players)
    for (p in 0 until store.players) (table.getChildAt(p) as TileView).setStarter(p == starter)
}

/** Called on any life change: the crown has done its job. */
internal fun MainActivity.clearStarter() {
    for (p in 0 until store.players) (table.getChildAt(p) as TileView).setStarter(false)
}
