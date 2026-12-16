package it.mtglauncher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Line icons on a 24-unit grid, stroke Ui.ICON_STROKE units. Shapes match the mockup's tokens board.
 * Never draw them through canvas.scale: the hardware renderer rasterizes a path at its own size and
 * then stretches it (blurry). Use scaled() once per size (onSizeChanged/bounds), then drawPath.
 */
final class Icons {

    private Icons() { }

    static final Path CROWN = poly(true, 4, 18, 3, 7, 8, 11, 12, 4, 16, 11, 21, 7, 20, 18);
    static final Path PLUS = lines(12, 5, 12, 19, 5, 12, 19, 12);
    static final Path CLOSE = lines(6, 6, 18, 18, 18, 6, 6, 18);
    static final Path RESTART = restart();
    static final Path COIN = circles(12, 12, 9, 12, 12, 5.5f);
    static final Path D4 = poly(true, 12, 3, 21, 20, 3, 20);
    static final Path D6 = d6();
    static final Path D8 = add(poly(true, 12, 2, 21, 12, 12, 22, 3, 12), lines(3, 12, 21, 12));
    static final Path D10 = add(add(poly(true, 12, 2, 21, 10, 12, 22, 3, 10), poly(false, 3, 10, 12, 14, 21, 10)),
        lines(12, 14, 12, 22));
    static final Path D12 = add(poly(true, 12, 2, 21.5f, 9, 18, 20, 6, 20, 2.5f, 9),
        poly(true, 12, 6.5f, 17, 10.1f, 15.1f, 16, 8.9f, 16, 7, 10.1f));
    static final Path D20 = add(poly(true, 12, 2, 21, 7, 21, 17, 12, 22, 3, 17, 3, 7), poly(true, 12, 7, 17, 15, 7, 15));
    static final Path COG = cog();
    static final Path EXIT = add(add(poly(false, 14, 4, 20, 4, 20, 20, 14, 20), poly(false, 10, 8, 6, 12, 10, 16)),
        lines(6, 12, 16, 12));
    /** Poison: a circle cut by a vertical line (Phyrexian-like). */
    static final Path POISON = add(circles(12, 12, 6), lines(12, 2, 12, 22));
    static final Path FLAG = add(lines(6, 21, 6, 3), poly(true, 6, 4, 18, 4, 15, 8, 18, 12, 6, 12));
    static final Path DOOR = door();
    static final Path CITY = poly(false, 2, 21, 3, 21, 3, 11, 7, 11, 7, 6, 11, 6, 11, 13, 14, 13, 14, 3, 18, 3,
        18, 9, 21, 9, 21, 21, 22, 21);
    /** Experience: three rank chevrons. */
    static final Path EXP = add(add(poly(false, 6, 10, 12, 5, 18, 10), poly(false, 6, 15, 12, 10, 18, 15)),
        poly(false, 6, 20, 12, 15, 18, 20));
    /** Commander tax: a tower. */
    static final Path TAX = add(poly(true, 6, 21, 6, 9, 4, 9, 4, 4, 7, 4, 7, 6, 10.5f, 6, 10.5f, 4, 13.5f, 4,
        13.5f, 6, 17, 6, 17, 4, 20, 4, 20, 9, 18, 9, 18, 21), lines(10, 21, 10, 16, 10, 16, 14, 16, 14, 16, 14, 21));
    static final Path SKULL = skull();
    /** Reset all: a bin (lid, handle, can, two ribs). */
    static final Path BIN = add(add(lines(4, 7, 20, 7, 10, 11, 10, 16, 14, 11, 14, 16), poly(false, 9, 7, 9, 4, 15, 4, 15, 7)),
        poly(false, 6, 7, 7, 20, 17, 20, 18, 7));

    /** A copy of the icon at size px, its top-left corner at (left, top). Allocates: not in onDraw. */
    static Path scaled(Path icon, float left, float top, float size) {
        Matrix m = new Matrix();
        m.setScale(size / 24f, size / 24f);
        m.postTranslate(left, top);
        Path out = new Path();
        icon.transform(m, out);
        return out;
    }

    /** Stroke paint for icons drawn at size px. */
    static Paint stroke(int color, float size) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.ICON_STROKE * size / 24f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        return p;
    }

    /** Icon as a Drawable for widgets (e.g. TextView compound drawable); ring = circle around it. */
    static Drawable drawable(final Path icon, final int sizePx, final boolean ring) {
        return new Drawable() {
            final Paint stroke = stroke(Ui.TEXT, ring ? sizePx * 0.47f : sizePx);
            Path path;
            final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            {
                ringPaint.setStyle(Paint.Style.STROKE);
                ringPaint.setStrokeWidth(Ui.dp(Ui.STROKE));
                ringPaint.setColor(Ui.TEXT);
                setBounds(0, 0, sizePx, sizePx);
            }

            @Override protected void onBoundsChange(Rect b) {
                float size = b.width() * (ring ? 0.47f : 1f);
                stroke.setStrokeWidth(Ui.ICON_STROKE * size / 24f);
                path = scaled(icon, b.exactCenterX() - size / 2f, b.exactCenterY() - size / 2f, size);
            }

            @Override public void draw(Canvas c) {
                Rect b = getBounds();
                if (ring) c.drawCircle(b.exactCenterX(), b.exactCenterY(), b.width() / 2f - ringPaint.getStrokeWidth(), ringPaint);
                if (path != null) c.drawPath(path, stroke);
            }

            @Override public void setTint(int color) {
                stroke.setColor(color);
                ringPaint.setColor(color);
                invalidateSelf();
            }

            @Override public int getIntrinsicWidth() { return sizePx; }
            @Override public int getIntrinsicHeight() { return sizePx; }
            @Override public void setAlpha(int a) { }
            @Override public void setColorFilter(ColorFilter f) { }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }

    // ---- Builders ----

    private static Path poly(boolean closed, float... xy) {
        Path p = new Path();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        if (closed) p.close();
        return p;
    }

    /** Separate segments: x1 y1 x2 y2, ... */
    private static Path lines(float... xy) {
        Path p = new Path();
        for (int i = 0; i < xy.length; i += 4) {
            p.moveTo(xy[i], xy[i + 1]);
            p.lineTo(xy[i + 2], xy[i + 3]);
        }
        return p;
    }

    /** cx cy r, ... */
    private static Path circles(float... cxr) {
        Path p = new Path();
        for (int i = 0; i < cxr.length; i += 3) p.addCircle(cxr[i], cxr[i + 1], cxr[i + 2], Path.Direction.CW);
        return p;
    }

    private static Path add(Path a, Path b) {
        a.addPath(b);
        return a;
    }

    private static Path d6() {
        Path p = poly(true, 4, 4, 20, 4, 20, 20, 4, 20);
        p.addPath(circles(8.5f, 8.5f, 0.6f, 12, 12, 0.6f, 15.5f, 15.5f, 0.6f));
        return p;
    }

    private static Path restart() {
        Path p = new Path();
        p.addArc(new RectF(5, 5, 19, 19), 0, 300);
        p.addPath(poly(false, 19, 4, 19, 9, 14, 9));
        return p;
    }

    /** 8 teeth around a ring, hole in the middle. */
    private static Path cog() {
        Path p = new Path();
        int teeth = 8;
        float outer = 10.5f, inner = 7.8f, step = (float) (2 * Math.PI / teeth);
        for (int i = 0; i < teeth; i++) {
            float a = i * step;
            float[] angles = {a - step * 0.36f, a - step * 0.2f, a + step * 0.2f, a + step * 0.36f};
            float[] radii = {inner, outer, outer, inner};
            for (int k = 0; k < 4; k++) {
                float x = 12 + radii[k] * (float) Math.cos(angles[k]), y = 12 + radii[k] * (float) Math.sin(angles[k]);
                if (i == 0 && k == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
        }
        p.close();
        p.addCircle(12, 12, 3.2f, Path.Direction.CW);
        return p;
    }

    /** Arched dungeon door with a knob and a floor line. */
    private static Path door() {
        Path p = new Path();
        p.moveTo(6, 21);
        p.lineTo(6, 10);
        p.arcTo(new RectF(6, 4, 18, 16), 180, 180);
        p.lineTo(18, 21);
        p.addPath(lines(3, 21, 21, 21));
        p.addPath(circles(15, 14, 0.8f));
        return p;
    }

    private static Path skull() {
        Path p = new Path();
        p.moveTo(8, 18);
        p.lineTo(8, 15);
        p.cubicTo(6.4f, 14.1f, 5, 12.6f, 5, 10);
        p.arcTo(new RectF(5, 3, 19, 17), 180, 180);
        p.cubicTo(19, 12.6f, 17.6f, 14.1f, 16, 15);
        p.lineTo(16, 18);
        p.close();
        p.addPath(circles(9.5f, 10, 1, 14.5f, 10, 1));
        p.addPath(lines(10, 21, 14, 21));
        return p;
    }
}
