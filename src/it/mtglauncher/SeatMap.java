package it.mtglauncher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * Table map seen from one player ("me"): every seat in its player's color, showing the commander
 * damage that seat's commander dealt to me (my own seat too: my commander can hit me). Used as the mini map on a tile and as the big map
 * in the player screen (stretched to its box, "−"/"+" buttons, used like the tile: tap ±1, hold ±10).
 * Allocates only in the constructor, layout() and update(): draw() is safe in onDraw.
 */
class SeatMap {

    private final GameState game;
    private final int me;
    private final int[] colors;
    private final String[] names;
    private final String[] fallback; // "player N" when no name is set
    private final float[][] seen;   // seats as fractions of my frame
    private final float aspect;     // map width / height in my frame
    private final boolean controls;
    private final RectF[] rects;    // seats in px, after layout()
    private final RectF[] minus, plus; // where the faint "−"/"+" go (controls only); touch is by half seat
    private final RectF bounds = new RectF();
    private final String[] values;
    private final Paint fill = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint();
    private float gap;

    /** tableW/tableH: the table's size on screen, for the map's proportions. */
    SeatMap(GameState game, int me, int rotation, float[][] seats, int[] colors, String[] names,
            float tableW, float tableH, boolean controls) {
        this.game = game;
        this.me = me;
        this.colors = colors;
        this.names = names;
        fallback = new String[seats.length];
        for (int p = 0; p < seats.length; p++) fallback[p] = "player " + (p + 1);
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
        text.setColor(Ui.TEXT);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(controls ? Ui.LIGHT : Ui.REGULAR);
        hint.setColor(Ui.HINT); // same faint "−"/"+" as the tile
        hint.setTextAlign(Paint.Align.CENTER);
        hint.setTypeface(Ui.THIN);
        label.setColor(Ui.TEXT);
        label.setTypeface(Ui.REGULAR);
        label.setTextSize(Ui.dp(18));
        ring.setColor(Ui.TEXT);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dp(Ui.STROKE));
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
        gap = Math.max(Ui.dp(Ui.GAP) / 2f, w * 0.008f);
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
        float baseline = -(text.ascent() + text.descent()) / 2f;
        float hintBaseline = -(hint.ascent() + hint.descent()) / 2f;
        if (!controls) { // on the tile: black ground like the table, so a color like the tile's stays apart
            fill.setColor(Ui.GROUND);
            c.drawRect(bounds, fill);
        }
        for (int p = 0; p < rects.length; p++) {
            RectF r = rects[p];
            if (p == me) { // my own seat: outline only, so I can tell it apart
                float i = ring.getStrokeWidth() / 2f;
                c.drawRect(r.left + i, r.top + i, r.right - i, r.bottom - i, ring);
            } else {
                fill.setColor(colors[p]);
                c.drawRect(r, fill);
            }
            c.drawText(values[p], r.centerX(), r.centerY() + baseline, text);
            if (controls) {
                c.drawText("−", minus[p].centerX(), minus[p].centerY() + hintBaseline, hint);
                c.drawText("+", plus[p].centerX(), plus[p].centerY() + hintBaseline, hint);
                String l = p == me ? "own commander" : names[p] != null ? names[p] : fallback[p];
                c.drawText(l, r.left + Ui.dp(12), r.bottom - Ui.dp(8) - label.descent(), label);
            }
        }
    }

    /** Seat under the point (mine included), or -1 in the gaps. */
    int seatAt(float x, float y) {
        for (int p = 0; p < rects.length; p++) if (rects[p].contains(x, y)) return p;
        return -1;
    }

    /** Like the tile: left half of the seat -1, right half +1 (no need to hit the "−"/"+"). */
    int buttonAt(int seat, float x, float y) {
        return x < rects[seat].centerX() ? -1 : 1;
    }
}
