package com.arthur.lgcontrole;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Direcional circular: anel com 4 setores + OK no centro. */
public class DpadView extends View {

    private static final int NONE = -1, OK = 0, RIGHT = 1, DOWN = 2, LEFT = 3, UP = 4;
    private static final long REPEAT_DELAY = 380, REPEAT_EVERY = 130;

    private static final long[] CODES = {IrCodes.OK, IrCodes.RIGHT, IrCodes.DOWN, IrCodes.LEFT, IrCodes.UP};
    private static final String[] NAMES = {"OK", "Direita", "Baixo", "Esquerda", "Cima"};

    private final Sender sender;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF outer = new RectF(), inner = new RectF();
    private final Path path = new Path();

    private int zone = NONE;      // zona destacada
    private boolean down;
    private float press;
    private ValueAnimator anim;
    private float cx, cy, R, r;

    private final Runnable repeater = new Runnable() {
        @Override public void run() {
            if (!down || zone <= OK) return;
            sender.send(CODES[zone], NAMES[zone], true);
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            postDelayed(this, REPEAT_EVERY);
        }
    };

    public DpadView(Context c, Sender sender) {
        super(c);
        this.sender = sender;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Theme.BOLD);
        setContentDescription("Direcional: cima, baixo, esquerda, direita e OK");
        setClickable(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        cx = w / 2f;
        cy = h / 2f;
        R = Math.min(w, h) / 2f - 3 * getResources().getDisplayMetrics().density;
        r = R * 0.40f;
        outer.set(cx - R, cy - R, cx + R, cy + R);
        inner.set(cx - r, cy - r, cx + r, cy + r);
    }

    // ---------- Toque ----------

    private int hit(float x, float y) {
        float dx = x - cx, dy = y - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist > R * 1.08f) return NONE;
        if (dist < r) return OK;
        double a = Math.toDegrees(Math.atan2(dy, dx)); // 0 = direita, 90 = baixo
        if (a >= -45 && a < 45) return RIGHT;
        if (a >= 45 && a < 135) return DOWN;
        if (a >= -135 && a < -45) return UP;
        return LEFT;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                int z = hit(e.getX(), e.getY());
                if (z == NONE) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                down = true;
                zone = z;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                sender.send(CODES[z], NAMES[z], false);
                animateTo(1f, 70);
                if (z != OK) postDelayed(repeater, REPEAT_DELAY);
                return true;
            }
            case MotionEvent.ACTION_MOVE:
                if (down && hit(e.getX(), e.getY()) != zone) release();
                return true;
            case MotionEvent.ACTION_UP:
                if (down) performClick();
                release();
                return true;
            case MotionEvent.ACTION_CANCEL:
                release();
                return true;
        }
        return false;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void release() {
        if (!down) return;
        down = false;
        removeCallbacks(repeater);
        animateTo(0f, 240);
    }

    private void animateTo(float target, long ms) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(press, target);
        anim.setDuration(ms);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                press = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(repeater);
        if (anim != null) anim.cancel();
    }

    // ---------- Desenho ----------

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;

        // Anel
        fill.setColor(Theme.KEY);
        c.drawCircle(cx, cy, R, fill);
        line.setStrokeWidth(d);
        line.setColor(Theme.EDGE);
        c.drawCircle(cx, cy, R, line);

        // Setor pressionado
        if (zone > OK && press > 0.01f) {
            float start = new float[]{0, -45, 45, 135, 225}[zone];
            path.reset();
            path.arcTo(outer, start, 90);
            path.arcTo(inner, start + 90, -90);
            path.close();
            fill.setColor(Theme.withAlpha(Theme.lighten(Theme.KEY, 0.32f), press));
            c.drawPath(path, fill);
            line.setStrokeWidth(2.2f * d);
            line.setColor(Theme.withAlpha(Theme.ACCENT, 0.95f * press));
            c.drawPath(path, line);
        }

        // Divisórias diagonais
        line.setStrokeWidth(2f * d);
        line.setColor(Theme.BG);
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            c.drawLine(cx + cos * r, cy + sin * r, cx + cos * R, cy + sin * R, line);
        }

        // Setas
        float mid = (r + R) / 2f, s = R * 0.085f;
        line.setStrokeWidth(Math.max(2f * d, R * 0.035f));
        for (int z = RIGHT; z <= UP; z++) {
            double a = Math.toRadians(new float[]{0, 0, 90, 180, 270}[z]);
            float ax = cx + (float) Math.cos(a) * mid, ay = cy + (float) Math.sin(a) * mid;
            boolean on = zone == z && press > 0.01f;
            line.setColor(on ? Theme.blend(Theme.TEXT, Theme.ACCENT, press) : Theme.TEXT);
            // chevron apontando para fora
            float ux = (float) Math.cos(a), uy = (float) Math.sin(a);
            float px = -uy, py = ux;
            path.reset();
            path.moveTo(ax - ux * s + px * s * 1.3f, ay - uy * s + py * s * 1.3f);
            path.lineTo(ax + ux * s, ay + uy * s);
            path.lineTo(ax - ux * s - px * s * 1.3f, ay - uy * s - py * s * 1.3f);
            c.drawPath(path, line);
        }

        // Centro (OK)
        fill.setColor(Theme.BG);
        c.drawCircle(cx, cy, r, fill);
        float ok = r - 4 * d;
        boolean okOn = zone == OK && press > 0.01f;
        float p = okOn ? press : 0f;
        float rr = ok * (1f - 0.06f * p);
        fill.setColor(Theme.blend(Theme.OK_KEY, Theme.lighten(Theme.OK_KEY, 0.32f), p));
        c.drawCircle(cx, cy, rr, fill);
        line.setStrokeWidth(okOn ? 2.2f * d : d);
        line.setColor(okOn ? Theme.withAlpha(Theme.ACCENT, 0.95f * p) : Theme.EDGE);
        c.drawCircle(cx, cy, rr, line);

        text.setColor(Theme.TEXT);
        text.setTextSize(r * 0.42f);
        c.drawText("OK", cx, cy - (text.descent() + text.ascent()) / 2f, text);
    }
}
