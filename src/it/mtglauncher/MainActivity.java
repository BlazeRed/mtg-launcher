package it.mtglauncher;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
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
        setContentView(root);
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
