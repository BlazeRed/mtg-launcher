package it.mtglauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View

/**
 * One player tile drawn on a Canvas, rotated 0/90/180/270° toward its player.
 * "Local" = the player's own frame: for 90/270 width and height are swapped.
 * 90 = player sits on the screen's left side, 270 = right side, 180 = top side.
 * Look (see Ui): markers top-left (monarch, initiative, ascend, poison N, experience N, tax N),
 * starter flag top-right, life centered, name bottom-left, mini map bottom-right.
 */
class TileView(
    ctx: Context,
    val game: GameState,
    private val player: Int,
    private val seats: Array<Seat>,
    private val colors: IntArray,     // every player's color (shared, changed from the player screen)
    private val names: Array<String?>, // every player's name, null = none (shared)
) : View(ctx) {

    private val seatRotation = seats[player].rotation
    private var map: SeatMap? = null // mini map: commander damage taken, per seat
    private val life = Paint(Paint.ANTI_ALIAS_FLAG)
    private val delta = Paint(Paint.ANTI_ALIAS_FLAG)
    private val counters = Paint(Paint.ANTI_ALIAS_FLAG)
    private val name = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val border = Paint()
    private lateinit var iconStroke: Paint        // these three are set in onSizeChanged, before any draw
    private lateinit var flagStroke: Paint
    private lateinit var flag: Path               // starter flag, already at its place
    private val markerIcons = Array(6) { Path() }   // at (0,0), MARKER size; translated in onDraw
    private val markerKind = IntArray(6)            // markers shown now, in order
    private val markerText = arrayOfNulls<String>(6)
    private val markerX = FloatArray(6)
    private var markers = 0
    private var margin = 0f
    private var flagSize = 0f
    private var markerSize = 0f
    private var nameMax = 0f
    private var countersSize = 0f
    private var nameSize = 0f
    private var localX = 0f // set by toLocal()
    private var localY = 0f

    private var lifeText = ""
    private var nameText: String? = null  // null = no name
    private var deltaSum = 0              // sum of recent changes, shown until DELTA_CLEAR_MS without taps
    private var deltaText: String? = null // null = hidden
    private var starter = false           // high roll winner: crown + white border until the first life change
    private var press = Press.KEYPAD      // where the finger went down
    private var handled = false           // long press fired: UP adds nothing

    private val clearDelta = Runnable {
        deltaSum = 0
        deltaText = null
        invalidate()
    }
    private val repeat = object : Runnable {
        override fun run() {
            handled = true
            applyLife(press.step * 10)
            postDelayed(this, LONG_PRESS_MS.toLong())
        }
    }

    init {
        life.typeface = Ui.REGULAR
        delta.typeface = Ui.REGULAR
        name.typeface = Ui.BOLD
        counters.typeface = Ui.REGULAR
        hint.typeface = Ui.REGULAR
        for (p in arrayOf(life, delta, counters, name)) p.color = Ui.TEXT
        counters.alpha = 0xD9
        hint.color = Ui.HINT
        life.textAlign = Paint.Align.CENTER
        delta.textAlign = Paint.Align.CENTER
        hint.textAlign = Paint.Align.CENTER
        border.color = Ui.TEXT
        border.style = Paint.Style.STROKE
        border.strokeWidth = (2 * Ui.dp(Ui.RING)).toFloat() // half falls outside the view: RING shows
        refresh() // name may already be set (restart keeps names)
    }

    private fun sideways(): Boolean = seatRotation == 90 || seatRotation == 270

    private fun localWidth(): Float = (if (sideways()) height else width).toFloat()

    /** Sizes fixed here from the tile's local size and Ui tokens: no measuring in onDraw. */
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val lw = (if (sideways()) h else w).toFloat()
        val lh = (if (sideways()) w else h).toFloat()
        margin = minOf(Ui.dp(Ui.MARGIN).toFloat(), lh * 0.06f)
        life.textSize = minOf(lh * Ui.LIFE, lw * 0.3f)
        delta.textSize = life.textSize * 0.3f
        hint.textSize = life.textSize * 0.45f
        countersSize = minOf(Ui.dp(Ui.SECTION).toFloat(), lh * 0.07f)
        nameSize = minOf(Ui.dp(34f).toFloat(), lh * 0.1f)
        flagSize = minOf(Ui.dp(44f).toFloat(), lh * 0.12f)
        flag = Icons.scaled(Icons.FLAG, lw - margin - flagSize, margin, flagSize)
        flagStroke = Icons.stroke(Ui.TEXT, flagSize)
        markerSize = countersSize * 1.3f
        iconStroke = Icons.stroke(Ui.TEXT, markerSize)
        val icons = arrayOf(Icons.CROWN, Icons.DOOR, Icons.CITY, Icons.POISON, Icons.EXP, Icons.TAX)
        for (i in icons.indices) markerIcons[i] = Icons.scaled(icons[i], 0f, 0f, markerSize)
        // Box sized from the height too, so narrow tiles (5-6 players) keep a readable map.
        // Side seats (5-6 players) are long and low, with room beside the life: a taller, narrower box.
        val mapW = lw * (if (sideways()) 0.28f else 0.34f)
        val mapH = lh * (if (sideways()) 0.3f else 0.26f)
        map = SeatMap(game, player, seatRotation, seats, colors, names, false).apply {
            layout(lw - margin - mapW, lh - margin - mapH, mapW, mapH)
        }
        nameMax = lw - 3 * margin - mapW
        refresh() // markers need the sizes above
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawColor(colors[player])
        c.save()
        if (seatRotation == 90) {
            c.translate(w, 0f)
            c.rotate(90f)
        } else if (seatRotation == 180) {
            c.translate(w, h)
            c.rotate(180f)
        } else if (seatRotation == 270) {
            c.translate(0f, h)
            c.rotate(270f)
        }
        val lw = if (sideways()) h else w
        val lh = if (sideways()) w else h
        c.drawText(lifeText, lw / 2f, lh * 0.45f - (life.ascent() + life.descent()) / 2f, life)
        val hintY = lh * 0.45f - (hint.ascent() + hint.descent()) / 2f
        c.drawText("−", lw * 0.07f, hintY, hint)
        c.drawText("+", lw * 0.93f, hintY, hint)
        deltaText?.let { c.drawText(it, lw / 2f, lh * 0.17f - delta.ascent() / 2f, delta) }
        val textY = margin + markerSize / 2f - (counters.ascent() + counters.descent()) / 2f
        for (i in 0 until markers) {
            c.save()
            c.translate(markerX[i], margin) // translate only: scaling a path blurs it
            c.drawPath(markerIcons[markerKind[i]], iconStroke)
            c.restore()
            val t = markerText[i]
            if (t != null) c.drawText(t, markerX[i] + markerSize * 1.15f, textY, counters)
        }
        if (starter) c.drawPath(flag, flagStroke)
        nameText?.let { c.drawText(it, margin, lh - margin - name.descent(), name) }
        map?.draw(c)
        c.restore()
        if (game.isOut(player)) c.drawColor(Ui.OUT)
        if (starter) c.drawRect(0f, 0f, w, h, border)
    }

    /** Screen point -> player's frame (inverse of the canvas rotation in onDraw). */
    private fun toLocal(x: Float, y: Float) {
        val w = width
        val h = height
        if (seatRotation == 90) {
            localX = y
            localY = w - x
        } else if (seatRotation == 180) {
            localX = w - x
            localY = h - y
        } else if (seatRotation == 270) {
            localX = h - y
            localY = x
        } else {
            localX = x
            localY = y
        }
    }

    /** Changes life, adds to the temporary delta and restarts its clear timer. Also used by the keypad. */
    fun applyLife(d: Int) {
        game.changeLife(player, d)
        lifeChanged(d)
    }

    /** Call after any change that moved life by d (e.g. commander damage): updates text and delta. */
    fun lifeChanged(d: Int) {
        if (d == 0) return
        deltaSum += d
        deltaText = if (deltaSum > 0) "+$deltaSum" else "−${-deltaSum}"
        (context as MainActivity).clearStarter()
        removeCallbacks(clearDelta)
        postDelayed(clearDelta, DELTA_CLEAR_MS.toLong())
        refresh()
    }

    /** Who starts: crown and white border. */
    fun setStarter(s: Boolean) {
        if (starter == s) return
        starter = s
        invalidate()
    }

    /** Rebuilds the cached strings from GameState and redraws. Called on change, never in onDraw. */
    fun refresh() {
        lifeText = game.life[player].toString()
        nameText = names[player] ?: "player ${player + 1}"
        fitTexts() // before marker(): it measures with the counters paint
        markers = 0
        if (markerSize > 0) { // sized
            var x = margin
            if (game.monarch == player) x = marker(0, null, x)
            if (game.initiative == player) x = marker(1, null, x)
            if (game.ascended[player]) x = marker(2, null, x)
            if (game.poison[player] > 0) x = marker(3, game.poison[player].toString(), x)
            if (game.experience[player] > 0) x = marker(4, game.experience[player].toString(), x)
            if (game.tax[player] > 0) marker(5, game.tax[player].toString(), x)
        }
        map?.update()
        invalidate()
    }

    /** Adds marker k at x (icon, then its number if any); returns where the next one starts. */
    private fun marker(k: Int, text: String?, x: Float): Float {
        markerKind[markers] = k
        markerText[markers] = text
        markerX[markers++] = x
        var next = x + markerSize * 1.15f
        if (text != null) next += counters.measureText(text)
        return next + markerSize * 0.6f
    }

    /** Markers text at its token size; name shrunk to fit beside the mini map. */
    private fun fitTexts() {
        counters.textSize = countersSize
        fit(name, nameText, nameSize, nameMax)
    }

    fun player(): Int = player

    fun life(): Int = game.life[player]

    fun rotation(): Int = seatRotation

    /**
     * Right half +1, left half -1 (player's frame); hold = ±10 every LONG_PRESS_MS.
     * Tap on the mini map opens the player screen (commander damage map + counters).
     * ponytail: middle band (20% of width) opens the keypad on tap; widen it if taps miss.
     */
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                toLocal(e.x, e.y)
                val lw = localWidth()
                press = if (map?.bounds()?.contains(localX, localY) == true) Press.MAP
                else if (Math.abs(localX - lw / 2f) < lw * 0.1f) Press.KEYPAD
                else if (localX > lw / 2f) Press.PLUS else Press.MINUS
                handled = false
                if (press.step != 0) postDelayed(repeat, LONG_PRESS_MS.toLong())
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(repeat)
                if (!handled) {
                    when (press) {
                        Press.MAP -> (context as MainActivity).showPlayer(this)
                        Press.KEYPAD -> (context as MainActivity).showKeypad(this)
                        Press.MINUS, Press.PLUS -> applyLife(press.step)
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> removeCallbacks(repeat)
        }
        return true
    }

    /** Right half +1, left half -1, middle band keypad, mini map player screen. */
    private enum class Press(val step: Int) { MINUS(-1), PLUS(1), KEYPAD(0), MAP(0) }

    companion object {
        const val LONG_PRESS_MS = 500
        private const val DELTA_CLEAR_MS = 2000

        private fun fit(p: Paint, s: String?, size: Float, max: Float) {
            p.textSize = size
            if (s == null || max <= 0) return
            val width = p.measureText(s)
            if (width > max) p.textSize = size * max / width
        }
    }
}
