package it.mtglauncher

/**
 * Where each player sits on a landscape tablet lying flat. No Android imports (checked on the JVM).
 * Rows on the long sides (top row 180°); with 5-6 players one seat per short side (left 90°,
 * right 270°). Player index follows turn order (clockwise seen from above): bottom row
 * right->left, left side, top row left->right, right side.
 * One source for the table layout, the mini map on each tile and the map in the player screen.
 */
object Seats {

    const val X = 0
    const val Y = 1
    const val W = 2
    const val H = 3
    const val ROT = 4

    /** seats[p] = {x, y, w, h, rotation}, x/y/w/h as fractions of the table. */
    @JvmStatic
    fun of(players: Int): Array<FloatArray> {
        val s = arrayOfNulls<FloatArray>(players)
        val sides = maxOf(0, players - 4)
        val top = if (players >= 4) 2 else 1
        val bottom = players - sides - top
        val units = 2f + sides                       // side seats are as wide as one of the two center columns
        val x0 = if (sides >= 1) 1f else 0f          // center starts after the left seat
        for (k in 0 until bottom) {
            s[bottom - 1 - k] = seat((x0 + k * 2f / bottom) / units, 0.5f, 2f / bottom / units, 0.5f, 0)
        }
        var next = bottom
        if (sides >= 1) s[next++] = seat(0f, 0f, 1 / units, 1f, 90)
        for (k in 0 until top) {
            s[next++] = seat((x0 + k * 2f / top) / units, 0f, 2f / top / units, 0.5f, 180)
        }
        if (sides == 2) s[next] = seat((x0 + 2) / units, 0f, 1 / units, 1f, 270)
        return s.requireNoNulls()
    }

    /**
     * The same seats as seen by a player at the given rotation: fractions of that player's
     * frame (for 90/270 the table's width and height are swapped). Inverse of the tile rotation.
     */
    @JvmStatic
    fun seen(seats: Array<FloatArray>, rotation: Int): Array<FloatArray> = Array(seats.size) { p ->
        val x = seats[p][X]
        val y = seats[p][Y]
        val w = seats[p][W]
        val h = seats[p][H]
        when (rotation) {
            90 -> seat(y, 1 - x - w, h, w, 0)
            180 -> seat(1 - x - w, 1 - y - h, w, h, 0)
            270 -> seat(1 - y - h, x, h, w, 0)
            else -> seat(x, y, w, h, 0)
        }
    }

    /** Where the tiles meet: middle of the long-side rows, between them ({x, y} as table fractions). */
    @JvmStatic
    fun center(seats: Array<FloatArray>): FloatArray {
        var left = 1f
        var right = 0f
        for (s in seats) {
            if (s[ROT] == 0f) {
                left = minOf(left, s[X])
                right = maxOf(right, s[X] + s[W])
            }
        }
        return floatArrayOf((left + right) / 2, 0.5f)
    }

    private fun seat(x: Float, y: Float, w: Float, h: Float, rotation: Int) =
        floatArrayOf(x, y, w, h, rotation.toFloat())
}
