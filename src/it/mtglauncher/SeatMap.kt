package it.mtglauncher

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/**
 * Table map seen from one player ("me"): every seat in its player's color, showing the commander
 * damage that seat's commander dealt to me (my own seat too: my commander can hit me). Used as the mini map on a tile and as the big map
 * in the player screen (stretched to its box, "−"/"+" buttons, used like the tile: tap ±1, hold ±10).
 * Allocates only in the constructor, layout() and update(): draw() is safe in onDraw.
 */
class SeatMap(
    private val game: GameState,
    private val me: Int,
    rotation: Int,
    seats: Array<FloatArray>,
    private val colors: IntArray,
    private val names: Array<String?>,
    private val controls: Boolean,
) {

    private val fallback = Array(seats.size) { "player ${it + 1}" } // when no name is set
    private val seen = Seats.seen(seats, rotation) // seats as fractions of my frame
    private val rects = Array(seats.size) { RectF() } // seats in px, after layout()
    // where the faint "−"/"+" go (controls only); touch is by half seat
    private val minus = Array(seats.size) { RectF() }
    private val plus = Array(seats.size) { RectF() }
    private val bounds = RectF()
    private val values = Array(seats.size) { "" }
    private val fill = Paint()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val label = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint()
    private var gap = 0f

    init {
        text.color = Ui.TEXT
        text.textAlign = Paint.Align.CENTER
        text.typeface = if (controls) Ui.LIGHT else Ui.REGULAR
        hint.color = Ui.HINT // same faint "−"/"+" as the tile
        hint.textAlign = Paint.Align.CENTER
        hint.typeface = Ui.THIN
        label.color = Ui.TEXT
        label.typeface = Ui.REGULAR
        label.textSize = Ui.dp(18f).toFloat()
        ring.color = Ui.TEXT
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = Ui.dp(Ui.STROKE).toFloat()
        update()
    }

    /**
     * Stretches the map to the given box of my frame, so the seats (and buttons) are as big as
     * possible: keeping the table's proportions left side tiles with an unreadable sliver.
     */
    fun layout(left: Float, top: Float, w: Float, h: Float) {
        bounds.set(left, top, left + w, top + h)
        gap = maxOf(Ui.dp(Ui.GAP) / 2f, w * 0.008f)
        var smallest = Float.MAX_VALUE
        for (p in rects.indices) {
            val s = seen[p]
            val r = rects[p]
            r.set(bounds.left + s[Seats.X] * w + gap, bounds.top + s[Seats.Y] * h + gap,
                bounds.left + (s[Seats.X] + s[Seats.W]) * w - gap, bounds.top + (s[Seats.Y] + s[Seats.H]) * h - gap)
            smallest = minOf(smallest, minOf(r.width(), r.height()))
            val b = minOf(r.width() * 0.3f, r.height() * 0.8f) // square button side
            val pad = b * 0.1f
            minus[p].set(r.left + pad, r.centerY() - b / 2, r.left + pad + b, r.centerY() + b / 2)
            plus[p].set(r.right - pad - b, r.centerY() - b / 2, r.right - pad, r.centerY() + b / 2)
        }
        text.textSize = smallest * (if (controls) 0.45f else 0.6f)
        hint.textSize = minus[0].width() * 0.7f
    }

    /** Rebuilds the cached damage strings. Call after commander damage changes. */
    fun update() {
        for (p in values.indices) values[p] = game.commander[me][p].toString()
    }

    fun bounds(): RectF = bounds

    fun draw(c: Canvas) {
        val baseline = -(text.ascent() + text.descent()) / 2f
        val hintBaseline = -(hint.ascent() + hint.descent()) / 2f
        if (!controls) { // on the tile: black ground like the table, so a color like the tile's stays apart
            fill.color = Ui.GROUND
            c.drawRect(bounds, fill)
        }
        for (p in rects.indices) {
            val r = rects[p]
            if (p == me) { // my own seat: outline only, so I can tell it apart
                val i = ring.strokeWidth / 2f
                c.drawRect(r.left + i, r.top + i, r.right - i, r.bottom - i, ring)
            } else {
                fill.color = colors[p]
                c.drawRect(r, fill)
            }
            c.drawText(values[p], r.centerX(), r.centerY() + baseline, text)
            if (controls) {
                c.drawText("−", minus[p].centerX(), minus[p].centerY() + hintBaseline, hint)
                c.drawText("+", plus[p].centerX(), plus[p].centerY() + hintBaseline, hint)
                val l = if (p == me) "own commander" else names[p] ?: fallback[p]
                c.drawText(l, r.left + Ui.dp(12f), r.bottom - Ui.dp(8f) - label.descent(), label)
            }
        }
    }

    /** Seat under the point (mine included), or -1 in the gaps. */
    fun seatAt(x: Float, y: Float): Int {
        for (p in rects.indices) if (rects[p].contains(x, y)) return p
        return -1
    }

    /** Like the tile: left half of the seat -1, right half +1 (no need to hit the "−"/"+"). */
    fun buttonAt(seat: Int, x: Float, y: Float): Int = if (x < rects[seat].centerX()) -1 else 1
}
