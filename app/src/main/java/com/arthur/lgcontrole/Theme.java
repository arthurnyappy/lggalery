package com.arthur.lgcontrole;

import android.graphics.Color;
import android.graphics.Typeface;

final class Theme {
    private Theme() {}

    static final int BG       = 0xFF0C0D10;
    static final int KEY      = 0xFF23262D;
    static final int KEY_DARK = 0xFF191B20;
    static final int OK_KEY   = 0xFF30343C;
    static final int TEXT     = 0xFFF1F2F4;
    static final int MUTED    = 0xFF8B909A;
    static final int ACCENT   = 0xFF6CB8FF;
    static final int POWER    = 0xFFE0263F;
    static final int LED_ON   = 0xFFFF3347;
    static final int EDGE     = 0x14FFFFFF;

    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface BOLD   = Typeface.create("sans-serif", Typeface.BOLD);

    /** Mistura a cor com branco (t = 0..1). */
    static int lighten(int c, float t) {
        return blend(c, Color.WHITE, t);
    }

    static int blend(int a, int b, float t) {
        float u = 1f - t;
        return Color.argb(
            Math.round(Color.alpha(a) * u + Color.alpha(b) * t),
            Math.round(Color.red(a) * u + Color.red(b) * t),
            Math.round(Color.green(a) * u + Color.green(b) * t),
            Math.round(Color.blue(a) * u + Color.blue(b) * t));
    }

    static int withAlpha(int c, float a) {
        return (c & 0x00FFFFFF) | (Math.round(Math.max(0, Math.min(1, a)) * 255) << 24);
    }
}
