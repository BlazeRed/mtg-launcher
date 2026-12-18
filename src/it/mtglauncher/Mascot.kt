package it.mtglauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * The mascot: the Android robot under a wizard hat, filled (the only colored figure of the UI).
 * Head only = the launcher icon (docs/mascot.svg); full = with body, arms and legs, for the screens.
 * 48-unit grid, drawn fit-centered: head in the 38-unit square at (5, 2.5), full in (4, 5)-(44, 72).
 * Paths are scaled once per size, never through canvas.scale (see Icons).
 */
class Mascot(ctx: Context, private val full: Boolean) : View(ctx) {

    private val body = fill(Ui.MASCOT)
    private val black = fill(Ui.GROUND)
    private val hat = fill(Ui.MASCOT_HAT)
    private val star = fill(Ui.MASCOT_STAR)
    private val head = Path()
    private val eyes = Path()
    private val hatPath = Path()
    private val starPath = Path()

    /** Head color: Ui.MASCOT, or a player's color on the player screen. */
    fun setBody(color: Int) {
        body.color = color
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val box = if (full) FULL_BOX else HEAD_BOX
        val s = minOf(w / box.width(), h / box.height())
        val m = Matrix()
        m.setTranslate(-box.left, -box.top)
        m.postScale(s, s)
        m.postTranslate((w - box.width() * s) / 2f, (h - box.height() * s) / 2f)
        (if (full) FULL else HEAD).transform(m, head)
        EYES.transform(m, eyes)
        HAT.transform(m, hatPath)
        STAR.transform(m, starPath)
    }

    override fun onDraw(c: Canvas) {
        c.drawPath(head, body)
        c.drawPath(eyes, black)
        c.drawPath(hatPath, hat)
        c.drawPath(starPath, star)
    }

    companion object {
        const val NAME = "arcanoide"

        private val HEAD_BOX = RectF(5f, 2.5f, 43f, 40.5f)
        private val FULL_BOX = RectF(4f, 5f, 44f, 72f)
        private val HEAD = head(false)
        private val FULL = head(true)
        private val EYES = eyes()
        private val HAT = hat()
        private val STAR = star()

        private fun fill(color: Int): Paint {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = color
            return p
        }

        /** Head; full adds body (round bottom corners), arms and legs. */
        private fun head(full: Boolean): Path {
            val p = Path()
            p.arcTo(RectF(10f, 24f, 38f, 52f), 180f, 180f)
            p.close()
            if (!full) return p
            p.addRoundRect(RectF(10f, 40f, 38f, 64f), floatArrayOf(0f, 0f, 0f, 0f, 4f, 4f, 4f, 4f), Path.Direction.CW)
            for (x in floatArrayOf(4f, 39.5f)) p.addRoundRect(RectF(x, 41f, x + 4.5f, 58f), 2.25f, 2.25f, Path.Direction.CW)
            for (x in floatArrayOf(15f, 28f)) p.addRoundRect(RectF(x, 62f, x + 5, 72f), 2.5f, 2.5f, Path.Direction.CW)
            return p
        }

        private fun eyes(): Path {
            val p = Path()
            p.addCircle(18.4f, 32.1f, 1.55f, Path.Direction.CW)
            p.addCircle(29.6f, 32.1f, 1.55f, Path.Direction.CW)
            return p
        }

        /** Cone and brim. */
        private fun hat(): Path {
            val p = Path()
            p.moveTo(15f, 26f)
            p.lineTo(26f, 5f)
            p.lineTo(33f, 26f)
            p.close()
            p.addRoundRect(RectF(11f, 24.5f, 37f, 27.5f), 1.5f, 1.5f, Path.Direction.CW)
            return p
        }

        private fun star(): Path {
            val d = floatArrayOf(1.2f, 2.4f, 2.6f, .4f, -1.9f, 1.8f, .5f, 2.6f, -2.4f, -1.2f, -2.4f, 1.2f, .5f, -2.6f, -1.9f, -1.8f, 2.6f, -.4f)
            val p = Path()
            p.moveTo(24.5f, 15f)
            for (i in d.indices step 2) p.rLineTo(d[i], d[i + 1])
            p.close()
            return p
        }
    }
}
