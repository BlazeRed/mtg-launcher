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
    private String lifeText;
    private float localY; // set by toLocal()

    public TileView(Context ctx, GameState game, int player, int rotation, int color) {
        super(ctx);
        this.game = game;
        this.player = player;
        this.rotation = rotation;
        this.color = color;
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);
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
        c.restore();
    }

    /** Screen point -> player's frame. Only Y is needed for now (swipe in T10 will need X too). */
    private void toLocal(float x, float y) {
        int w = getWidth(), h = getHeight();
        if (rotation == 90) localY = w - x;
        else if (rotation == 180) localY = h - y;
        else if (rotation == 270) localY = x;
        else localY = y;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        toLocal(e.getX(), e.getY());
        float lh = sideways() ? getWidth() : getHeight();
        game.changeLife(player, localY < lh / 2f ? 1 : -1);
        lifeText = String.valueOf(game.life[player]); // allocate on tap, not in onDraw
        invalidate();
        return true;
    }
}
