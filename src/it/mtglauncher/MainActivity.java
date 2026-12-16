package it.mtglauncher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Setup screen (players, starting life), then the table with one TileView per seat. */
public class MainActivity extends Activity {

    private static final int[] COLORS = {
        0xFF8E2C2C, 0xFF2C5A8E, 0xFF2C8E4F, 0xFF8E7A2C, 0xFF6A2C8E, 0xFF2C8E8A
    };
    private static final int SELECTED = 0xFF2C5A8E, IDLE = 0xFF333333;
    private static final int GAP = 3; // px between tiles

    private int players = 4, startingLife = 40;
    private FrameLayout table; // tiles (child p = player p) + popups (keypad, player screen) on top
    private GameState game;
    private float[][] seats;

    /** One counter in the counters panel: applies d (0 = read only) and returns the new value. */
    private interface Counter { int change(int d); }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showSetup();
    }

    // ponytail: Home key returns here since we are the launcher; Back does nothing on purpose.
    @Override
    public void onBackPressed() { }

    // ---- Setup (not a hot path: plain widgets are fine here) ----

    private void showSetup() {
        LinearLayout root = linear(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.addView(label("Players"));
        root.addView(choices(new int[] {2, 3, 4, 5, 6}, true));
        root.addView(label("Starting life"));
        root.addView(choices(new int[] {20, 30, 40}, false));
        TextView start = button("Start");
        start.setBackgroundColor(0xFF2C8E4F);
        start.setOnClickListener(v -> showTable());
        root.addView(start);
        setContentView(root);
    }

    private LinearLayout choices(final int[] values, final boolean isPlayers) {
        final LinearLayout row = linear(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        for (final int value : values) {
            TextView b = button(String.valueOf(value));
            b.setBackgroundColor(value == (isPlayers ? players : startingLife) ? SELECTED : IDLE);
            b.setOnClickListener(v -> {
                if (isPlayers) players = value; else startingLife = value;
                for (int i = 0; i < row.getChildCount(); i++) row.getChildAt(i).setBackgroundColor(IDLE);
                v.setBackgroundColor(SELECTED);
            });
            row.addView(b);
        }
        return row;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.LTGRAY);
        t.setTextSize(28);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 40, 0, 10);
        return t;
    }

    private TextView button(String s) {
        TextView t = label(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(40);
        t.setPadding(50, 20, 50, 20);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(12, 12, 12, 12);
        t.setLayoutParams(lp);
        return t;
    }

    // ---- Table ----

    /** One tile per seat (see Seats), placed by SeatLayout. */
    private void showTable() {
        game = new GameState(players, startingLife);
        seats = Seats.of(players);
        int[] colors = new int[players];
        for (int p = 0; p < players; p++) colors[p] = COLORS[p % COLORS.length];
        table = new SeatLayout(this, seats);
        table.setBackgroundColor(Color.BLACK);
        for (int p = 0; p < players; p++) table.addView(new TileView(this, game, p, seats, colors));
        setContentView(table);
    }

    /** Child i < seats.length goes in seat i (GAP px inset); later children (popups) fill the table. */
    private static class SeatLayout extends FrameLayout {
        private final float[][] seats;

        SeatLayout(Context ctx, float[][] seats) {
            super(ctx);
            this.seats = seats;
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, heightSpec);
            int w = getMeasuredWidth(), h = getMeasuredHeight();
            for (int i = 0; i < seats.length && i < getChildCount(); i++) {
                float[] s = seats[i];
                getChildAt(i).measure(
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.W] * w) - 2 * GAP, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.H] * h) - 2 * GAP, MeasureSpec.EXACTLY));
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b); // popups
            int w = r - l, h = b - t;
            for (int i = 0; i < seats.length && i < getChildCount(); i++) {
                float[] s = seats[i];
                int x = Math.round(s[Seats.X] * w) + GAP, y = Math.round(s[Seats.Y] * h) + GAP;
                View v = getChildAt(i);
                v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            }
        }
    }

    /**
     * Keypad to set life directly, rotated toward the tile's player. Not a hot path: plain widgets.
     * OK applies the difference through the tile (so the temporary delta shows it); empty OK,
     * Cancel or a tap outside keep the old value.
     */
    void showKeypad(final TileView tile) {
        LinearLayout pad = linear(LinearLayout.VERTICAL);
        int size = (int) (Math.min(table.getWidth(), table.getHeight()) * 0.85f);
        final FrameLayout overlay = popup(pad, tile.rotation(), size, size);
        final float textPx = size / 6f * 0.45f;

        final StringBuilder digits = new StringBuilder();
        final TextView display = keypadKey(String.valueOf(tile.life()), textPx);
        display.setTextColor(Color.GRAY); // grey = current value, white = typed value
        pad.addView(display, weighted(false));

        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "<"};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = linear(LinearLayout.HORIZONTAL);
            for (int k = r * 3; k < r * 3 + 3; k++) {
                final String key = keys[k];
                TextView b = keypadKey(key, textPx);
                b.setBackgroundColor(IDLE);
                b.setOnClickListener(v -> {
                    if (key.equals("C")) digits.setLength(0);
                    else if (key.equals("<")) { if (digits.length() > 0) digits.setLength(digits.length() - 1); }
                    else if (digits.length() < 3) digits.append(key);
                    boolean empty = digits.length() == 0;
                    display.setText(empty ? String.valueOf(tile.life()) : digits);
                    display.setTextColor(empty ? Color.GRAY : Color.WHITE);
                });
                row.addView(b, weighted(true));
            }
            pad.addView(row, weighted(false));
        }

        LinearLayout actions = linear(LinearLayout.HORIZONTAL);
        TextView cancel = keypadKey("Cancel", textPx);
        cancel.setBackgroundColor(0xFF8E2C2C);
        cancel.setOnClickListener(v -> table.removeView(overlay));
        TextView ok = keypadKey("OK", textPx);
        ok.setBackgroundColor(0xFF2C8E4F);
        ok.setOnClickListener(v -> {
            if (digits.length() > 0) tile.applyLife(Integer.parseInt(digits.toString()) - tile.life());
            table.removeView(overlay);
        });
        actions.addView(cancel, weighted(true));
        actions.addView(ok, weighted(true));
        pad.addView(actions, weighted(false));
    }

    /**
     * Player screen, rotated toward the tile's player. Top (priority): table map with the
     * commander damage taken from each opponent, "−"/"+" buttons per seat (tap ±1, hold ±10).
     * Below: poison, extra counters, Kill/Revive, Close. Changes apply at once; a tap outside
     * also closes it. ponytail: future per-player settings go here.
     */
    void showPlayer(final TileView tile) {
        final int p = tile.player();
        boolean sideways = tile.rotation() == 90 || tile.rotation() == 270;
        int w = (int) ((sideways ? table.getHeight() : table.getWidth()) * 0.92f);
        int h = (int) ((sideways ? table.getWidth() : table.getHeight()) * 0.92f);
        LinearLayout panel = linear(LinearLayout.VERTICAL);
        final FrameLayout overlay = popup(panel, tile.rotation(), w, h);
        float textPx = h / 9f * 0.4f;

        int[] colors = new int[players];
        for (int i = 0; i < players; i++) colors[i] = COLORS[i % COLORS.length];
        final SeatMap map = new SeatMap(game, p, tile.rotation(), seats, colors,
            table.getWidth(), table.getHeight(), true);
        View mapView = new View(this) {
            @Override protected void onSizeChanged(int vw, int vh, int ow, int oh) {
                map.layout(0, 0, vw, vh);
            }
            @Override protected void onDraw(Canvas c) {
                map.draw(c);
            }
            // Same as the tile: tap a button ±1, hold it ±10 every LONG_PRESS_MS.
            int src, step;
            boolean held;
            final Runnable repeat = new Runnable() {
                @Override public void run() {
                    held = true;
                    damage(10 * step);
                    postDelayed(this, TileView.LONG_PRESS_MS);
                }
            };

            void damage(int d) {
                int before = game.life[p];
                game.changeCommander(p, src, d);
                tile.lifeChanged(game.life[p] - before);
                tile.refresh(); // mini map, even when life did not change (damage already 0)
                map.update();
                invalidate();
            }

            @Override public boolean onTouchEvent(MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        src = map.opponentAt(e.getX(), e.getY());
                        step = src < 0 ? 0 : map.buttonAt(src, e.getX(), e.getY());
                        held = false;
                        if (step != 0) postDelayed(repeat, TileView.LONG_PRESS_MS);
                        break;
                    case MotionEvent.ACTION_UP:
                        removeCallbacks(repeat);
                        if (step != 0 && !held) damage(step);
                        break;
                    case MotionEvent.ACTION_CANCEL:
                        removeCallbacks(repeat);
                        break;
                }
                return true;
            }
        };
        LinearLayout.LayoutParams lp = weighted(false);
        lp.weight = 5;
        panel.addView(mapView, lp);

        String[] names = new String[1 + GameState.EXTRA_NAMES.length];
        names[0] = "Poison";
        System.arraycopy(GameState.EXTRA_NAMES, 0, names, 1, GameState.EXTRA_NAMES.length);
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 2 == 0) {
                row = linear(LinearLayout.HORIZONTAL);
                panel.addView(row, weighted(false));
            }
            final int k = i - 1; // -1 = poison, else extra counter index
            row.addView(counterRow(names[i], IDLE, textPx, d -> {
                if (k < 0) game.changePoison(p, d); else game.changeExtra(p, k, d);
                tile.refresh();
                return k < 0 ? game.poison[p] : game.extra[p][k];
            }), weighted(true));
        }
        final TextView kill = keypadKey(game.killed[p] ? "Revive" : "Kill", textPx);
        kill.setBackgroundColor(0xFF8E2C2C);
        kill.setOnClickListener(v -> {
            game.setKilled(p, !game.killed[p]);
            kill.setText(game.killed[p] ? "Revive" : "Kill");
            tile.refresh();
        });
        row.addView(kill, weighted(true)); // 5 counters: Kill fills the last cell

        TextView close = keypadKey("Close", textPx);
        close.setBackgroundColor(0xFF2C8E4F);
        close.setOnClickListener(v -> table.removeView(overlay));
        panel.addView(close, weighted(false));
    }

    /** Row: label | − | value | + */
    private LinearLayout counterRow(String label, int labelColor, float textPx, final Counter counter) {
        LinearLayout row = linear(LinearLayout.HORIZONTAL);
        TextView name = keypadKey(label, textPx);
        name.setBackgroundColor(labelColor);
        final TextView value = keypadKey(String.valueOf(counter.change(0)), textPx);
        TextView minus = keypadKey("\u2212", textPx), plus = keypadKey("+", textPx);
        minus.setBackgroundColor(IDLE);
        plus.setBackgroundColor(IDLE);
        minus.setOnClickListener(v -> value.setText(String.valueOf(counter.change(-1))));
        plus.setOnClickListener(v -> value.setText(String.valueOf(counter.change(1))));
        LinearLayout.LayoutParams lp = weighted(true);
        lp.weight = 2;
        row.addView(name, lp);
        row.addView(minus, weighted(true));
        row.addView(value, weighted(true));
        row.addView(plus, weighted(true));
        return row;
    }

    /**
     * Dark full-screen overlay with content centered and rotated; a tap outside closes it.
     * w/h are in the rotated frame: for 90/270 they may exceed the table's unrotated size.
     */
    private FrameLayout popup(View content, int rotation, int w, int h) {
        final FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xCC000000);
        overlay.setOnClickListener(v -> table.removeView(overlay));
        content.setClickable(true); // taps on the content must not reach the overlay
        content.setRotation(rotation);
        overlay.addView(content, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        table.addView(overlay);
        return overlay;
    }

    private TextView keypadKey(String s, float textPx) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private LinearLayout.LayoutParams weighted(boolean horizontal) {
        LinearLayout.LayoutParams lp = horizontal
            ? new LinearLayout.LayoutParams(0, -1, 1f)
            : new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.setMargins(GAP, GAP, GAP, GAP);
        return lp;
    }

    private LinearLayout linear(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        l.setBackgroundColor(Color.BLACK);
        return l;
    }
}
