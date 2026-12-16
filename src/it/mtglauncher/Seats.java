package it.mtglauncher;

/**
 * Where each player sits on a landscape tablet lying flat. No Android imports (checked on the JVM).
 * Rows on the long sides (top row 180°); with 5-6 players one seat per short side (left 90°,
 * right 270°). Player index follows turn order (clockwise seen from above): bottom row
 * right->left, left side, top row left->right, right side.
 * One source for the table layout, the mini map on each tile and the map in the player screen.
 */
public final class Seats {

    public static final int X = 0, Y = 1, W = 2, H = 3, ROT = 4;

    private Seats() { }

    /** seats[p] = {x, y, w, h, rotation}, x/y/w/h as fractions of the table. */
    public static float[][] of(int players) {
        float[][] s = new float[players][];
        int sides = Math.max(0, players - 4);
        int top = players >= 4 ? 2 : 1;
        int bottom = players - sides - top;
        float units = 2 + sides;          // side seats are as wide as one of the two center columns
        float x0 = sides >= 1 ? 1 : 0;    // center starts after the left seat
        for (int k = 0; k < bottom; k++) {
            s[bottom - 1 - k] = seat((x0 + k * 2f / bottom) / units, 0.5f, 2f / bottom / units, 0.5f, 0);
        }
        int next = bottom;
        if (sides >= 1) s[next++] = seat(0, 0, 1 / units, 1, 90);
        for (int k = 0; k < top; k++) {
            s[next++] = seat((x0 + k * 2f / top) / units, 0, 2f / top / units, 0.5f, 180);
        }
        if (sides == 2) s[next] = seat((x0 + 2) / units, 0, 1 / units, 1, 270);
        return s;
    }

    /**
     * The same seats as seen by a player at the given rotation: fractions of that player's
     * frame (for 90/270 the table's width and height are swapped). Inverse of the tile rotation.
     */
    public static float[][] seen(float[][] seats, int rotation) {
        float[][] l = new float[seats.length][];
        for (int p = 0; p < seats.length; p++) {
            float x = seats[p][X], y = seats[p][Y], w = seats[p][W], h = seats[p][H];
            if (rotation == 90) l[p] = seat(y, 1 - x - w, h, w, 0);
            else if (rotation == 180) l[p] = seat(1 - x - w, 1 - y - h, w, h, 0);
            else if (rotation == 270) l[p] = seat(1 - y - h, x, h, w, 0);
            else l[p] = seat(x, y, w, h, 0);
        }
        return l;
    }

    /** Where the tiles meet: middle of the long-side rows, between them ({x, y} as table fractions). */
    public static float[] center(float[][] seats) {
        float left = 1, right = 0;
        for (float[] s : seats) {
            if (s[ROT] == 0) { left = Math.min(left, s[X]); right = Math.max(right, s[X] + s[W]); }
        }
        return new float[] {(left + right) / 2, 0.5f};
    }

    private static float[] seat(float x, float y, float w, float h, int rotation) {
        return new float[] {x, y, w, h, rotation};
    }
}
