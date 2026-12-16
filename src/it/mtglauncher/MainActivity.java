package it.mtglauncher;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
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
    private FrameLayout table; // game layout + keypad overlay on top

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

    /**
     * Seats on a landscape tablet lying flat: rows on the long sides (top row 180°),
     * with 5-6 players one tile per short side (left 90°, right 270°).
     * Player index follows turn order (clockwise seen from above): bottom row right->left,
     * left side, top row left->right, right side.
     */
    private void showTable() {
        GameState game = new GameState(players, startingLife);
        int sides = Math.max(0, players - 4);
        int top = players >= 4 ? 2 : 1;
        int bottom = players - sides - top;

        LinearLayout topRow = linear(LinearLayout.HORIZONTAL);
        LinearLayout bottomRow = linear(LinearLayout.HORIZONTAL);
        for (int k = 0; k < bottom; k++) bottomRow.addView(tile(game, bottom - 1 - k, 0), weighted(true));
        int next = bottom;
        int left = sides >= 1 ? next++ : -1;
        for (int k = 0; k < top; k++) topRow.addView(tile(game, next++, 180), weighted(true));
        int right = sides == 2 ? next : -1;

        LinearLayout center = linear(LinearLayout.VERTICAL);
        center.addView(topRow, weighted(false));
        center.addView(bottomRow, weighted(false));

        LinearLayout root = linear(LinearLayout.HORIZONTAL);
        if (left >= 0) root.addView(tile(game, left, 90), weighted(true));
        LinearLayout.LayoutParams lp = weighted(true);
        lp.weight = 2; // center holds two tiles across, so side tiles get the same width
        root.addView(center, lp);
        if (right >= 0) root.addView(tile(game, right, 270), weighted(true));
        table = new FrameLayout(this);
        table.addView(root);
        setContentView(table);
    }

    /**
     * Keypad to set life directly, rotated toward the tile's player. Not a hot path: plain widgets.
     * OK applies the difference through the tile (so the temporary delta shows it); empty OK,
     * Cancel or a tap outside keep the old value.
     */
    void showKeypad(final TileView tile) {
        final FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xCC000000);
        overlay.setOnClickListener(v -> table.removeView(overlay));

        int size = (int) (Math.min(table.getWidth(), table.getHeight()) * 0.85f);
        final float textPx = size / 6f * 0.45f;
        LinearLayout pad = linear(LinearLayout.VERTICAL);
        pad.setClickable(true); // taps on the pad must not reach the overlay
        pad.setRotation(tile.rotation());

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

        overlay.addView(pad, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        table.addView(overlay);
    }

    private TextView keypadKey(String s, float textPx) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private View tile(GameState game, int player, int rotation) {
        return new TileView(this, game, player, rotation, COLORS[player % COLORS.length]);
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
