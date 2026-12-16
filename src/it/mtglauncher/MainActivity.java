package it.mtglauncher;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Skeleton: fixed 4 players at 40 life, grid 2x2, top row rotated 180°.
 * Tap upper half of a tile = +1, lower half = -1.
 * See CLAUDE.md for the full feature list still to build.
 */
public class MainActivity extends Activity {

    private static final int PLAYERS = 4;          // TODO: setup screen 2..6
    private static final int STARTING_LIFE = 40;   // TODO: choose 20/30/40
    private static final int[] COLORS = {
        0xFF8E2C2C, 0xFF2C5A8E, 0xFF2C8E4F, 0xFF8E7A2C, 0xFF6A2C8E, 0xFF2C8E8A
    };

    private final int[] life = new int[PLAYERS];

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (int i = 0; i < PLAYERS; i++) life[i] = STARTING_LIFE;
        setContentView(buildGrid());
    }

    // ponytail: Home key returns here since we are the launcher; Back does nothing on purpose.
    @Override
    public void onBackPressed() { }

    private LinearLayout buildGrid() {
        LinearLayout root = column();
        int perRow = PLAYERS / 2;
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < perRow; c++) {
                TextView tile = tile(row * perRow + c);
                if (row == 0) tile.setRotation(180f); // facing the opposite side of the table
                line.addView(tile, new LinearLayout.LayoutParams(0, -1, 1f));
            }
            root.addView(line, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        return root;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(Color.BLACK);
        return l;
    }

    private TextView tile(final int player) {
        final TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(Color.WHITE);
        t.setTextSize(96);
        t.setBackgroundColor(COLORS[player % COLORS.length]);
        t.setText(String.valueOf(life[player]));
        t.setOnTouchListener((v, e) -> {
            if (e.getAction() != MotionEvent.ACTION_UP) return true;
            // e.getY() is in the view's own (rotated) coordinates, so "upper half" follows the player.
            life[player] += e.getY() < v.getHeight() / 2f ? 1 : -1;
            t.setText(String.valueOf(life[player]));
            return true;
        });
        return t;
    }
}
