package it.wizado

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * The mascot: the Android robot's head under a wizard hat, filled (the only colored figure of the UI).
 * Same shapes as the launcher icon (docs/mascot.svg), drawn fit-centered in a 38-unit square at (5, 2.5).
 * Paths are scaled once per size, never through canvas.scale (see Icons).
 */
class Mascot(ctx: Context) : View(ctx) {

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
        val s = minOf(w / BOX.width(), h / BOX.height())
        val m = Matrix()
        m.setTranslate(-BOX.left, -BOX.top)
        m.postScale(s, s)
        m.postTranslate((w - BOX.width() * s) / 2f, (h - BOX.height() * s) / 2f)
        HEAD.transform(m, head)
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
        const val NAME = "gamadōshi"

        private val BOX = RectF(5f, 2.5f, 43f, 40.5f)
        private val HEAD = head()
        private val EYES = eyes()
        private val HAT = hat()
        private val STAR = star()

        private fun fill(color: Int): Paint {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = color
            return p
        }

        private fun head(): Path {
            val p = Path()
            p.arcTo(RectF(10f, 24f, 38f, 52f), 180f, 180f)
            p.close()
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
