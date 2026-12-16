package it.mtglauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/**
 * Custom player color: a row of flat hue tiles split by GAP-thin black lines (no gradient), tap or
 * drag to pick. Every tile is as lively as the presets in Ui.PLAYER and dark enough for white text
 * at 3:1.
 */
abstract class HueStrip extends View {

    static final int[] COLORS = new int[48];

    static {
        for (int i = 0; i < COLORS.length; i++) {
            float v = 0.82f; // lively, then darkened just enough for white text
            int c;
            do { // darken until white text reaches 3:1 (luminance <= 0.30)
                c = Color.HSVToColor(new float[] {i * 360f / COLORS.length, 0.55f, v});
                v -= 0.01f;
            } while (luminance(c) > 0.30);
            COLORS[i] = c;
        }
    }

    private final Paint fill = new Paint(), ring = new Paint();
    private int selected = -1;

    HueStrip(Context ctx) {
        super(ctx);
        ring.setColor(Ui.TEXT);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dp(4)); // same ring as the chosen swatch
    }

    /** Called when the user picks a step. */
    abstract void onPick(int color);

    /** Rings the step with this color, if any (none for a preset). */
    void show(int color) {
        selected = -1;
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) selected = i;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth() / (float) COLORS.length, h = getHeight(), g = Ui.dp(Ui.GAP) / 2f;
        for (int i = 0; i < COLORS.length; i++) {
            fill.setColor(COLORS[i]);
            c.drawRect(i * w + g, 0, (i + 1) * w - g, h, fill);
        }
        if (selected >= 0) {
            float r = ring.getStrokeWidth() / 2f;
            c.drawRect(selected * w + g + r, r, (selected + 1) * w - g - r, h - r, ring);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            getParent().requestDisallowInterceptTouchEvent(true);
            int i = Math.max(0, Math.min(COLORS.length - 1, (int) (e.getX() / getWidth() * COLORS.length)));
            if (i != selected) {
                selected = i;
                invalidate();
                onPick(COLORS[i]);
            }
        }
        return true;
    }

    /** WCAG relative luminance. */
    private static double luminance(int c) {
        return 0.2126 * channel(Color.red(c)) + 0.7152 * channel(Color.green(c)) + 0.0722 * channel(Color.blue(c));
    }

    private static double channel(int v) {
        double x = v / 255.0;
        return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    }
}
