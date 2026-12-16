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

    private final GameState game;
    private final int player;
    private final int rotation;
    private final int color;
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String lifeText;
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float localX; // set by toLocal()

    private static final int LONG_PRESS_MS = 500, DELTA_CLEAR_MS = 2000;
    private int delta;            // sum of recent changes, shown until DELTA_CLEAR_MS without taps
    private String deltaText;     // null = hidden
    private int pressStep;        // +1 right / -1 left half under the finger, 0 = middle band (keypad)
    private boolean longPressed;  // true once the ±10 repeat has fired: UP adds nothing

    private final Runnable clearDelta = () -> {
        delta = 0;
        deltaText = null;
        invalidate();
    };
    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            longPressed = true;
            applyLife(pressStep * 10);
            postDelayed(this, LONG_PRESS_MS);
        }
    };

    public TileView(Context ctx, GameState game, int player, int rotation, int color) {
        super(ctx);
        this.game = game;
        this.player = player;
        this.rotation = rotation;
        this.color = color;
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);
        small.setColor(Color.WHITE);
        small.setTextAlign(Paint.Align.CENTER);
        hint.setColor(0x80FFFFFF); // half-transparent: guide, not content
        hint.setTextAlign(Paint.Align.CENTER);
        lifeText = String.valueOf(game.life[player]);
    }

    private boolean sideways() {
        return rotation == 90 || rotation == 270;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        // Text size from the local frame, fixed after layout: no measuring in onDraw.
        float lw = sideways() ? h : w, lh = sideways() ? w : h;
        text.setTextSize(Math.min(lh * 0.45f, lw * 0.3f));
        small.setTextSize(text.getTextSize() * 0.4f);
        hint.setTextSize(text.getTextSize() * 0.5f);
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
        c.drawText(lifeText, lw / 2f, lh / 2f - (text.ascent() + text.descent()) / 2f, text);
        float hintY = lh / 2f - (hint.ascent() + hint.descent()) / 2f;
        c.drawText("\u2212", lw * 0.08f, hintY, hint);
        c.drawText("+", lw * 0.92f, hintY, hint);
        if (deltaText != null) c.drawText(deltaText, lw / 2f, lh * 0.2f - small.ascent() / 2f, small);
        c.restore();
    }

    /** Screen point -> player's frame (inverse of the canvas rotation in onDraw). Only X is needed. */
    private void toLocal(float x, float y) {
        int w = getWidth(), h = getHeight();
        if (rotation == 90) localX = y;
        else if (rotation == 180) localX = w - x;
        else if (rotation == 270) localX = h - y;
        else localX = x;
    }

    /** Changes life, adds to the temporary delta and restarts its clear timer. Also used by the keypad. */
    public void applyLife(int d) {
        if (d == 0) return;
        game.changeLife(player, d);
        lifeText = String.valueOf(game.life[player]); // allocate on change, not in onDraw
        delta += d;
        deltaText = delta > 0 ? "+" + delta : String.valueOf(delta);
        removeCallbacks(clearDelta);
        postDelayed(clearDelta, DELTA_CLEAR_MS);
        invalidate();
    }

    public int life() {
        return game.life[player];
    }

    public int rotation() {
        return rotation;
    }

    /**
     * Right half +1, left half -1 (player's frame); hold = ±10 every LONG_PRESS_MS.
     * ponytail: middle band (20% of width) opens the keypad on tap; widen it if taps miss.
     */
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                toLocal(e.getX(), e.getY());
                float lw = sideways() ? getHeight() : getWidth();
                pressStep = Math.abs(localX - lw / 2f) < lw * 0.1f ? 0 : localX > lw / 2f ? 1 : -1;
                longPressed = false;
                if (pressStep != 0) postDelayed(repeat, LONG_PRESS_MS);
                break;
            case MotionEvent.ACTION_UP:
                removeCallbacks(repeat);
                if (longPressed) break;
                if (pressStep == 0) ((MainActivity) getContext()).showKeypad(this);
                else applyLife(pressStep);
                break;
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(repeat);
                break;
        }
        return true;
    }
}
