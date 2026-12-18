package it.mtglauncher

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import kotlin.math.cos
import kotlin.math.sin

/**
 * Line icons on a 24-unit grid, stroke Ui.ICON_STROKE units. Shapes match the mockup's tokens board.
 * Never draw them through canvas.scale: the hardware renderer rasterizes a path at its own size and
 * then stretches it (blurry). Use scaled() once per size (onSizeChanged/bounds), then drawPath.
 */
object Icons {

    @JvmField val CROWN: Path = poly(true, 4f, 18f, 3f, 7f, 8f, 11f, 12f, 4f, 16f, 11f, 21f, 7f, 20f, 18f)
    @JvmField val PLUS: Path = lines(12f, 5f, 12f, 19f, 5f, 12f, 19f, 12f)
    @JvmField val CLOSE: Path = lines(6f, 6f, 18f, 18f, 18f, 6f, 6f, 18f)
    @JvmField val RESTART: Path = restart()
    @JvmField val COIN: Path = circles(12f, 12f, 9f, 12f, 12f, 5.5f)
    @JvmField val D4: Path = poly(true, 12f, 3f, 21f, 20f, 3f, 20f)
    @JvmField val D6: Path = d6()
    @JvmField val D8: Path = add(poly(true, 12f, 2f, 21f, 12f, 12f, 22f, 3f, 12f), lines(3f, 12f, 21f, 12f))
    @JvmField val D10: Path = add(add(poly(true, 12f, 2f, 21f, 10f, 12f, 22f, 3f, 10f), poly(false, 3f, 10f, 12f, 14f, 21f, 10f)),
        lines(12f, 14f, 12f, 22f))
    @JvmField val D12: Path = add(poly(true, 12f, 2f, 21.5f, 9f, 18f, 20f, 6f, 20f, 2.5f, 9f),
        poly(true, 12f, 6.5f, 17f, 10.1f, 15.1f, 16f, 8.9f, 16f, 7f, 10.1f))
    @JvmField val D20: Path = add(poly(true, 12f, 2f, 21f, 7f, 21f, 17f, 12f, 22f, 3f, 17f, 3f, 7f), poly(true, 12f, 7f, 17f, 15f, 7f, 15f))
    @JvmField val COG: Path = cog()
    @JvmField val EXIT: Path = add(add(poly(false, 14f, 4f, 20f, 4f, 20f, 20f, 14f, 20f), poly(false, 10f, 8f, 6f, 12f, 10f, 16f)),
        lines(6f, 12f, 16f, 12f))
    /** Poison: a circle cut by a vertical line (Phyrexian-like). */
    @JvmField val POISON: Path = add(circles(12f, 12f, 6f), lines(12f, 2f, 12f, 22f))
    @JvmField val FLAG: Path = add(lines(6f, 21f, 6f, 3f), poly(true, 6f, 4f, 18f, 4f, 15f, 8f, 18f, 12f, 6f, 12f))
    @JvmField val DOOR: Path = door()
    @JvmField val CITY: Path = poly(false, 2f, 21f, 3f, 21f, 3f, 11f, 7f, 11f, 7f, 6f, 11f, 6f, 11f, 13f, 14f, 13f, 14f, 3f, 18f, 3f,
        18f, 9f, 21f, 9f, 21f, 21f, 22f, 21f)
    /** Experience: three rank chevrons. */
    @JvmField val EXP: Path = add(add(poly(false, 6f, 10f, 12f, 5f, 18f, 10f), poly(false, 6f, 15f, 12f, 10f, 18f, 15f)),
        poly(false, 6f, 20f, 12f, 15f, 18f, 20f))
    /** Commander tax: a tower. */
    @JvmField val TAX: Path = add(poly(true, 6f, 21f, 6f, 9f, 4f, 9f, 4f, 4f, 7f, 4f, 7f, 6f, 10.5f, 6f, 10.5f, 4f, 13.5f, 4f,
        13.5f, 6f, 17f, 6f, 17f, 4f, 20f, 4f, 20f, 9f, 18f, 9f, 18f, 21f), lines(10f, 21f, 10f, 16f, 10f, 16f, 14f, 16f, 14f, 16f, 14f, 21f))
    @JvmField val SKULL: Path = skull()
    /** Reset all: a bin (lid, handle, can, two ribs). */
    @JvmField val BIN: Path = add(add(lines(4f, 7f, 20f, 7f, 10f, 11f, 10f, 16f, 14f, 11f, 14f, 16f), poly(false, 9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)),
        poly(false, 6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f))

    /** A copy of the icon at size px, its top-left corner at (left, top). Allocates: not in onDraw. */
    @JvmStatic
    fun scaled(icon: Path, left: Float, top: Float, size: Float): Path {
        val m = Matrix()
        m.setScale(size / 24f, size / 24f)
        m.postTranslate(left, top)
        val out = Path()
        icon.transform(m, out)
        return out
    }

    /** Stroke paint for icons drawn at size px. */
    @JvmStatic
    fun stroke(color: Int, size: Float): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = Ui.ICON_STROKE * size / 24f
        p.strokeJoin = Paint.Join.ROUND
        p.strokeCap = Paint.Cap.ROUND
        p.color = color
        return p
    }

    /** Icon as a Drawable for widgets (e.g. TextView compound drawable); ring = circle around it. */
    @JvmStatic
    fun drawable(icon: Path, sizePx: Int, ring: Boolean): Drawable = object : Drawable() {
        val stroke = Icons.stroke(Ui.TEXT, if (ring) sizePx * 0.47f else sizePx.toFloat())
        var path: Path? = null
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            ringPaint.style = Paint.Style.STROKE
            ringPaint.strokeWidth = Ui.dp(Ui.STROKE).toFloat()
            ringPaint.color = Ui.TEXT
            setBounds(0, 0, sizePx, sizePx)
        }

        override fun onBoundsChange(b: Rect) {
            val size = b.width() * (if (ring) 0.47f else 1f)
            stroke.strokeWidth = Ui.ICON_STROKE * size / 24f
            path = scaled(icon, b.exactCenterX() - size / 2f, b.exactCenterY() - size / 2f, size)
        }

        override fun draw(c: Canvas) {
            val b = bounds
            if (ring) c.drawCircle(b.exactCenterX(), b.exactCenterY(), b.width() / 2f - ringPaint.strokeWidth, ringPaint)
            path?.let { c.drawPath(it, stroke) }
        }

        override fun setTint(color: Int) {
            stroke.color = color
            ringPaint.color = color
            invalidateSelf()
        }

        override fun getIntrinsicWidth() = sizePx
        override fun getIntrinsicHeight() = sizePx
        override fun setAlpha(a: Int) { }
        override fun setColorFilter(f: ColorFilter?) { }
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    // ---- Builders ----

    private fun poly(closed: Boolean, vararg xy: Float): Path {
        val p = Path()
        p.moveTo(xy[0], xy[1])
        for (i in 2 until xy.size step 2) p.lineTo(xy[i], xy[i + 1])
        if (closed) p.close()
        return p
    }

    /** Separate segments: x1 y1 x2 y2, ... */
    private fun lines(vararg xy: Float): Path {
        val p = Path()
        for (i in xy.indices step 4) {
            p.moveTo(xy[i], xy[i + 1])
            p.lineTo(xy[i + 2], xy[i + 3])
        }
        return p
    }

    /** cx cy r, ... */
    private fun circles(vararg cxr: Float): Path {
        val p = Path()
        for (i in cxr.indices step 3) p.addCircle(cxr[i], cxr[i + 1], cxr[i + 2], Path.Direction.CW)
        return p
    }

    private fun add(a: Path, b: Path): Path {
        a.addPath(b)
        return a
    }

    private fun d6(): Path {
        val p = poly(true, 4f, 4f, 20f, 4f, 20f, 20f, 4f, 20f)
        p.addPath(circles(8.5f, 8.5f, 0.6f, 12f, 12f, 0.6f, 15.5f, 15.5f, 0.6f))
        return p
    }

    private fun restart(): Path {
        val p = Path()
        p.addArc(RectF(5f, 5f, 19f, 19f), 0f, 300f)
        p.addPath(poly(false, 19f, 4f, 19f, 9f, 14f, 9f))
        return p
    }

    /** 8 teeth around a ring, hole in the middle. */
    private fun cog(): Path {
        val p = Path()
        val teeth = 8
        val outer = 10.5f
        val inner = 7.8f
        val step = (2 * Math.PI / teeth).toFloat()
        for (i in 0 until teeth) {
            val a = i * step
            val angles = floatArrayOf(a - step * 0.36f, a - step * 0.2f, a + step * 0.2f, a + step * 0.36f)
            val radii = floatArrayOf(inner, outer, outer, inner)
            for (k in 0 until 4) {
                val x = 12 + radii[k] * cos(angles[k])
                val y = 12 + radii[k] * sin(angles[k])
                if (i == 0 && k == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
        }
        p.close()
        p.addCircle(12f, 12f, 3.2f, Path.Direction.CW)
        return p
    }

    /** Arched dungeon door with a knob and a floor line. */
    private fun door(): Path {
        val p = Path()
        p.moveTo(6f, 21f)
        p.lineTo(6f, 10f)
        p.arcTo(RectF(6f, 4f, 18f, 16f), 180f, 180f)
        p.lineTo(18f, 21f)
        p.addPath(lines(3f, 21f, 21f, 21f))
        p.addPath(circles(15f, 14f, 0.8f))
        return p
    }

    private fun skull(): Path {
        val p = Path()
        p.moveTo(8f, 18f)
        p.lineTo(8f, 15f)
        p.cubicTo(6.4f, 14.1f, 5f, 12.6f, 5f, 10f)
        p.arcTo(RectF(5f, 3f, 19f, 17f), 180f, 180f)
        p.cubicTo(19f, 12.6f, 17.6f, 14.1f, 16f, 15f)
        p.lineTo(16f, 18f)
        p.close()
        p.addPath(circles(9.5f, 10f, 1f, 14.5f, 10f, 1f))
        p.addPath(lines(10f, 21f, 14f, 21f))
        return p
    }
}
