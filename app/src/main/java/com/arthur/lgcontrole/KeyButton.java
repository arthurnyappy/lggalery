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
import android.view.animation.OvershootInterpolator;

/** Botão desenhado à mão: escala com o tamanho, ícones vetoriais e animação ao tocar. */
public class KeyButton extends View {

    public static final int NONE = 0, POWER = 1, PLUS = 2, MINUS = 3, CHEV_UP = 4,
            CHEV_DOWN = 5, MUTE = 6, INPUT = 7, BACK = 8;

    private static final long REPEAT_DELAY = 380, REPEAT_EVERY = 130;

    private final long code;
    private final String name;
    private final String label;
    private final int icon;
    private final boolean repeat;
    private final boolean interactive;
    private final int base;
    private final int glow;
    private final float textScale;
    private final Sender sender;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    private float press;          // 0 = solto, 1 = pressionado
    private boolean down;
    private boolean fromTouch;
    private ValueAnimator anim;

    private final Runnable repeater = new Runnable() {
        @Override public void run() {
            if (!down) return;
            sender.send(code, name, true);
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            pulse();
            postDelayed(this, REPEAT_EVERY);
        }
    };

    public KeyButton(Context c, Sender sender, long code, String name, String label, int icon,
                     boolean repeat, int base, float textScale) {
        super(c);
        this.sender = sender;
        this.code = code;
        this.name = name;
        this.label = label;
        this.icon = icon;
        this.repeat = repeat;
        this.base = base;
        this.textScale = textScale;
        this.interactive = sender != null;
        this.glow = base == Theme.POWER ? 0xFFFF7A8A : Theme.ACCENT;

        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Theme.MEDIUM);
        text.setColor(interactive ? Theme.TEXT : Theme.MUTED);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setColor(Theme.TEXT);
        stroke.setStyle(Paint.Style.STROKE);

        setContentDescription(name);
        if (interactive) {
            setClickable(true);
            setFocusable(true);
        }
    }

    /** Rótulo fixo, sem fundo e sem toque (ex.: "VOL"). */
    public static KeyButton label(Context c, String text, float scale) {
        return new KeyButton(c, null, 0, text, text, NONE, false, 0, scale);
    }

    // ---------- Toque ----------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!interactive) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                sender.send(code, name, false);
                animateTo(1f, 70, false);
                if (repeat) postDelayed(repeater, REPEAT_DELAY);
                return true;
            case MotionEvent.ACTION_MOVE:
                float slop = getHeight() * 0.35f;
                if (down && (e.getX() < -slop || e.getY() < -slop
                        || e.getX() > getWidth() + slop || e.getY() > getHeight() + slop)) {
                    release();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (down) {
                    fromTouch = true;
                    performClick();
                    fromTouch = false;
                }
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
        boolean r = super.performClick();
        // Clique vindo do TalkBack/teclado (o toque já enviou no ACTION_DOWN)
        if (!fromTouch && interactive) {
            sender.send(code, name, false);
            pulse();
        }
        return r;
    }

    private void release() {
        if (!down) return;
        down = false;
        removeCallbacks(repeater);
        animateTo(0f, 260, true);
    }

    private void pulse() {
        press = 1f;
        invalidate();
        if (!down) animateTo(0f, 260, true);
    }

    private void animateTo(float target, long ms, boolean overshoot) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(press, target);
        anim.setDuration(ms);
        anim.setInterpolator(overshoot ? new OvershootInterpolator(2.2f) : new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                press = (Float) a.getAnimatedValue();
                float s = 1f - 0.07f * press;
                setScaleX(s);
                setScaleY(s);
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
        float w = getWidth(), h = getHeight();
        float d = getResources().getDisplayMetrics().density;

        if (interactive) {
            float p = Math.max(0f, Math.min(1f, press));
            float r = Math.min(h * 0.30f, 20 * d);
            rect.set(d, d, w - d, h - d);
            fill.setColor(Theme.blend(base, Theme.lighten(base, 0.30f), p));
            c.drawRoundRect(rect, r, r, fill);
            stroke.setStrokeWidth(d);
            stroke.setColor(Theme.EDGE);
            c.drawRoundRect(rect, r, r, stroke);
            if (p > 0.01f) {
                stroke.setStrokeWidth(2.2f * d);
                stroke.setColor(Theme.withAlpha(glow, 0.95f * p));
                c.drawRoundRect(rect, r, r, stroke);
            }
        }

        float cx = w / 2f;
        boolean hasIcon = icon != NONE;
        boolean hasLabel = label != null && label.length() > 0;

        if (hasIcon) {
            float s = Math.min(w, h) * (hasLabel ? 0.40f : 0.46f);
            float cy = hasLabel ? h * 0.40f : h / 2f;
            ink.setStrokeWidth(Math.max(2f * d, s * 0.10f));
            drawIcon(c, cx, cy, s);
        }
        if (hasLabel) {
            float size = hasIcon ? Math.min(h * 0.17f, 14 * d) : h * textScale;
            text.setTextSize(size);
            float max = w * 0.84f;
            float tw = text.measureText(label);
            if (tw > max) text.setTextSize(size * max / tw);
            float baseY = hasIcon ? h * 0.82f : h / 2f - (text.descent() + text.ascent()) / 2f;
            c.drawText(label, cx, baseY, text);
        }
    }

    private void drawIcon(Canvas c, float cx, float cy, float s) {
        path.reset();
        switch (icon) {
            case POWER: {
                float r = s * 0.42f;
                rect.set(cx - r, cy - r + s * 0.06f, cx + r, cy + r + s * 0.06f);
                c.drawArc(rect, -55, 290, false, ink);
                c.drawLine(cx, cy - s * 0.48f, cx, cy - s * 0.02f, ink);
                break;
            }
            case PLUS:
                c.drawLine(cx - s * 0.36f, cy, cx + s * 0.36f, cy, ink);
                c.drawLine(cx, cy - s * 0.36f, cx, cy + s * 0.36f, ink);
                break;
            case MINUS:
                c.drawLine(cx - s * 0.36f, cy, cx + s * 0.36f, cy, ink);
                break;
            case CHEV_UP:
                path.moveTo(cx - s * 0.36f, cy + s * 0.18f);
                path.lineTo(cx, cy - s * 0.18f);
                path.lineTo(cx + s * 0.36f, cy + s * 0.18f);
                c.drawPath(path, ink);
                break;
            case CHEV_DOWN:
                path.moveTo(cx - s * 0.36f, cy - s * 0.18f);
                path.lineTo(cx, cy + s * 0.18f);
                path.lineTo(cx + s * 0.36f, cy - s * 0.18f);
                c.drawPath(path, ink);
                break;
            case MUTE: {
                path.moveTo(cx - s * 0.48f, cy - s * 0.14f);
                path.lineTo(cx - s * 0.28f, cy - s * 0.14f);
                path.lineTo(cx - s * 0.04f, cy - s * 0.38f);
                path.lineTo(cx - s * 0.04f, cy + s * 0.38f);
                path.lineTo(cx - s * 0.28f, cy + s * 0.14f);
                path.lineTo(cx - s * 0.48f, cy + s * 0.14f);
                path.close();
                c.drawPath(path, ink);
                c.drawLine(cx + s * 0.16f, cy - s * 0.16f, cx + s * 0.46f, cy + s * 0.16f, ink);
                c.drawLine(cx + s * 0.16f, cy + s * 0.16f, cx + s * 0.46f, cy - s * 0.16f, ink);
                break;
            }
            case INPUT: {
                float r = s * 0.08f;
                rect.set(cx - s * 0.30f, cy - s * 0.34f, cx + s * 0.50f, cy + s * 0.34f);
                c.drawRoundRect(rect, r, r, ink);
                c.drawLine(cx - s * 0.55f, cy, cx + s * 0.16f, cy, ink);
                path.moveTo(cx - s * 0.02f, cy - s * 0.17f);
                path.lineTo(cx + s * 0.16f, cy);
                path.lineTo(cx - s * 0.02f, cy + s * 0.17f);
                c.drawPath(path, ink);
                break;
            }
            case BACK:
                path.moveTo(cx + s * 0.38f, cy + s * 0.32f);
                path.lineTo(cx + s * 0.38f, cy - s * 0.04f);
                path.lineTo(cx - s * 0.36f, cy - s * 0.04f);
                path.moveTo(cx - s * 0.14f, cy - s * 0.26f);
                path.lineTo(cx - s * 0.36f, cy - s * 0.04f);
                path.lineTo(cx - s * 0.14f, cy + s * 0.18f);
                c.drawPath(path, ink);
                break;
        }
    }
}
