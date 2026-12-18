package it.wizado

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.Xml
import android.view.View
import org.xmlpull.v1.XmlPullParser

/**
 * The mascot: a wizard frog, the only filled, colored figure of the UI. Drawn from the SVGs in
 * assets/images/ (full body, or head only), fit-centered. The skin (SKIN in the SVG) takes the
 * player's color; hat, staff and eyes keep theirs.
 * Paths are scaled once per size, never through canvas.scale (see Icons).
 */
class Mascot(ctx: Context, full: Boolean) : View(ctx) {

    private val shapes = load(ctx, if (full) "gamadoshi" else "gamadoshi-head")
    private val paths = shapes.map { Path() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var skin = SKIN
    private var scale = 1f

    init {
        paint.strokeCap = Paint.Cap.ROUND
    }

    /** A player's color on the player screen. */
    fun setBody(color: Int) {
        skin = color
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val box = RectF()
        val one = RectF()
        for (shape in shapes) {
            shape.path.computeBounds(one, true)
            one.inset(-shape.stroke / 2, -shape.stroke / 2)
            box.union(one)
        }
        scale = minOf(w / box.width(), h / box.height())
        val m = Matrix()
        m.setTranslate(-box.left, -box.top)
        m.postScale(scale, scale)
        m.postTranslate((w - box.width() * scale) / 2f, (h - box.height() * scale) / 2f)
        for (i in shapes.indices) shapes[i].path.transform(m, paths[i])
    }

    override fun onDraw(c: Canvas) {
        for (i in shapes.indices) {
            val shape = shapes[i]
            paint.style = if (shape.stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
            paint.color = if (shape.color == SKIN) skin else shape.color
            paint.strokeWidth = shape.stroke * scale
            c.drawPath(paths[i], paint)
        }
    }

    /** One fill or one outline, in SVG units; stroke = 0 means fill. */
    private class Shape(val path: Path, val color: Int, val stroke: Float)

    companion object {
        const val NAME = "gamadōshi"

        private const val SKIN = 0xFF695B42.toInt()
        private val TOKEN = Regex("[a-zA-Z]|-?(\\d+(\\.\\d*)?|\\.\\d+)(e-?\\d+)?")
        private val cache = HashMap<String, List<Shape>>()

        private fun load(ctx: Context, name: String): List<Shape> = cache.getOrPut(name) {
            ctx.assets.open("images/$name.svg").use { parse(Xml.newPullParser().apply { setInput(it, null) }) }
        }

        /**
         * Just what Inkscape wrote in these files: path, circle, ellipse, rect, groups, matrix/scale
         * transforms, colors in `style`. Anything else in a path stops with an error.
         */
        private fun parse(xml: XmlPullParser): List<Shape> {
            val shapes = ArrayList<Shape>()
            val stack = arrayListOf(Matrix()) // transform of each open element
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.END_TAG) stack.removeAt(stack.lastIndex)
                if (xml.eventType != XmlPullParser.START_TAG) continue
                val m = Matrix(stack.last())
                xml.getAttributeValue(null, "transform")?.let { m.preConcat(transform(it)) }
                stack.add(m)
                val path = geometry(xml) ?: continue
                path.transform(m)
                val style = (xml.getAttributeValue(null, "style") ?: "").split(';')
                    .associate { it.substringBefore(':') to it.substringAfter(':') }
                paint(style["fill"], style["fill-opacity"])?.let { shapes.add(Shape(path, it, 0f)) }
                paint(style["stroke"], style["stroke-opacity"])?.let {
                    shapes.add(Shape(path, it, m.mapRadius(style["stroke-width"]?.toFloat() ?: 1f)))
                }
            }
            return shapes
        }

        private fun paint(color: String?, opacity: String?): Int? {
            if (color == null || color == "none") return null
            val alpha = ((opacity?.toFloat() ?: 1f) * 255).toInt()
            return Color.parseColor(color) and 0xFFFFFF or (alpha shl 24)
        }

        private fun transform(value: String): Matrix {
            val v = value.substringAfter('(').substringBefore(')').split(',', ' ').map { it.toFloat() }
            val m = Matrix()
            when (value.substringBefore('(')) {
                "matrix" -> m.setValues(floatArrayOf(v[0], v[2], v[4], v[1], v[3], v[5], 0f, 0f, 1f))
                "scale" -> m.setScale(v[0], v.last())
                "translate" -> m.setTranslate(v[0], v.getOrElse(1) { 0f })
                else -> error("transform $value")
            }
            return m
        }

        private fun geometry(xml: XmlPullParser): Path? {
            fun n(name: String) = xml.getAttributeValue(null, name)?.toFloat() ?: 0f
            val p = Path()
            when (xml.name) {
                "path" -> return path(xml.getAttributeValue(null, "d"))
                "circle" -> p.addCircle(n("cx"), n("cy"), n("r"), Path.Direction.CW)
                "ellipse" -> p.addOval(
                    RectF(n("cx") - n("rx"), n("cy") - n("ry"), n("cx") + n("rx"), n("cy") + n("ry")),
                    Path.Direction.CW,
                )
                "rect" -> p.addRoundRect(
                    RectF(n("x"), n("y"), n("x") + n("width"), n("y") + n("height")),
                    n("ry"), n("ry"), Path.Direction.CW,
                )
                else -> return null
            }
            return p
        }

        private fun path(d: String): Path {
            val t = TOKEN.findAll(d).map { it.value }.toList()
            val p = Path()
            var i = 0
            var cmd = ' '
            var x = 0f // current point
            var y = 0f
            var startX = 0f // of the subpath, where Z goes back to
            var startY = 0f
            fun num() = t[i++].toFloat()
            while (i < t.size) {
                if (t[i][0].isLetter()) cmd = t[i++][0]
                val dx = if (cmd.isLowerCase()) x else 0f
                val dy = if (cmd.isLowerCase()) y else 0f
                when (cmd.uppercaseChar()) {
                    'M' -> {
                        x = dx + num()
                        y = dy + num()
                        p.moveTo(x, y)
                        startX = x
                        startY = y
                        cmd = if (cmd == 'm') 'l' else 'L' // further pairs are lines
                    }
                    'L' -> { x = dx + num(); y = dy + num(); p.lineTo(x, y) }
                    'H' -> { x = dx + num(); p.lineTo(x, y) }
                    'V' -> { y = dy + num(); p.lineTo(x, y) }
                    'C' -> {
                        val x1 = dx + num()
                        val y1 = dy + num()
                        val x2 = dx + num()
                        val y2 = dy + num()
                        x = dx + num()
                        y = dy + num()
                        p.cubicTo(x1, y1, x2, y2, x, y)
                    }
                    'Z' -> { p.close(); x = startX; y = startY }
                    else -> error("path command $cmd")
                }
            }
            return p
        }
    }
}
