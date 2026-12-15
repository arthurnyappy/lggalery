package com.arthur.lgcontrole;

import android.app.Activity;
import android.content.Context;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity implements Sender {

    private static final String HINT = "Aponte o topo do celular para a TV";

    private ConsumerIrManager ir;
    private boolean hasIr;
    private HandlerThread irThread;
    private Handler irHandler;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView scroll;
    private TextView status;
    private LedView led;
    private int builtW = -1, builtH = -1;
    private String lastName;
    private int count;

    private final Runnable resetStatus = new Runnable() {
        @Override public void run() { showHint(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(Theme.BG);
        w.setStatusBarColor(Theme.BG);
        w.setNavigationBarColor(Theme.BG);

        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        hasIr = ir != null && ir.hasIrEmitter();

        irThread = new HandlerThread("ir-tx");
        irThread.start();
        irHandler = new Handler(irThread.getLooper());

        final FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Theme.BG);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
                return in;
            }
        });

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b,
                                                 int ol, int ot, int or, int ob) {
                final int w = r - l, h = b - t;
                if (w > 0 && h > 0 && (w != builtW || h != builtH)) {
                    builtW = w;
                    builtH = h;
                    v.post(new Runnable() {
                        @Override public void run() { build(w, h); }
                    });
                }
            }
        });
        root.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        if (irThread != null) irThread.quitSafely();
    }

    // ---------- Envio IR ----------

    @Override
    public void send(final long code, String name, boolean repeat) {
        if (!hasIr) {
            status.setText("Sem emissor infravermelho neste aparelho");
            status.setTextColor(0xFFFF6B6B);
            return;
        }
        led.blink();
        count = (repeat && name.equals(lastName)) ? count + 1 : 1;
        lastName = name;
        status.setText(count > 1 ? name + "  ×" + count : name);
        status.setTextColor(Theme.ACCENT);
        ui.removeCallbacks(resetStatus);
        ui.postDelayed(resetStatus, 2500);

        irHandler.post(new Runnable() {
            @Override public void run() {
                try {
                    ir.transmit(IrCodes.CARRIER_HZ, IrCodes.nec(code));
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() {
                            status.setText("Falha ao enviar o sinal IR");
                            status.setTextColor(0xFFFF6B6B);
                        }
                    });
                }
            }
        });
    }

    private void showHint() {
        if (status == null) return;
        if (hasIr) {
            status.setText(HINT);
            status.setTextColor(Theme.MUTED);
        } else {
            status.setText("Este aparelho não tem emissor infravermelho");
            status.setTextColor(0xFFFF6B6B);
        }
    }

    // ---------- Layout que se ajusta à tela ----------

    /**
     * Calcula o tamanho de cada botão a partir da área visível, para o controle inteiro
     * caber na tela sem rolar (RedMagic 11 Pro, Poco X6 e afins). Em telas muito baixas
     * os botões param num tamanho mínimo e a tela passa a rolar.
     */
    private void build(int vw, int vh) {
        float d = getResources().getDisplayMetrics().density;

        int padX = Math.round(16 * d);
        int padTop = Math.round(6 * d), padBottom = Math.round(10 * d);
        float cw = Math.min(vw - 2f * padX, 460 * d);
        int g = Math.round(clamp(vh * 0.009f, 6 * d, 10 * d));    // espaço entre botões
        int sg = Math.round(clamp(vh * 0.017f, 9 * d, 18 * d));   // espaço entre grupos
        int header = Math.round(56 * d);

        final float NUM = 0.82f, COLOR = 0.42f, BOTTOM = 0.82f, DPAD = 3.3f;
        float coef = 1f + 3f + 4 * NUM + COLOR + BOTTOM;
        float fixed = padTop + padBottom + header + 6 * sg + 2 * g + 3 * g;

        float u0 = (vh - fixed) / (coef + DPAD);
        float dpad = Math.min(cw * 0.80f, DPAD * u0);
        float u = clamp((vh - fixed - dpad) / coef, 44 * d, 84 * d);
        if (u <= 44 * d + 0.5f) dpad = Math.min(cw * 0.80f, DPAD * u);
        dpad = Math.max(dpad, 150 * d);

        int U = Math.round(u);
        int D = Math.round(dpad);
        int N = Math.round(u * NUM);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setPadding(padX, padTop, padX, padBottom);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(col, new LinearLayout.LayoutParams(Math.round(cw),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        // Cabeçalho: título, status e LED
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Controle LG");
        title.setTextColor(Theme.TEXT);
        title.setTypeface(Theme.BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
        texts.addView(title);
        status = new TextView(this);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        status.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        status.setTypeface(Theme.MEDIUM);
        texts.addView(status);
        head.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        led = new LedView(this);
        led.setDisabled(!hasIr);
        head.addView(led, new LinearLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d)));
        col.addView(head, lp(header, 0));
        showHint();

        // Energia, entrada, mudo
        col.addView(row(g,
                key(IrCodes.POWER, "Ligar/desligar", "", KeyButton.POWER, false, Theme.POWER, 0.3f),
                key(IrCodes.INPUT, "Entrada", "Entrada", KeyButton.INPUT, false, Theme.KEY, 0.3f),
                key(IrCodes.MUTE, "Mudo", "Mudo", KeyButton.MUTE, false, Theme.KEY, 0.3f)
        ), lp(U, sg));

        // Volume | menus | canal
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.HORIZONTAL);
        block.addView(column(U, g,
                key(IrCodes.VOL_UP, "Volume +", "", KeyButton.PLUS, true, Theme.KEY, 0.3f),
                KeyButton.label(this, "VOL", 0.26f),
                key(IrCodes.VOL_DN, "Volume −", "", KeyButton.MINUS, true, Theme.KEY, 0.3f)
        ), colLp(0, g));
        block.addView(column(U, g,
                key(IrCodes.MENU, "Menu", "Menu", KeyButton.NONE, false, Theme.KEY_DARK, 0.27f),
                key(IrCodes.QMENU, "Q.Menu", "Q.Menu", KeyButton.NONE, false, Theme.KEY_DARK, 0.27f),
                key(IrCodes.INFO, "Info", "Info", KeyButton.NONE, false, Theme.KEY_DARK, 0.27f)
        ), colLp(g, g));
        block.addView(column(U, g,
                key(IrCodes.CH_UP, "Canal +", "", KeyButton.CHEV_UP, true, Theme.KEY, 0.3f),
                KeyButton.label(this, "CH", 0.26f),
                key(IrCodes.CH_DN, "Canal −", "", KeyButton.CHEV_DOWN, true, Theme.KEY, 0.3f)
        ), colLp(g, 0));
        col.addView(block, lp(LinearLayout.LayoutParams.WRAP_CONTENT, sg));

        // Direcional
        DpadView dp = new DpadView(this, this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(D, D);
        dlp.gravity = Gravity.CENTER_HORIZONTAL;
        dlp.topMargin = sg;
        col.addView(dp, dlp);

        // Números
        for (int r = 0; r < 3; r++) {
            int a = r * 3 + 1;
            col.addView(row(g, digit(a), digit(a + 1), digit(a + 2)), lp(N, r == 0 ? sg : g));
        }
        col.addView(row(g,
                key(IrCodes.SLEEP, "Sleep", "Sleep", KeyButton.NONE, false, Theme.KEY_DARK, 0.30f),
                digit(0),
                key(IrCodes.QVIEW, "Canal anterior", "Q.View", KeyButton.NONE, false, Theme.KEY_DARK, 0.30f)
        ), lp(N, g));

        // Teclas coloridas
        col.addView(row(g,
                key(IrCodes.RED, "Vermelho", "", KeyButton.NONE, false, 0xFFC62828, 0.3f),
                key(IrCodes.GREEN, "Verde", "", KeyButton.NONE, false, 0xFF2E7D32, 0.3f),
                key(IrCodes.YELLOW, "Amarelo", "", KeyButton.NONE, false, 0xFFF2A916, 0.3f),
                key(IrCodes.BLUE, "Azul", "", KeyButton.NONE, false, 0xFF1565C0, 0.3f)
        ), lp(Math.round(u * COLOR), sg));

        // Formato, voltar, sair
        col.addView(row(g,
                key(IrCodes.RATIO, "Formato da tela", "Formato", KeyButton.NONE, false, Theme.KEY_DARK, 0.30f),
                key(IrCodes.BACK, "Voltar", "Voltar", KeyButton.BACK, false, Theme.KEY_DARK, 0.30f),
                key(IrCodes.EXIT, "Sair", "Sair", KeyButton.NONE, false, Theme.KEY_DARK, 0.30f)
        ), lp(Math.round(u * BOTTOM), g));

        scroll.removeAllViews();
        scroll.addView(wrap, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    // ---------- Helpers ----------

    private KeyButton key(long code, String name, String label, int icon, boolean repeat,
                          int color, float textScale) {
        return new KeyButton(this, this, code, name, label, icon, repeat, color, textScale);
    }

    private KeyButton digit(int n) {
        return key(IrCodes.DIGITS[n], "Número " + n, String.valueOf(n), KeyButton.NONE,
                false, Theme.KEY, 0.42f);
    }

    private LinearLayout row(int gap, View... views) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) p.leftMargin = gap;
            r.addView(views[i], p);
        }
        return r;
    }

    private LinearLayout column(int cell, int gap, View... views) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, cell);
            if (i > 0) p.topMargin = gap;
            c.addView(views[i], p);
        }
        return c;
    }

    private LinearLayout.LayoutParams colLp(int left, int right) {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = left / 2;
        p.rightMargin = right / 2;
        return p;
    }

    private LinearLayout.LayoutParams lp(int height, int top) {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height);
        p.topMargin = top;
        return p;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
