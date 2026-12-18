package it.mtglauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

/**
 * One player tile drawn on a Canvas, rotated 0/90/180/270° toward its player.
 * "Local" = the player's own frame: for 90/270 width and height are swapped.
 * 90 = player sits on the screen's left side, 270 = right side, 180 = top side.
 * Look (see Ui): markers top-left (monarch, initiative, ascend, poison N, experience N, tax N),
 * starter flag top-right, life centered, name bottom-left, mini map bottom-right.
 */
public class TileView extends View {

    static final int LONG_PRESS_MS = 500;
    private static final int DELTA_CLEAR_MS = 2000;

    private final GameState game;
    private final int player;
    private final int rotation;
    private final int[] colors;     // every player's color (shared, changed from the player screen)
    private final String[] names;   // every player's name, null = none (shared)
    private final float[][] seats;
    private SeatMap map;            // mini map: commander damage taken, per seat
    private final Paint life = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint delta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint counters = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint name = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint();
    private Paint iconStroke, flagStroke;
    private Path flag;                      // starter flag, already at its place
    private final Path[] markerIcons = new Path[6]; // at (0,0), MARKER size; translated in onDraw
    private final Path[] markerPath = new Path[6];  // markers shown now, in order
    private final String[] markerText = new String[6];
    private final float[] markerX = new float[6];
    private int markers;
    private float margin, flagSize, markerSize, nameMax, countersSize, nameSize;
    private float localX, localY; // set by toLocal()

    private String lifeText;
    private String nameText;      // null = no name
    private int deltaSum;         // sum of recent changes, shown until DELTA_CLEAR_MS without taps
    private String deltaText;     // null = hidden
    private boolean starter;      // high roll winner: crown + white border until the first life change
    private static final int ON_MAP = 2;
    private int pressStep;        // +1 right / -1 left half, 0 = middle band (keypad), ON_MAP
    private boolean handled;      // long press fired: UP adds nothing

    private final Runnable clearDelta = () -> {
        deltaSum = 0;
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

    public TileView(Context ctx, GameState game, int player, float[][] seats, int[] colors, String[] names) {
        super(ctx);
        this.game = game;
        this.player = player;
        this.seats = seats;
        this.rotation = (int) seats[player][Seats.ROT];
        this.colors = colors;
        this.names = names;
        life.setTypeface(Ui.LIGHT);
        delta.setTypeface(Ui.LIGHT);
        name.setTypeface(Ui.LIGHT);
        counters.setTypeface(Ui.REGULAR);
        hint.setTypeface(Ui.THIN);
        for (Paint p : new Paint[] {life, delta, counters, name}) p.setColor(Ui.TEXT);
        counters.setAlpha(0xD9);
        hint.setColor(Ui.HINT);
        life.setTextAlign(Paint.Align.CENTER);
        delta.setTextAlign(Paint.Align.CENTER);
        hint.setTextAlign(Paint.Align.CENTER);
        border.setColor(Ui.TEXT);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(2 * Ui.dp(Ui.RING)); // half falls outside the view: RING shows
        refresh(); // name may already be set (restart keeps names)
    }

    private boolean sideways() {
        return rotation == 90 || rotation == 270;
    }

    private float localWidth() {
        return sideways() ? getHeight() : getWidth();
    }

    /** Sizes fixed here from the tile's local size and Ui tokens: no measuring in onDraw. */
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float lw = sideways() ? h : w, lh = sideways() ? w : h;
        margin = Math.min(Ui.dp(Ui.MARGIN), lh * 0.06f);
        life.setTextSize(Math.min(lh * Ui.LIFE, lw * 0.3f));
        delta.setTextSize(life.getTextSize() * 0.3f);
        hint.setTextSize(life.getTextSize() * 0.45f);
        countersSize = Math.min(Ui.dp(Ui.SECTION), lh * 0.07f);
        nameSize = Math.min(Ui.dp(34), lh * 0.1f);
        flagSize = Math.min(Ui.dp(44), lh * 0.12f);
        flag = Icons.scaled(Icons.FLAG, lw - margin - flagSize, margin, flagSize);
        flagStroke = Icons.stroke(Ui.TEXT, flagSize);
        markerSize = countersSize * 1.3f;
        iconStroke = Icons.stroke(Ui.TEXT, markerSize);
        Path[] icons = {Icons.CROWN, Icons.DOOR, Icons.CITY, Icons.POISON, Icons.EXP, Icons.TAX};
        for (int i = 0; i < icons.length; i++) markerIcons[i] = Icons.scaled(icons[i], 0, 0, markerSize);
        // Box sized from the height too, so narrow tiles (5-6 players) keep a readable map.
        // Side seats (5-6 players) are long and low, with room beside the life: a taller, narrower box.
        float mapW = lw * (sideways() ? 0.28f : 0.34f), mapH = lh * (sideways() ? 0.3f : 0.26f);
        map = new SeatMap(game, player, rotation, seats, colors, names, false);
        map.layout(lw - margin - mapW, lh - margin - mapH, mapW, mapH);
        nameMax = lw - 3 * margin - mapW;
        refresh(); // markers need the sizes above
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawColor(colors[player]);
        c.save();
        if (rotation == 90) { c.translate(w, 0); c.rotate(90); }
        else if (rotation == 180) { c.translate(w, h); c.rotate(180); }
        else if (rotation == 270) { c.translate(0, h); c.rotate(270); }
        float lw = sideways() ? h : w, lh = sideways() ? w : h;
        c.drawText(lifeText, lw / 2f, lh * 0.45f - (life.ascent() + life.descent()) / 2f, life);
        float hintY = lh * 0.45f - (hint.ascent() + hint.descent()) / 2f;
        c.drawText("−", lw * 0.07f, hintY, hint);
        c.drawText("+", lw * 0.93f, hintY, hint);
        if (deltaText != null) c.drawText(deltaText, lw / 2f, lh * 0.17f - delta.ascent() / 2f, delta);
        float textY = margin + markerSize / 2f - (counters.ascent() + counters.descent()) / 2f;
        for (int i = 0; i < markers; i++) {
            c.save();
            c.translate(markerX[i], margin); // translate only: scaling a path blurs it
            c.drawPath(markerPath[i], iconStroke);
            c.restore();
            if (markerText[i] != null) c.drawText(markerText[i], markerX[i] + markerSize * 1.15f, textY, counters);
        }
        if (starter) c.drawPath(flag, flagStroke);
        if (nameText != null) c.drawText(nameText, margin, lh - margin - name.descent(), name);
        if (map != null) map.draw(c);
        c.restore();
        if (game.isOut(player)) c.drawColor(Ui.OUT);
        if (starter) c.drawRect(0, 0, w, h, border);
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
        deltaSum += d;
        deltaText = deltaSum > 0 ? "+" + deltaSum : "−" + (-deltaSum);
        ((MainActivity) getContext()).clearStarter();
        removeCallbacks(clearDelta);
        postDelayed(clearDelta, DELTA_CLEAR_MS);
        refresh();
    }

    /** Who starts: crown and white border. */
    public void setStarter(boolean s) {
        if (starter == s) return;
        starter = s;
        invalidate();
    }

    /** Rebuilds the cached strings from GameState and redraws. Called on change, never in onDraw. */
    public void refresh() {
        lifeText = String.valueOf(game.life[player]);
        nameText = names[player] != null ? names[player] : "player " + (player + 1);
        fitTexts(); // before marker(): it measures with the counters paint
        markers = 0;
        if (markerIcons[0] != null) {
            float x = margin;
            if (game.monarch == player) x = marker(0, null, x);
            if (game.initiative == player) x = marker(1, null, x);
            if (game.ascended[player]) x = marker(2, null, x);
            if (game.poison[player] > 0) x = marker(3, String.valueOf(game.poison[player]), x);
            if (game.experience[player] > 0) x = marker(4, String.valueOf(game.experience[player]), x);
            if (game.tax[player] > 0) marker(5, String.valueOf(game.tax[player]), x);
        }
        if (map != null) map.update();
        invalidate();
    }

    /** Adds marker k at x (icon, then its number if any); returns where the next one starts. */
    private float marker(int k, String text, float x) {
        markerPath[markers] = markerIcons[k];
        markerText[markers] = text;
        markerX[markers++] = x;
        x += markerSize * 1.15f;
        if (text != null) x += counters.measureText(text);
        return x + markerSize * 0.6f;
    }

    /** Markers text at its token size; name shrunk to fit beside the mini map. */
    private void fitTexts() {
        counters.setTextSize(countersSize);
        fit(name, nameText, nameSize, nameMax);
    }

    private static void fit(Paint p, String s, float size, float max) {
        p.setTextSize(size);
        if (s == null || max <= 0) return;
        float width = p.measureText(s);
        if (width > max) p.setTextSize(size * max / width);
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
