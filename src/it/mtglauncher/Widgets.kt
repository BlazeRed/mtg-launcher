package it.mtglauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

// ---- Popups: over the table ----

/**
 * Scrim over the table with content centered and rotated. w/h are in the rotated frame:
 * for 90/270 they may exceed the table's unrotated size. A tap on the scrim closes it.
 */
internal fun MainActivity.popup(content: View, rotation: Int, w: Int, h: Int): FrameLayout {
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
internal fun MainActivity.confirm(title: String, message: String, action: String, onConfirm: Runnable) {
    val band = linear(LinearLayout.VERTICAL)
    band.setBackgroundColor(Ui.SURFACE)
    val pad = Ui.dp(Ui.PAGE)
    band.setPadding(pad * 2, pad, pad * 2, pad)
    val overlay = popup(band, 0, table.width, -2)
    band.addView(text(title, Ui.TITLE, Ui.REGULAR, Ui.TEXT))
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
internal fun MainActivity.closePopup(overlay: View) {
    val ime = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    ime.hideSoftInputFromWindow(table.windowToken, 0)
    table.removeView(overlay)
    hideBars()
}

/** Full-screen popup page: transparent (the scrim shows), PAGE padding. */
internal fun Context.page(): LinearLayout {
    val l = clear(LinearLayout.VERTICAL)
    val pad = Ui.dp(Ui.PAGE)
    l.setPadding(pad, Ui.dp(Ui.MARGIN), pad, pad)
    return l
}

/** Title on the left, close (×) in a square on the right. */
internal fun MainActivity.header(title: View, overlay: View): LinearLayout {
    val row = clear(LinearLayout.HORIZONTAL)
    row.gravity = Gravity.CENTER_VERTICAL
    row.addView(title, LinearLayout.LayoutParams(0, -2, 1f)) // own height: descenders not cut
    row.addView(closeButton(overlay), LinearLayout.LayoutParams(Ui.dp(60f), Ui.dp(60f)))
    return row
}

internal fun MainActivity.closeButton(overlay: View): View {
    val close = View(this)
    close.background = Icons.drawable(Icons.CLOSE, Ui.dp(60f), true)
    close.setOnClickListener { closePopup(overlay) }
    return close
}

// ---- Widgets from tokens ----

internal fun Context.text(s: String, sizeDp: Float, face: Typeface, color: Int): TextView {
    val t = TextView(this)
    t.text = s
    t.setTextColor(color)
    t.typeface = face
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(sizeDp).toFloat())
    t.includeFontPadding = false
    return t
}

internal fun sized(t: TextView, px: Float): TextView {
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
    return t
}

internal fun Context.section(s: String): TextView = text("// $s", Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM)

/**
 * Flat square button: white with black text and a block shadow when selected, SURFACE otherwise.
 * The shadow is drawn outside the bounds: the parents need clipChildren = false.
 */
internal fun Context.tileButton(s: String, selected: Boolean): TextView {
    val t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT)
    t.gravity = Gravity.CENTER
    select(t, selected)
    return t
}

internal fun select(t: TextView, selected: Boolean) {
    t.background = if (selected) BlockShadow() else ColorDrawable(Ui.SURFACE)
    t.setTextColor(if (selected) Ui.GROUND else Ui.TEXT)
    for (d in t.compoundDrawables) d?.setTint(if (selected) Ui.GROUND else Ui.TEXT)
}

/** White fill with a hard shadow offset down and right. */
private class BlockShadow : Drawable() {
    private val paint = Paint()

    override fun draw(c: Canvas) {
        val o = Ui.dp(Ui.SHADOW_OFFSET).toFloat()
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        paint.color = Ui.SHADOW
        c.drawRect(o, o, w + o, h + o, paint)
        paint.color = Ui.TEXT
        c.drawRect(0f, 0f, w, h, paint)
    }

    override fun setAlpha(a: Int) { }
    override fun setColorFilter(f: ColorFilter?) { }
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Secondary button: white outline, no fill. */
internal fun Context.outlined(s: String): TextView {
    val t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT)
    t.gravity = Gravity.CENTER
    val g = GradientDrawable()
    g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT)
    t.background = g
    return t
}

/** Small −/+ button with a white outline. */
internal fun Context.roundButton(s: String): TextView {
    val t = text(s, 28f, Ui.REGULAR, Ui.TEXT)
    t.gravity = Gravity.CENTER
    val g = GradientDrawable()
    g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT)
    t.background = g
    return t
}

/** Section header spacing: some air above, a little below. */
internal fun spaced(): LinearLayout.LayoutParams {
    val lp = LinearLayout.LayoutParams(-2, -2)
    lp.topMargin = Ui.dp(Ui.MARGIN)
    lp.bottomMargin = Ui.dp(12f)
    return lp
}

internal fun weighted(horizontal: Boolean, weight: Float): LinearLayout.LayoutParams =
    if (horizontal) LinearLayout.LayoutParams(0, -1, weight)
    else LinearLayout.LayoutParams(-1, 0, weight)

/** Keypad cell: equal share with a GAP around. */
internal fun cell(horizontal: Boolean): LinearLayout.LayoutParams {
    val lp = weighted(horizontal, 1f)
    val g = Ui.dp(Ui.GAP)
    lp.setMargins(g, g, g, g)
    return lp
}

/** Black layout (screens, keypad). */
internal fun Context.linear(orientation: Int): LinearLayout {
    val l = clear(orientation)
    l.setBackgroundColor(Ui.GROUND)
    return l
}

/** Transparent layout (inside full-screen popups: the scrim shows through). */
internal fun Context.clear(orientation: Int): LinearLayout {
    val l = LinearLayout(this)
    l.orientation = orientation
    return l
}
