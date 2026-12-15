package com.arthur.lgcontrole;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** LED que pisca a cada sinal enviado, como num controle de verdade. */
public class LedView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float level;
    private boolean disabled;
    private ValueAnimator anim;

    public LedView(Context c) {
        super(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setDisabled(boolean d) {
        disabled = d;
        invalidate();
    }

    public void blink() {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(1f, 0f);
        anim.setDuration(240);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                level = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (anim != null) anim.cancel();
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float core = Math.min(getWidth(), getHeight()) * 0.22f;
        if (disabled) {
            p.setColor(0xFF3A3D44);
            c.drawCircle(cx, cy, core, p);
            return;
        }
        if (level > 0.01f) {
            p.setColor(Theme.withAlpha(Theme.LED_ON, 0.18f * level));
            c.drawCircle(cx, cy, core * 2.3f, p);
            p.setColor(Theme.withAlpha(Theme.LED_ON, 0.35f * level));
            c.drawCircle(cx, cy, core * 1.5f, p);
        }
        p.setColor(Theme.blend(0xFF4A1A20, Theme.LED_ON, level));
        c.drawCircle(cx, cy, core, p);
    }
}
