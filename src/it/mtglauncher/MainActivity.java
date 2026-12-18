package it.mtglauncher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;

/**
 * Setup screen (players, starting life), then the table with one TileView per seat.
 * Look: Metro-inspired, every value from Ui (tokens) and Icons. Popups are full screen.
 */
public class MainActivity extends Activity {

    private static final int DEFAULT_PLAYERS = 4, DEFAULT_LIFE = 40;
    private int players = DEFAULT_PLAYERS, startingLife = DEFAULT_LIFE;
    private FrameLayout table; // tiles (child p = player p), menu button, popups on top
    private GameState game;
    private float[][] seats;
    private final Random random = new Random();
    // Per seat, kept across restarts and new games (same people at the table). Shared with tiles/maps.
    private final int[] colors = new int[6];
    private final String[] names = new String[6];
    private SharedPreferences prefs;
    private final Runnable saver = this::save;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getPreferences(MODE_PRIVATE);
        players = prefs.getInt("players", players);
        startingLife = prefs.getInt("life", startingLife);
        for (int i = 0; i < colors.length; i++) {
            colors[i] = prefs.getInt("color" + i, Ui.PLAYER[i]);
            names[i] = prefs.getString("name" + i, null);
        }
        GameState saved = null;
        try {
            String s = prefs.getString("game", null);
            if (s != null) saved = GameState.load(s);
        } catch (RuntimeException e) {
            // ponytail: broken save (e.g. older format) -> start from setup, nothing else to recover
        }
        if (saved != null) showTable(saved); else showSetup();
    }

    // ---- State saving ----

    /**
     * Every change starts from a touch: save shortly after the last finger lifts, off the hot path.
     * Name typing (keyboard) is caught by the touch that closes the popup, or by onPause.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            View d = getWindow().getDecorView();
            d.removeCallbacks(saver);
            d.postDelayed(saver, 1000);
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    protected void onPause() {
        super.onPause();
        save();
    }

    private void save() {
        SharedPreferences.Editor e = prefs.edit().putInt("players", players).putInt("life", startingLife)
            .putString("game", game == null ? null : game.save()); // null removes the key
        for (int i = 0; i < colors.length; i++) e.putInt("color" + i, colors[i]).putString("name" + i, names[i]);
        e.apply();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    /**
     * Full screen: nav and status bars hidden; a swipe from the edge shows them for a moment.
     * The keyboard brings the nav bar back: closing a popup hides it again.
     */
    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    // ponytail: Home key returns here since we are the launcher; Back does nothing on purpose.
    @Override
    public void onBackPressed() { }

    // ---- Setup (not a hot path: plain widgets are fine here) ----

    private void showSetup() {
        game = null; // a kill while here comes back to setup, not to the old game
        LinearLayout root = linear(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(Ui.PAGE) * 2;
        root.setPadding(pad, 0, pad, 0);
        root.addView(text("new game", Ui.TITLE, Ui.LIGHT, Ui.TEXT));
        root.addView(section("players"), spaced());
        root.addView(choices(new int[] {2, 3, 4, 5, 6}, true));
        root.addView(section("starting life"), spaced());
        root.addView(choices(new int[] {20, 30, 40}, false));
        TextView start = tileButton("start", true);
        start.setOnClickListener(v -> showTable());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(280), Ui.dp(64));
        lp.topMargin = Ui.dp(Ui.PAGE);
        root.addView(start, lp);
        FrameLayout screen = new FrameLayout(this);
        screen.addView(root, new FrameLayout.LayoutParams(-1, -1));
        // The full mascot peeks in from the right edge, leaning toward the choices.
        Mascot mascot = new Mascot(this, true);
        int mh = Ui.dp(560), mw = mh * 40 / 67; // FULL_BOX aspect
        mascot.setPivotX(mw / 2f);
        mascot.setPivotY(mh);
        mascot.setRotation(-14);
        mascot.setTranslationX(mw * 0.35f);
        screen.addView(mascot, new FrameLayout.LayoutParams(mw, mh, Gravity.BOTTOM | Gravity.RIGHT));
        setContentView(screen);
    }

    private LinearLayout choices(final int[] values, final boolean isPlayers) {
        final LinearLayout row = linear(LinearLayout.HORIZONTAL);
        for (final int value : values) {
            TextView b = tileButton(String.valueOf(value), value == (isPlayers ? players : startingLife));
            b.setOnClickListener(v -> {
                if (isPlayers) players = value; else startingLife = value;
                for (int i = 0; i < row.getChildCount(); i++) select((TextView) row.getChildAt(i), row.getChildAt(i) == v);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(96), Ui.dp(96));
            lp.rightMargin = Ui.dp(8);
            row.addView(b, lp);
        }
        return row;
    }

    // ---- Table ----

    /** One tile per seat (see Seats), placed by SeatLayout, plus the menu button where they meet. */
    private void showTable() {
        showTable(new GameState(players, startingLife));
        highRoll(); // every new game and restart starts by picking who goes first
    }

    /** Also used to restore a saved game: no high roll here. */
    private void showTable(GameState g) {
        game = g;
        players = g.players;
        seats = Seats.of(players);
        table = new SeatLayout(this, seats);
        table.setBackgroundColor(Ui.GROUND);
        for (int p = 0; p < players; p++) table.addView(new TileView(this, game, p, seats, colors, names));
        table.addView(menuButton());
        setContentView(table);
    }

    /** Child i < seats.length goes in seat i (GAP/2 inset); later children (popups) fill the table. */
    private static class SeatLayout extends FrameLayout {
        private final float[][] seats;
        private final int inset = Ui.dp(Ui.GAP) / 2;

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
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.W] * w) - 2 * inset, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(s[Seats.H] * h) - 2 * inset, MeasureSpec.EXACTLY));
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b); // popups
            int w = r - l, h = b - t;
            for (int i = 0; i < seats.length && i < getChildCount(); i++) {
                float[] s = seats[i];
                int x = Math.round(s[Seats.X] * w) + inset, y = Math.round(s[Seats.Y] * h) + inset;
                View v = getChildAt(i);
                v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            }
        }
    }

    /**
     * Round button where the tiles meet (Seats.center), drawn over them: black, white ring, "•••".
     * It takes only touches inside its circle: everything else falls through to the tile below.
     */
    private View menuButton() {
        final float[] center = Seats.center(seats);
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), white = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(Ui.GROUND);
        white.setColor(Ui.TEXT);
        ring.setColor(Ui.TEXT);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dp(Ui.STROKE));
        return new View(this) {
            float cx, cy, r;

            @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
                cx = center[0] * w;
                cy = center[1] * h;
                r = Math.min(w, h) * 0.04f;
            }

            @Override protected void onDraw(Canvas c) {
                c.drawCircle(cx, cy, r, fill);
                c.drawCircle(cx, cy, r - ring.getStrokeWidth() / 2f, ring);
                for (int i = -1; i <= 1; i++) c.drawCircle(cx + i * r * 0.4f, cy, r * 0.09f, white);
            }

            @Override public boolean onTouchEvent(MotionEvent e) {
                float dx = e.getX() - cx, dy = e.getY() - cy;
                boolean inside = dx * dx + dy * dy <= r * r;
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return inside; // false: tile gets it
                if (e.getActionMasked() == MotionEvent.ACTION_UP && inside) showMenu();
                return true;
            }
        };
    }

    // ---- Menu ----

    /**
     * Game menu, fixed toward the bottom long side. Left: game actions, dice, system actions.
     * Right: last die result, normal and upside down so both long sides can read it.
     * Android Settings and exit start only on a long press.
     */
    void showMenu() {
        final LinearLayout panel = page();
        final FrameLayout overlay = popup(panel, 0, table.getWidth(), table.getHeight());
        panel.addView(header(text("menu", Ui.TITLE, Ui.LIGHT, Ui.TEXT), overlay));

        LinearLayout body = clear(LinearLayout.HORIZONTAL);
        panel.addView(body, weighted(false, 1));
        LinearLayout left = clear(LinearLayout.VERTICAL);
        body.addView(left, weighted(true, 3));
        View divider = new View(this);
        divider.setBackgroundColor(Ui.DIVIDER);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(Ui.dp(Ui.STROKE), -1);
        dl.leftMargin = dl.rightMargin = Ui.dp(32);
        body.addView(divider, dl);
        LinearLayout right = clear(LinearLayout.VERTICAL);
        body.addView(right, weighted(true, 1)); // one number at a time: the buttons get the room

        final TextView[] upside = resultBlock(right, true), normal = resultBlock(right, false);

        left.addView(section("game"), spaced());
        LinearLayout row = clear(LinearLayout.HORIZONTAL);
        left.addView(row);
        row.addView(action("new game", Icons.PLUS, v -> showSetup()));
        row.addView(action("restart", Icons.RESTART, v -> showTable()));
        row.addView(action("high roll", Icons.CROWN, v -> {
            closePopup(overlay);
            highRoll();
        }));

        left.addView(section("dice"), spaced());
        final LinearLayout dice = clear(LinearLayout.HORIZONTAL);
        left.addView(dice, new LinearLayout.LayoutParams(-1, Ui.dp(100)));
        final int[] sides = {2, 4, 6, 8, 10, 12, 20}; // 2 = coin
        Path[] icons = {Icons.COIN, Icons.D4, Icons.D6, Icons.D8, Icons.D10, Icons.D12, Icons.D20};
        for (int i = 0; i < sides.length; i++) {
            final int n = sides[i];
            final String label = n == 2 ? "coin" : "d" + n;
            TextView die = tileButton(label, false);
            die.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(Ui.CAPTION));
            die.setTypeface(Ui.MEDIUM);
            die.setCompoundDrawables(null, Icons.drawable(icons[i], Ui.dp(40), false), null, null);
            die.setCompoundDrawablePadding(Ui.dp(6));
            die.setPadding(0, Ui.dp(14), 0, Ui.dp(12)); // air between the die and the button's edge
            die.setOnClickListener(v -> {
                for (int k = 0; k < dice.getChildCount(); k++) select((TextView) dice.getChildAt(k), dice.getChildAt(k) == v);
                int roll = 1 + random.nextInt(n);
                // "6." and "9." as on real dice: the upside-down copy must not read as the other one
                String value = n == 2 ? (roll == 1 ? "heads" : "tails") : roll == 6 || roll == 9 ? roll + "." : String.valueOf(roll);
                showResult(upside, label, value);
                showResult(normal, label, value);
            });
            LinearLayout.LayoutParams lp = weighted(true, 1);
            lp.rightMargin = Ui.dp(8);
            dice.addView(die, lp);
        }

        left.addView(section("system"), spaced());
        row = clear(LinearLayout.HORIZONTAL);
        left.addView(row);
        row.addView(holdAction("android settings", Icons.COG, new Intent(Settings.ACTION_SETTINGS)));
        row.addView(holdAction("exit to launcher", Icons.EXIT, otherLauncher()));
        row.addView(action("reset all", Icons.BIN, v -> confirm("reset everything?",
            "Names, colors, counters and results are deleted, and the game ends. This cannot be undone.",
            "reset", this::resetAll)));

        // Signature at the bottom left, apart from the actions: mascot head, its name, the app.
        left.addView(new View(this), weighted(false, 1));
        row = clear(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        left.addView(row);
        row.addView(new Mascot(this, false), new LinearLayout.LayoutParams(Ui.dp(72), Ui.dp(72)));
        LinearLayout sign = clear(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
        gl.leftMargin = Ui.dp(16);
        row.addView(sign, gl);
        sign.addView(text(Mascot.NAME, Ui.BODY, Ui.REGULAR, Ui.TEXT));
        sign.addView(text("mtg launcher", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM));
        sign.addView(text("v" + versionName(), Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM));
    }

    /** versionName from the manifest (the one place to bump it, with versionCode). */
    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?"; // ponytail: cannot happen for our own package
        }
    }

    /** Back to a fresh install: default seats, setup choices and no game; ends on the setup screen. */
    private void resetAll() {
        players = DEFAULT_PLAYERS;
        startingLife = DEFAULT_LIFE;
        for (int i = 0; i < colors.length; i++) {
            colors[i] = Ui.PLAYER[i];
            names[i] = null;
        }
        prefs.edit().clear().apply();
        showSetup();
    }

    /** Caption + big value, aligned to the bottom (upside down: to the top, facing the far side). */
    private TextView[] resultBlock(LinearLayout parent, boolean upsideDown) {
        LinearLayout block = clear(LinearLayout.VERTICAL);
        block.setGravity(Gravity.BOTTOM);
        if (upsideDown) block.setRotation(180);
        TextView caption = text("", Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM);
        TextView value = text("", 160, Ui.THIN, Ui.TEXT);
        value.setSingleLine();
        block.addView(caption);
        block.addView(value);
        parent.addView(block, weighted(false, 1));
        return new TextView[] {caption, value};
    }

    private void showResult(TextView[] block, String caption, String value) {
        block[0].setText(caption);
        block[1].setText(value);
        block[1].setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(value.length() > 3 ? 64 : 160)); // "tails" fits the narrow column
    }

    /** Icon in a ring with its label under it. */
    private TextView action(String label, Path icon, View.OnClickListener click) {
        TextView t = text(label, Ui.BODY, Ui.REGULAR, Ui.TEXT);
        t.setGravity(Gravity.CENTER);
        t.setCompoundDrawables(null, Icons.drawable(icon, Ui.dp(80), true), null, null);
        t.setCompoundDrawablePadding(Ui.dp(8));
        t.setPadding(0, 0, Ui.dp(40), 0);
        if (click != null) t.setOnClickListener(click);
        return t;
    }

    /**
     * Any Home app but this one: that app directly when it is the only one, else Android's chooser
     * (on Android 6 it lists this app too). Null when there is none.
     */
    private Intent otherLauncher() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        Intent only = null;
        int others = 0;
        for (ResolveInfo r : getPackageManager().queryIntentActivities(home, 0)) {
            if (r.activityInfo.packageName.equals(getPackageName())) continue;
            others++;
            only = new Intent(home).setClassName(r.activityInfo.packageName, r.activityInfo.name);
        }
        return others == 0 ? null : others == 1 ? only : Intent.createChooser(home, "launcher");
    }

    /** Leaves the kiosk: only a long press starts the intent (null: "not available"); the caption says so. */
    private LinearLayout holdAction(String label, Path icon, final Intent intent) {
        final LinearLayout box = clear(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, 0, Ui.dp(40), 0);
        TextView t = action(label, icon, null);
        t.setPadding(0, 0, 0, 0);
        final TextView caption = text("hold to open", Ui.CAPTION, Ui.REGULAR, Ui.TEXT_DIM);
        t.setOnLongClickListener(v -> {
            try {
                if (intent == null) throw new ActivityNotFoundException();
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException e) {
                caption.setText("not available");
            }
            return true;
        });
        box.addView(t);
        box.addView(caption);
        return box;
    }

    /** Picks who starts and crowns that tile (a d20 each with tie rerolls gives the same odds). */
    private void highRoll() {
        int starter = random.nextInt(players);
        for (int p = 0; p < players; p++) ((TileView) table.getChildAt(p)).setStarter(p == starter);
    }

    /** Called on any life change: the crown has done its job. */
    void clearStarter() {
        for (int p = 0; p < players; p++) ((TileView) table.getChildAt(p)).setStarter(false);
    }

    // ---- Keypad ----

    /**
     * Keypad to set life directly, rotated toward the tile's player. OK applies the difference
     * through the tile (so the temporary delta shows it); empty OK or cancel keep the old value.
     */
    void showKeypad(final TileView tile) {
        LinearLayout pad = linear(LinearLayout.VERTICAL);
        int size = (int) (Math.min(table.getWidth(), table.getHeight()) * 0.85f);
        final FrameLayout overlay = popup(pad, tile.rotation(), size, size);
        final float textPx = size / 6f * 0.45f;

        final StringBuilder digits = new StringBuilder();
        final TextView display = sized(text(String.valueOf(tile.life()), 0, Ui.THIN, Ui.TEXT_DIM), textPx * 1.6f);
        display.setGravity(Gravity.CENTER);
        pad.addView(display, cell(false));

        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "<"};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = linear(LinearLayout.HORIZONTAL);
            for (int k = r * 3; k < r * 3 + 3; k++) {
                final String key = keys[k];
                TextView b = sized(tileButton(key, false), textPx);
                b.setTypeface(Ui.LIGHT);
                b.setOnClickListener(v -> {
                    if (key.equals("C")) digits.setLength(0);
                    else if (key.equals("<")) { if (digits.length() > 0) digits.setLength(digits.length() - 1); }
                    else if (digits.length() < 3) digits.append(key);
                    boolean empty = digits.length() == 0;
                    display.setText(empty ? String.valueOf(tile.life()) : digits);
                    display.setTextColor(empty ? Ui.TEXT_DIM : Ui.TEXT); // dim = current value
                });
                row.addView(b, cell(true));
            }
            pad.addView(row, cell(false));
        }

        LinearLayout actions = linear(LinearLayout.HORIZONTAL);
        TextView cancel = sized(outlined("cancel"), textPx * 0.7f);
        cancel.setOnClickListener(v -> closePopup(overlay));
        TextView ok = sized(tileButton("ok", true), textPx * 0.7f);
        ok.setOnClickListener(v -> {
            if (digits.length() > 0) tile.applyLife(Integer.parseInt(digits.toString()) - tile.life());
            closePopup(overlay);
        });
        actions.addView(cancel, cell(true));
        actions.addView(ok, cell(true));
        pad.addView(actions, cell(false));
    }

    // ---- Player screen ----

    /**
     * Player screen, full screen, rotated toward the tile's player. Two tabs (pivot headers):
     * "game": commander damage map (own commander included; left half of a seat -1, right half +1,
     * hold ±10) with the markers in a column beside it; "player": name and color.
     * Kill/revive and close stay in the header. ponytail: one markers column; a second fits later.
     */
    void showPlayer(final TileView tile) {
        final int p = tile.player();
        boolean sideways = tile.rotation() == 90 || tile.rotation() == 270;
        int w = sideways ? table.getHeight() : table.getWidth();
        int h = sideways ? table.getWidth() : table.getHeight();
        boolean portrait = w < h;
        final LinearLayout panel = page();
        final FrameLayout overlay = popup(panel, tile.rotation(), w, h);

        // Header: name line (color square + name), pivot headers under it; kill on the right.
        LinearLayout top = clear(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = clear(LinearLayout.VERTICAL);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout nameLine = clear(LinearLayout.HORIZONTAL);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);
        titles.addView(nameLine);
        final View square = new View(this);
        square.setBackgroundColor(colors[p]);
        LinearLayout.LayoutParams sq = new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20));
        sq.rightMargin = Ui.dp(10);
        nameLine.addView(square, sq);
        final TextView nameText = text(displayName(p), Ui.SECTION, Ui.REGULAR, Ui.TEXT);
        nameLine.addView(nameText);
        LinearLayout pivots = clear(LinearLayout.HORIZONTAL);
        titles.addView(pivots);
        final TextView gameTab = text("game", Ui.PIVOT, Ui.LIGHT, Ui.TEXT);
        final TextView playerTab = text("player", Ui.PIVOT, Ui.LIGHT, Ui.TEXT_DIM);
        pivots.addView(gameTab);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.leftMargin = Ui.dp(32);
        pivots.addView(playerTab, pl);
        final TextView kill = outlined(game.killed[p] ? "revive" : "kill");
        kill.setCompoundDrawables(Icons.drawable(Icons.SKULL, Ui.dp(26), false), null, null, null);
        kill.setCompoundDrawablePadding(Ui.dp(10));
        kill.setPadding(Ui.dp(20), 0, Ui.dp(20), 0);
        kill.setOnClickListener(v -> {
            game.setKilled(p, !game.killed[p]);
            kill.setText(game.killed[p] ? "revive" : "kill");
            tile.refresh();
        });
        LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-2, Ui.dp(60));
        kl.rightMargin = Ui.dp(Ui.MARGIN);
        top.addView(kill, kl);
        panel.addView(header(top, overlay));

        FrameLayout pages = new FrameLayout(this);
        LinearLayout.LayoutParams pgl = weighted(false, 1);
        pgl.topMargin = Ui.dp(Ui.MARGIN);
        panel.addView(pages, pgl);
        final LinearLayout gamePage = clear(portrait ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        final LinearLayout playerPage = clear(LinearLayout.VERTICAL);
        playerPage.setVisibility(View.GONE);
        pages.addView(gamePage, new FrameLayout.LayoutParams(-1, -1));
        pages.addView(playerPage, new FrameLayout.LayoutParams(-1, -1));
        gameTab.setOnClickListener(v -> {
            showTab(gamePage, playerPage, gameTab, playerTab);
            kill.setVisibility(View.VISIBLE); // kill belongs to the game, not to the look
        });
        playerTab.setOnClickListener(v -> {
            showTab(playerPage, gamePage, playerTab, gameTab);
            kill.setVisibility(View.GONE);
        });

        // ---- game tab: map + markers column ----
        final SeatMap map = new SeatMap(game, p, tile.rotation(), seats, colors, names, true);
        final View mapView = new View(this) {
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
                        src = map.seatAt(e.getX(), e.getY());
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
        gamePage.addView(mapView, weighted(!portrait, 1));

        LinearLayout markers = clear(portrait ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mkl = portrait
            ? new LinearLayout.LayoutParams(-1, Ui.dp(104)) : new LinearLayout.LayoutParams(Ui.dp(170), -1);
        if (portrait) mkl.topMargin = Ui.dp(Ui.MARGIN); else mkl.leftMargin = Ui.dp(Ui.MARGIN);
        gamePage.addView(markers, mkl);
        String[] labels = {"monarch", "initiative", "ascend", "poison", "exp", "tax"};
        Path[] icons = {Icons.CROWN, Icons.DOOR, Icons.CITY, Icons.POISON, Icons.EXP, Icons.TAX};
        final Marker[] cells = new Marker[labels.length];
        final Runnable showAll = () -> {
            cells[0].show(game.monarch == p, 0);
            cells[1].show(game.initiative == p, 0);
            cells[2].show(game.ascended[p], 0);
            cells[3].show(game.poison[p] > 0, game.poison[p]);
            cells[4].show(game.experience[p] > 0, game.experience[p]);
            cells[5].show(game.tax[p] > 0, game.tax[p]);
        };
        for (int i = 0; i < labels.length; i++) {
            final int k = i;
            cells[i] = new Marker(labels[i], icons[i]);
            // Toggles: monarch and initiative have one holder (taking one clears every other
            // tile), ascend is per player. Counters: tap +1 (tax +2), "−" beside the value.
            cells[i].root.setOnClickListener(v -> {
                if (k == 0) game.toggleMonarch(p);
                else if (k == 1) game.toggleInitiative(p);
                else if (k == 2) game.toggleAscended(p);
                else count(p, k, 1);
                showAll.run();
                for (int q = 0; q < players; q++) ((TileView) table.getChildAt(q)).refresh();
            });
            cells[i].minus.setOnClickListener(v -> {
                count(p, k, -1);
                showAll.run();
                tile.refresh();
            });
            LinearLayout.LayoutParams lp = weighted(portrait, 1);
            if (i < labels.length - 1) { if (portrait) lp.rightMargin = Ui.dp(8); else lp.bottomMargin = Ui.dp(8); }
            markers.addView(cells[i].root, lp);
        }
        showAll.run();

        // ---- player tab: name + presets with the mascot in the player's color beside, custom strip below ----
        LinearLayout look = clear(LinearLayout.HORIZONTAL);
        playerPage.addView(look);
        final LinearLayout form = clear(LinearLayout.VERTICAL);
        look.addView(form);
        final Mascot mascot = new Mascot(this, true);
        mascot.setBody(colors[p]);
        LinearLayout.LayoutParams mal = weighted(true, 1);
        mal.leftMargin = Ui.dp(Ui.PAGE);
        look.addView(mascot, mal);
        form.addView(section("name"), spaced());
        EditText name = new EditText(this);
        name.setText(names[p] == null ? "" : names[p]);
        name.setHint("player " + (p + 1));
        name.setSingleLine();
        name.setTextColor(Ui.GROUND);
        name.setHintTextColor(0xFF606060);
        name.setTypeface(Ui.REGULAR);
        name.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(Ui.BODY));
        name.setBackgroundColor(Ui.FIELD);
        name.setPadding(Ui.dp(12), 0, Ui.dp(12), 0);
        name.setFilters(new InputFilter[] {new InputFilter.LengthFilter(12)});
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                String t = s.toString().trim().toLowerCase();
                names[p] = t.isEmpty() ? null : t;
                nameText.setText(displayName(p));
                for (int q = 0; q < players; q++) ((TileView) table.getChildAt(q)).refresh(); // mini maps too
                mapView.invalidate();
            }
        });
        form.addView(name, new LinearLayout.LayoutParams(Ui.dp(400), Ui.dp(56)));

        form.addView(section("color"), spaced());
        final GradientDrawable[] swatches = new GradientDrawable[Ui.PLAYER.length];
        final int ring = Ui.dp(4), size = Ui.dp(72), gap = Ui.dp(12), perRow = 6;
        final HueStrip[] strip = new HueStrip[1]; // set below: the strip and the swatches ring each other's pick
        class Pick {
            void to(int color) {
                colors[p] = color;
                square.setBackgroundColor(color);
                mascot.setBody(color);
                for (int k = 0; k < Ui.PLAYER.length; k++) swatches[k].setStroke(Ui.PLAYER[k] == color ? ring : 0, Ui.TEXT);
                strip[0].show(color);
                for (int k = 0; k < players; k++) table.getChildAt(k).invalidate(); // mini maps too
                mapView.invalidate();
            }
        }
        final Pick pick = new Pick();
        LinearLayout swatchRow = null;
        for (int i = 0; i < Ui.PLAYER.length; i++) {
            final int color = Ui.PLAYER[i];
            if (i % perRow == 0) {
                swatchRow = clear(LinearLayout.HORIZONTAL);
                form.addView(swatchRow, new LinearLayout.LayoutParams(-2, -2));
            }
            swatches[i] = new GradientDrawable();
            swatches[i].setColor(color);
            swatches[i].setStroke(color == colors[p] ? ring : 0, Ui.TEXT); // white ring = chosen
            View swatch = new View(this);
            swatch.setBackground(swatches[i]);
            swatch.setOnClickListener(v -> pick.to(color));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.rightMargin = lp.bottomMargin = gap;
            swatchRow.addView(swatch, lp);
        }

        playerPage.addView(section("custom"), spaced());
        strip[0] = new HueStrip(this) {
            @Override public void onPick(int color) {
                pick.to(color);
            }
        };
        strip[0].show(colors[p]);
        playerPage.addView(strip[0], new LinearLayout.LayoutParams(-1, Ui.dp(56))); // the page's full width
    }

    private String displayName(int p) {
        return names[p] != null ? names[p] : "player " + (p + 1);
    }

    /** Counter k (3 poison, 4 experience, 5 commander tax: steps of 2) moved by d steps. */
    private void count(int p, int k, int d) {
        if (k == 3) game.changePoison(p, d);
        else if (k == 4) game.changeExperience(p, d);
        else game.changeTax(p, 2 * d);
    }

    private void showTab(View show, View hide, TextView on, TextView off) {
        show.setVisibility(View.VISIBLE);
        hide.setVisibility(View.GONE);
        on.setTextColor(Ui.TEXT);
        off.setTextColor(Ui.TEXT_DIM);
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(table.getWindowToken(), 0);
    }

    /**
     * Marker cell: icon with the value beside it (hidden at 0) and a small "−" after the value,
     * label under. On (toggle on, or counter above 0): white with black content.
     */
    private final class Marker {
        final LinearLayout root = clear(LinearLayout.VERTICAL);
        final Drawable icon;
        final TextView value, label, minus;

        Marker(String name, Path path) {
            root.setGravity(Gravity.CENTER);
            LinearLayout row = clear(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER); // the row is full width: center icon, value and "−"
            View iconView = new View(MainActivity.this);
            icon = Icons.drawable(path, Ui.dp(30), false);
            iconView.setBackground(icon);
            row.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(30), Ui.dp(30)));
            value = text("", 30, Ui.LIGHT, Ui.TEXT);
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2);
            vl.leftMargin = Ui.dp(10);
            row.addView(value, vl);
            minus = roundButton("−");
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(Ui.dp(36), Ui.dp(36));
            ml.leftMargin = Ui.dp(10);
            row.addView(minus, ml);
            root.addView(row);
            label = text(name, Ui.CAPTION, Ui.MEDIUM, Ui.TEXT);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-2, -2);
            ll.topMargin = Ui.dp(8);
            root.addView(label, ll);
        }

        void show(boolean on, int count) {
            int fg = on ? Ui.GROUND : Ui.TEXT;
            root.setBackgroundColor(on ? Ui.TEXT : Ui.SURFACE);
            icon.setTint(fg);
            value.setTextColor(fg);
            label.setTextColor(fg);
            value.setText(String.valueOf(count));
            value.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            minus.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            minus.setTextColor(fg);
            ((GradientDrawable) minus.getBackground()).setStroke(Ui.dp(Ui.STROKE), fg);
        }
    }

    // ---- Popups ----

    /**
     * Scrim over the table with content centered and rotated. w/h are in the rotated frame:
     * for 90/270 they may exceed the table's unrotated size. A tap on the scrim closes it.
     */
    private FrameLayout popup(View content, int rotation, int w, int h) {
        final FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Ui.SCRIM);
        overlay.setOnClickListener(v -> closePopup(overlay));
        content.setClickable(true); // taps on the content must not reach the overlay
        content.setRotation(rotation);
        overlay.addView(content, new FrameLayout.LayoutParams(w, h, Gravity.CENTER));
        table.addView(overlay);
        return overlay;
    }

    /**
     * Metro message dialog: a full-width SURFACE band across the middle of the scrim, title and
     * message on the left, buttons on the right (cancel outlined, the action filled). Only for
     * actions that cannot be undone. Cancel, or a tap on the scrim, closes it.
     */
    private void confirm(String title, String message, String action, final Runnable onConfirm) {
        LinearLayout band = linear(LinearLayout.VERTICAL);
        band.setBackgroundColor(Ui.SURFACE);
        int pad = Ui.dp(Ui.PAGE);
        band.setPadding(pad * 2, pad, pad * 2, pad);
        final FrameLayout overlay = popup(band, 0, table.getWidth(), -2);
        band.addView(text(title, Ui.TITLE, Ui.LIGHT, Ui.TEXT));
        TextView body = text(message, Ui.BODY, Ui.REGULAR, Ui.TEXT_DIM);
        body.setLineSpacing(0, 1.3f);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = Ui.dp(Ui.MARGIN);
        band.addView(body, bl);
        LinearLayout buttons = clear(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = Ui.dp(Ui.PAGE);
        band.addView(buttons, rl);
        TextView cancel = outlined("cancel");
        cancel.setOnClickListener(v -> closePopup(overlay));
        TextView ok = tileButton(action, true);
        ok.setOnClickListener(v -> {
            closePopup(overlay);
            onConfirm.run();
        });
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(Ui.dp(200), Ui.dp(64));
        cl.rightMargin = Ui.dp(16);
        buttons.addView(cancel, cl);
        buttons.addView(ok, new LinearLayout.LayoutParams(Ui.dp(200), Ui.dp(64)));
    }

    /** Removes a popup; also hides the keyboard if the name field opened it. */
    private void closePopup(View overlay) {
        InputMethodManager ime = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        ime.hideSoftInputFromWindow(table.getWindowToken(), 0);
        table.removeView(overlay);
        hideBars();
    }

    /** Full-screen popup page: transparent (the scrim shows), PAGE padding. */
    private LinearLayout page() {
        LinearLayout l = clear(LinearLayout.VERTICAL);
        int pad = Ui.dp(Ui.PAGE);
        l.setPadding(pad, Ui.dp(Ui.MARGIN), pad, pad);
        return l;
    }

    /** Title on the left, close (×) in a ring on the right. */
    private LinearLayout header(View title, final View overlay) {
        LinearLayout row = clear(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1)); // own height: descenders not cut
        View close = new View(this);
        close.setBackground(Icons.drawable(Icons.CLOSE, Ui.dp(60), true));
        close.setOnClickListener(v -> closePopup(overlay));
        row.addView(close, new LinearLayout.LayoutParams(Ui.dp(60), Ui.dp(60)));
        return row;
    }

    // ---- Widgets from tokens ----

    private TextView text(String s, float sizeDp, Typeface face, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTypeface(face);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.dp(sizeDp));
        t.setIncludeFontPadding(false);
        return t;
    }

    private static TextView sized(TextView t, float px) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        return t;
    }

    private TextView section(String s) {
        return text(s, Ui.SECTION, Ui.REGULAR, Ui.TEXT_DIM);
    }

    /** Flat square button: white with black text when selected, SURFACE otherwise. */
    private TextView tileButton(String s, boolean selected) {
        TextView t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT);
        t.setGravity(Gravity.CENTER);
        select(t, selected);
        return t;
    }

    private static void select(TextView t, boolean selected) {
        t.setBackgroundColor(selected ? Ui.TEXT : Ui.SURFACE);
        t.setTextColor(selected ? Ui.GROUND : Ui.TEXT);
        for (Drawable d : t.getCompoundDrawables()) if (d != null) d.setTint(selected ? Ui.GROUND : Ui.TEXT);
    }

    /** Secondary button: white outline, no fill. */
    private TextView outlined(String s) {
        TextView t = text(s, Ui.BODY, Ui.REGULAR, Ui.TEXT);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT);
        t.setBackground(g);
        return t;
    }

    /** Small round −/+ button with a white ring. */
    private TextView roundButton(String s) {
        TextView t = text(s, 28, Ui.LIGHT, Ui.TEXT);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(Ui.dp(Ui.STROKE), Ui.TEXT);
        t.setBackground(g);
        return t;
    }

    /** Section header spacing: some air above, a little below. */
    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(Ui.MARGIN);
        lp.bottomMargin = Ui.dp(12);
        return lp;
    }

    private static LinearLayout.LayoutParams weighted(boolean horizontal, float weight) {
        return horizontal
            ? new LinearLayout.LayoutParams(0, -1, weight)
            : new LinearLayout.LayoutParams(-1, 0, weight);
    }

    /** Keypad cell: equal share with a GAP around. */
    private static LinearLayout.LayoutParams cell(boolean horizontal) {
        LinearLayout.LayoutParams lp = weighted(horizontal, 1);
        int g = Ui.dp(Ui.GAP);
        lp.setMargins(g, g, g, g);
        return lp;
    }

    /** Black layout (screens, keypad). */
    private LinearLayout linear(int orientation) {
        LinearLayout l = clear(orientation);
        l.setBackgroundColor(Ui.GROUND);
        return l;
    }

    /** Transparent layout (inside full-screen popups: the scrim shows through). */
    private LinearLayout clear(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }
}
