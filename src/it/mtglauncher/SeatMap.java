package it.mtglauncher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * Table map seen from one player ("me"): every seat in its player's color, each opponent's seat
 * showing the commander damage it dealt to me. Used as the mini map on a tile and as the big map
 * in the player screen (stretched to its box, "−"/"+" buttons, used like the tile: tap ±1, hold ±10).
 * Allocates only in the constructor, layout() and update(): draw() is safe in onDraw.
 */
class SeatMap {

    private final GameState game;
    private final int me;
    private final int[] colors;
    private final float[][] seen;   // seats as fractions of my frame
    private final float aspect;     // map width / height in my frame
    private final boolean controls;
    private final RectF[] rects;    // seats in px, after layout()
    private final RectF[] minus, plus; // touch areas of the "−"/"+" (controls only, not drawn)
    private final RectF bounds = new RectF();
    private final String[] values;
    private final Paint fill = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float gap;

    /** tableW/tableH: the table's size on screen, for the map's proportions. */
    SeatMap(GameState game, int me, int rotation, float[][] seats, int[] colors,
            float tableW, float tableH, boolean controls) {
        this.game = game;
        this.me = me;
        this.colors = colors;
        this.controls = controls;
        seen = Seats.seen(seats, rotation);
        aspect = rotation == 90 || rotation == 270 ? tableH / tableW : tableW / tableH;
        rects = new RectF[seats.length];
        minus = new RectF[seats.length];
        plus = new RectF[seats.length];
        for (int p = 0; p < rects.length; p++) {
            rects[p] = new RectF();
            minus[p] = new RectF();
            plus[p] = new RectF();
        }
        values = new String[seats.length];
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);
        hint.setColor(0x80FFFFFF); // same faint "−"/"+" as the tile
        hint.setTextAlign(Paint.Align.CENTER);
        update();
    }

    /**
     * Fits the map, centered, in the given box of my frame: same proportions as the table, or
     * (with controls) stretched to the whole box so the seats and buttons are as big as possible.
     */
    void layout(float left, float top, float maxW, float maxH) {
        float w = controls ? maxW : Math.min(maxW, maxH * aspect), h = controls ? maxH : w / aspect;
        bounds.set(left + (maxW - w) / 2, top + (maxH - h) / 2, 0, 0);
        bounds.right = bounds.left + w;
        bounds.bottom = bounds.top + h;
        gap = Math.max(2, w * 0.01f);
        float smallest = Float.MAX_VALUE;
        for (int p = 0; p < rects.length; p++) {
            float[] s = seen[p];
            rects[p].set(bounds.left + s[Seats.X] * w + gap, bounds.top + s[Seats.Y] * h + gap,
                bounds.left + (s[Seats.X] + s[Seats.W]) * w - gap, bounds.top + (s[Seats.Y] + s[Seats.H]) * h - gap);
            RectF r = rects[p];
            smallest = Math.min(smallest, Math.min(r.width(), r.height()));
            float b = Math.min(r.width() * 0.3f, r.height() * 0.8f), pad = b * 0.1f; // square button side
            minus[p].set(r.left + pad, r.centerY() - b / 2, r.left + pad + b, r.centerY() + b / 2);
            plus[p].set(r.right - pad - b, r.centerY() - b / 2, r.right - pad, r.centerY() + b / 2);
        }
        text.setTextSize(smallest * (controls ? 0.45f : 0.6f));
        hint.setTextSize(minus[0].width() * 0.7f);
    }

    /** Rebuilds the cached damage strings. Call after commander damage changes. */
    void update() {
        for (int p = 0; p < values.length; p++) values[p] = String.valueOf(game.commander[me][p]);
    }

    RectF bounds() {
        return bounds;
    }

    void draw(Canvas c) {
        fill.setColor(0x80000000);
        c.drawRect(bounds, fill);
        float baseline = -(text.ascent() + text.descent()) / 2f;
        float hintBaseline = -(hint.ascent() + hint.descent()) / 2f;
        for (int p = 0; p < rects.length; p++) {
            RectF r = rects[p];
            fill.setColor(colors[p]);
            fill.setAlpha(p == me ? 0x50 : 0xFF); // my own seat: faded, no number
            c.drawRect(r, fill);
            if (p == me) continue;
            c.drawText(values[p], r.centerX(), r.centerY() + baseline, text);
            if (controls) {
                c.drawText("−", minus[p].centerX(), minus[p].centerY() + hintBaseline, hint);
                c.drawText("+", plus[p].centerX(), plus[p].centerY() + hintBaseline, hint);
            }
        }
    }

    /** Opponent seat under the point, or -1 (my own seat and gaps count as none). */
    int opponentAt(float x, float y) {
        for (int p = 0; p < rects.length; p++) if (p != me && rects[p].contains(x, y)) return p;
        return -1;
    }

    /** -1 on the "−" button, +1 on the "+" button, 0 elsewhere in the seat. */
    int buttonAt(int seat, float x, float y) {
        if (minus[seat].contains(x, y)) return -1;
        return plus[seat].contains(x, y) ? 1 : 0;
    }
}
