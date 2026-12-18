package it.mtglauncher

import android.view.Gravity
import android.widget.LinearLayout

// ---- Keypad ----

/**
 * Keypad to set life directly, rotated toward the tile's player. OK applies the difference
 * through the tile (so the temporary delta shows it); empty OK or cancel keep the old value.
 */
internal fun MainActivity.showKeypad(tile: TileView) {
    val pad = linear(LinearLayout.VERTICAL)
    val size = (minOf(table.width, table.height) * 0.85f).toInt()
    val overlay = popup(pad, tile.rotation(), size, size)
    val textPx = size / 6f * 0.45f

    val digits = StringBuilder()
    val display = sized(text(tile.life().toString(), 0f, Ui.REGULAR, Ui.TEXT_DIM), textPx * 1.6f)
    display.gravity = Gravity.CENTER
    pad.addView(display, cell(false))

    val keys = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "<")
    for (r in 0 until 4) {
        val row = linear(LinearLayout.HORIZONTAL)
        for (k in r * 3 until r * 3 + 3) {
            val key = keys[k]
            val b = sized(tileButton(key, false), textPx)
            b.typeface = Ui.REGULAR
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
