package it.mtglauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Custom player color: a row of flat hue tiles split by GAP-thin black lines (no gradient), tap or
 * drag to pick. Every tile is as lively as the presets in Ui.PLAYER and dark enough for white text
 * at 3:1.
 */
abstract class HueStrip(ctx: Context) : View(ctx) {

    private val fill = Paint()
    private val ring = Paint()
    private var selected = -1

    init {
        ring.color = Ui.TEXT
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = Ui.dp(4f).toFloat() // same ring as the chosen swatch
    }

    /** Called when the user picks a step. */
    abstract fun onPick(color: Int)

    /** Rings the step with this color, if any (none for a preset). */
    fun show(color: Int) {
        selected = -1
        for (i in COLORS.indices) if (COLORS[i] == color) selected = i
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width / COLORS.size.toFloat()
        val h = height.toFloat()
        val g = Ui.dp(Ui.GAP) / 2f
        for (i in COLORS.indices) {
            fill.color = COLORS[i]
            c.drawRect(i * w + g, 0f, (i + 1) * w - g, h, fill)
        }
        if (selected >= 0) {
            val r = ring.strokeWidth / 2f
            c.drawRect(selected * w + g + r, r, (selected + 1) * w - g - r, h - r, ring)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val a = e.actionMasked
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            parent.requestDisallowInterceptTouchEvent(true)
            val i = maxOf(0, minOf(COLORS.size - 1, (e.x / width * COLORS.size).toInt()))
            if (i != selected) {
                selected = i
                invalidate()
                onPick(COLORS[i])
            }
        }
        return true
    }

    companion object {
        val COLORS = IntArray(48)

        init {
            for (i in COLORS.indices) {
                var v = 0.82f // lively, then darkened just enough for white text
                var c: Int
                do { // darken until white text reaches 3:1 (luminance <= 0.30)
                    c = Color.HSVToColor(floatArrayOf(i * 360f / COLORS.size, 0.55f, v))
                    v -= 0.01f
                } while (luminance(c) > 0.30)
                COLORS[i] = c
            }
        }

        /** WCAG relative luminance. */
        private fun luminance(c: Int): Double =
            0.2126 * channel(Color.red(c)) + 0.7152 * channel(Color.green(c)) + 0.0722 * channel(Color.blue(c))

        private fun channel(v: Int): Double {
            val x = v / 255.0
            return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
        }
    }
}
