package it.mtglauncher

/**
 * Where each player sits on a landscape tablet lying flat. No Android imports (checked on the JVM).
 * Rows on the long sides (top row 180°); with 5-6 players one seat per short side (left 90°,
 * right 270°). Player index follows turn order (clockwise seen from above): bottom row
 * right->left, left side, top row left->right, right side.
 * One source for the table layout, the mini map on each tile and the map in the player screen.
 */
/** A seat: position and size as fractions of the table, rotation in degrees toward its player. */
data class Seat(val x: Float, val y: Float, val w: Float, val h: Float, val rotation: Int)

object Seats {

    /** seats[p] is where player p sits. */
    fun of(players: Int): Array<Seat> {
        val s = arrayOfNulls<Seat>(players)
        val sides = maxOf(0, players - 4)
        val top = if (players >= 4) 2 else 1
        val bottom = players - sides - top
        val units = 2f + sides                       // side seats are as wide as one of the two center columns
        val x0 = if (sides >= 1) 1f else 0f          // center starts after the left seat
        for (k in 0 until bottom) {
            s[bottom - 1 - k] = Seat((x0 + k * 2f / bottom) / units, 0.5f, 2f / bottom / units, 0.5f, 0)
        }
        var next = bottom
        if (sides >= 1) s[next++] = Seat(0f, 0f, 1 / units, 1f, 90)
        for (k in 0 until top) {
            s[next++] = Seat((x0 + k * 2f / top) / units, 0f, 2f / top / units, 0.5f, 180)
        }
        if (sides == 2) s[next] = Seat((x0 + 2) / units, 0f, 1 / units, 1f, 270)
        return s.requireNoNulls()
    }

    /**
     * The same seats as seen by a player at the given rotation: fractions of that player's
     * frame (for 90/270 the table's width and height are swapped). Inverse of the tile rotation.
     */
    fun seen(seats: Array<Seat>, rotation: Int): Array<Seat> = Array(seats.size) { p ->
        val s = seats[p]
        when (rotation) {
            90 -> Seat(s.y, 1 - s.x - s.w, s.h, s.w, 0)
            180 -> Seat(1 - s.x - s.w, 1 - s.y - s.h, s.w, s.h, 0)
            270 -> Seat(1 - s.y - s.h, s.x, s.h, s.w, 0)
            else -> Seat(s.x, s.y, s.w, s.h, 0)
        }
    }

    /** Where the tiles meet: middle of the long-side rows, between them ({x, y} as table fractions). */
    fun center(seats: Array<Seat>): FloatArray {
        var left = 1f
        var right = 0f
        for (s in seats) {
            if (s.rotation == 0) {
                left = minOf(left, s.x)
                right = maxOf(right, s.x + s.w)
            }
        }
        return floatArrayOf((left + right) / 2, 0.5f)
    }
}
