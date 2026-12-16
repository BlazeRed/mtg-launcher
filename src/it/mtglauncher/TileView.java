package it.mtglauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/**
 * One player tile drawn on a Canvas, rotated 0/90/180/270° toward its player.
 * "Local" = the player's own frame: for 90/270 width and height are swapped.
 * 90 = player sits on the screen's left side, 270 = right side, 180 = top side.
 */
public class TileView extends View {

    static final int LONG_PRESS_MS = 500;
    private static final int DELTA_CLEAR_MS = 2000;
    private static final int OUT_DIM = 0xA0000000;

    private final GameState game;
    private final int player;
    private final int rotation;
    private final int color;
    private final int[] colors;     // every player's color, for the mini map
    private final float[][] seats;
    private SeatMap map;            // mini map: commander damage taken, per opponent seat
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint counters = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float localX, localY; // set by toLocal()

    private String lifeText;
    private String countersText;  // poison, commander, extra counters; null = all zero
    private int delta;            // sum of recent changes, shown until DELTA_CLEAR_MS without taps
    private String deltaText;     // null = hidden
    private static final int ON_MAP = 2;
    private int pressStep;        // +1 right / -1 left half, 0 = middle band (keypad), ON_MAP
    private boolean handled;      // long press fired: UP adds nothing

    private final Runnable clearDelta = () -> {
        delta = 0;
        deltaText = null;
        invalidate();
    };
    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            handled = true;
            applyLife(pressStep * 10);
            postDelayed(this, LONG_PRESS_MS);
        }
    };

    public TileView(Context ctx, GameState game, int player, float[][] seats, int[] colors) {
        super(ctx);
        this.game = game;
        this.player = player;
        this.seats = seats;
        this.rotation = (int) seats[player][Seats.ROT];
        this.colors = colors;
        this.color = colors[player];
        for (Paint p : new Paint[] {text, small, counters}) {
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
        }
        hint.setColor(0x80FFFFFF); // half-transparent: guide, not content
        hint.setTextAlign(Paint.Align.CENTER);
        lifeText = String.valueOf(game.life[player]);
    }

    private boolean sideways() {
        return rotation == 90 || rotation == 270;
    }

    private float localWidth() {
        return sideways() ? getHeight() : getWidth();
    }

    /**
     * Local layout, as fractions of the tile height: counters line 0.07, delta 0.17,
     * life 0.45, mini map 0.66-0.96 (on very wide tiles: right of the life total instead).
     * Sizes fixed here: no measuring in onDraw.
     */
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float lw = sideways() ? h : w, lh = sideways() ? w : h;
        text.setTextSize(Math.min(lh * 0.4f, lw * 0.3f));
        small.setTextSize(text.getTextSize() * 0.4f);
        View table = (View) getParent();
        map = new SeatMap(game, player, rotation, seats, colors, table.getWidth(), table.getHeight(), false);
        if (lw > 2.2f * lh) map.layout(lw * 0.62f, lh * 0.15f, lw * 0.24f, lh * 0.7f);
        else map.layout(lw * 0.25f, lh * 0.66f, lw * 0.5f, lh * 0.3f);
        hint.setTextSize(text.getTextSize() * 0.5f);
        fitCounters();
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawColor(color);
        c.save();
        if (rotation == 90) { c.translate(w, 0); c.rotate(90); }
        else if (rotation == 180) { c.translate(w, h); c.rotate(180); }
        else if (rotation == 270) { c.translate(0, h); c.rotate(270); }
        float lw = sideways() ? h : w, lh = sideways() ? w : h;
        c.drawText(lifeText, lw / 2f, lh * 0.45f - (text.ascent() + text.descent()) / 2f, text);
        float hintY = lh * 0.45f - (hint.ascent() + hint.descent()) / 2f;
        c.drawText("−", lw * 0.08f, hintY, hint);
        c.drawText("+", lw * 0.92f, hintY, hint);
        if (deltaText != null) c.drawText(deltaText, lw / 2f, lh * 0.17f - small.ascent() / 2f, small);
        if (countersText != null) {
            c.drawText(countersText, lw / 2f, lh * 0.07f - (counters.ascent() + counters.descent()) / 2f, counters);
        }
        if (map != null) map.draw(c);
        c.restore();
        if (game.isOut(player)) c.drawColor(OUT_DIM);
    }

    /** Screen point -> player's frame (inverse of the canvas rotation in onDraw). */
    private void toLocal(float x, float y) {
        int w = getWidth(), h = getHeight();
        if (rotation == 90) { localX = y; localY = w - x; }
        else if (rotation == 180) { localX = w - x; localY = h - y; }
        else if (rotation == 270) { localX = h - y; localY = x; }
        else { localX = x; localY = y; }
    }

    /** Changes life, adds to the temporary delta and restarts its clear timer. Also used by the keypad. */
    public void applyLife(int d) {
        game.changeLife(player, d);
        lifeChanged(d);
    }

    /** Call after any change that moved life by d (e.g. commander damage): updates text and delta. */
    public void lifeChanged(int d) {
        if (d == 0) return;
        delta += d;
        deltaText = delta > 0 ? "+" + delta : String.valueOf(delta);
        removeCallbacks(clearDelta);
        postDelayed(clearDelta, DELTA_CLEAR_MS);
        refresh();
    }

    /** Rebuilds the cached strings from GameState and redraws. Called on change, never in onDraw. */
    public void refresh() {
        lifeText = String.valueOf(game.life[player]);
        StringBuilder sb = new StringBuilder();
        if (game.poison[player] > 0) sb.append("Poison ").append(game.poison[player]).append("   ");
        for (int i = 0; i < GameState.EXTRA_NAMES.length; i++) {
            int v = game.extra[player][i];
            if (v > 0) sb.append(GameState.EXTRA_NAMES[i]).append(' ').append(v).append("   ");
        }
        countersText = sb.length() == 0 ? null : sb.toString().trim();
        fitCounters();
        if (map != null) map.update();
        invalidate();
    }

    /** Counters line: at most the delta size, shrunk to fit the tile width. */
    private void fitCounters() {
        float lh = sideways() ? getWidth() : getHeight();
        counters.setTextSize(Math.min(small.getTextSize(), lh * 0.09f));
        if (countersText == null) return;
        float max = localWidth() * 0.9f, width = counters.measureText(countersText);
        if (width > max) counters.setTextSize(counters.getTextSize() * max / width);
    }

    public int player() {
        return player;
    }

    public int life() {
        return game.life[player];
    }

    public int rotation() {
        return rotation;
    }

    /**
     * Right half +1, left half -1 (player's frame); hold = ±10 every LONG_PRESS_MS.
     * Tap on the mini map opens the player screen (commander damage map + counters).
     * ponytail: middle band (20% of width) opens the keypad on tap; widen it if taps miss.
     */
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                toLocal(e.getX(), e.getY());
                float lw = localWidth();
                if (map != null && map.bounds().contains(localX, localY)) pressStep = ON_MAP;
                else pressStep = Math.abs(localX - lw / 2f) < lw * 0.1f ? 0 : localX > lw / 2f ? 1 : -1;
                handled = false;
                if (pressStep == 1 || pressStep == -1) postDelayed(repeat, LONG_PRESS_MS);
                break;
            case MotionEvent.ACTION_UP:
                removeCallbacks(repeat);
                if (handled) break;
                if (pressStep == ON_MAP) ((MainActivity) getContext()).showPlayer(this);
                else if (pressStep == 0) ((MainActivity) getContext()).showKeypad(this);
                else applyLife(pressStep);
                break;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(repeat);
                break;
        }
        return true;
    }
}
