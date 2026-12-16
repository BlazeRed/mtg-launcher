package it.mtglauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * The mascot: the Android robot under a wizard hat, filled (the only colored figure of the UI).
 * Head only = the launcher icon (docs/mascot.svg); full = with body, arms and legs, for the screens.
 * 48-unit grid, drawn fit-centered: head in the 38-unit square at (5, 2.5), full in (4, 5)-(44, 72).
 * Paths are scaled once per size, never through canvas.scale (see Icons).
 */
final class Mascot extends View {

    static final String NAME = "arcanoide";

    private static final RectF HEAD_BOX = new RectF(5, 2.5f, 43, 40.5f), FULL_BOX = new RectF(4, 5, 44, 72);
    private static final Path HEAD = head(false), FULL = head(true), EYES = eyes(), HAT = hat(), STAR = star();

    private final Paint body = fill(Ui.MASCOT), black = fill(Ui.GROUND), hat = fill(Ui.MASCOT_HAT),
        star = fill(Ui.MASCOT_STAR);
    private final Path head = new Path(), eyes = new Path(), hatPath = new Path(), starPath = new Path();

    private final boolean full;

    Mascot(Context ctx, boolean full) {
        super(ctx);
        this.full = full;
    }

    /** Head color: Ui.MASCOT, or a player's color on the player screen. */
    void setBody(int color) {
        body.setColor(color);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        RectF box = full ? FULL_BOX : HEAD_BOX;
        float s = Math.min(w / box.width(), h / box.height());
        Matrix m = new Matrix();
        m.setTranslate(-box.left, -box.top);
        m.postScale(s, s);
        m.postTranslate((w - box.width() * s) / 2f, (h - box.height() * s) / 2f);
        (full ? FULL : HEAD).transform(m, head);
        EYES.transform(m, eyes);
        HAT.transform(m, hatPath);
        STAR.transform(m, starPath);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawPath(head, body);
        c.drawPath(eyes, black);
        c.drawPath(hatPath, hat);
        c.drawPath(starPath, star);
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /** Head; full adds body (round bottom corners), arms and legs. */
    private static Path head(boolean full) {
        Path p = new Path();
        p.arcTo(new RectF(10, 24, 38, 52), 180, 180);
        p.close();
        if (!full) return p;
        p.addRoundRect(new RectF(10, 40, 38, 64), new float[] {0, 0, 0, 0, 4, 4, 4, 4}, Path.Direction.CW);
        for (float x : new float[] {4, 39.5f}) p.addRoundRect(new RectF(x, 41, x + 4.5f, 58), 2.25f, 2.25f, Path.Direction.CW);
        for (float x : new float[] {15, 28}) p.addRoundRect(new RectF(x, 62, x + 5, 72), 2.5f, 2.5f, Path.Direction.CW);
        return p;
    }

    private static Path eyes() {
        Path p = new Path();
        p.addCircle(18.4f, 32.1f, 1.55f, Path.Direction.CW);
        p.addCircle(29.6f, 32.1f, 1.55f, Path.Direction.CW);
        return p;
    }

    /** Cone and brim. */
    private static Path hat() {
        Path p = new Path();
        p.moveTo(15, 26);
        p.lineTo(26, 5);
        p.lineTo(33, 26);
        p.close();
        p.addRoundRect(new RectF(11, 24.5f, 37, 27.5f), 1.5f, 1.5f, Path.Direction.CW);
        return p;
    }

    private static Path star() {
        float[] d = {1.2f, 2.4f, 2.6f, .4f, -1.9f, 1.8f, .5f, 2.6f, -2.4f, -1.2f, -2.4f, 1.2f, .5f, -2.6f, -1.9f, -1.8f, 2.6f, -.4f};
        Path p = new Path();
        p.moveTo(24.5f, 15);
        for (int i = 0; i < d.length; i += 2) p.rLineTo(d[i], d[i + 1]);
        p.close();
        return p;
    }
}
