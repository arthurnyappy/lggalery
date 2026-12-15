package com.arthur.lgcontrole;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final int BG = 0xFF0E0F12;
    private static final int KEY = 0xFF22252B;
    private static final int KEY_DARK = 0xFF191B20;
    private static final int TEXT = 0xFFEDEEF0;
    private static final int MUTED = 0xFF8A8F98;
    private static final int POWER_RED = 0xFFD7263D;

    private static final long REPEAT_DELAY_MS = 380;
    private static final long REPEAT_INTERVAL_MS = 130;

    private ConsumerIrManager ir;
    private boolean hasIr;
    private HandlerThread irThread;
    private Handler irHandler;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(BG);
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        hasIr = ir != null && ir.hasIrEmitter();

        irThread = new HandlerThread("ir-tx");
        irThread.start();
        irHandler = new Handler(irThread.getLooper());

        setContentView(buildUi());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        if (irThread != null) irThread.quitSafely();
    }

    // ---------- Envio IR ----------

    private void send(final long code) {
        if (!hasIr) {
            flashStatus("Sem emissor IR neste aparelho", true);
            return;
        }
        irHandler.post(new Runnable() {
            @Override public void run() {
                try {
                    ir.transmit(IrCodes.CARRIER_HZ, IrCodes.nec(code));
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        @Override public void run() { flashStatus("Falha ao enviar IR", true); }
                    });
                }
            }
        });
    }

    private void flashStatus(String msg, boolean error) {
        status.setText(msg);
        status.setTextColor(error ? 0xFFFF6B6B : MUTED);
    }

    // ---------- Interface ----------

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        scroll.addView(root);
        // Android 15+ desenha atrás das barras do sistema: compensa com as margens reais
        final LinearLayout rootRef = root;
        scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                rootRef.setPadding(dp(20), dp(20) + in.getSystemWindowInsetTop(),
                        dp(20), dp(24) + in.getSystemWindowInsetBottom());
                return in;
            }
        });

        // Cabeçalho
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Controle LG");
        title.setTextColor(TEXT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);
        status = new TextView(this);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        if (hasIr) flashStatus("Aponte o topo do celular para a TV", false);
        else flashStatus("Este aparelho não tem emissor infravermelho", true);
        header.addView(status);
        root.addView(header);

        // Linha 1: energia, entrada, mudo
        root.addView(row(
            key("⏻", IrCodes.POWER, false, POWER_RED, 24, "Ligar/desligar"),
            key("Entrada", IrCodes.INPUT, false, KEY, 15, "Entrada"),
            key("Mudo", IrCodes.MUTE, false, KEY, 15, "Mudo")
        ), lp(dp(64), dp(20)));

        // Linha 2: volume | centro | canal
        LinearLayout vc = new LinearLayout(this);
        vc.setOrientation(LinearLayout.HORIZONTAL);
        vc.addView(column(
            key("+", IrCodes.VOL_UP, true, KEY, 28, "Aumentar volume"),
            label("VOL"),
            key("−", IrCodes.VOL_DN, true, KEY, 28, "Diminuir volume")
        ), weight());
        vc.addView(column(
            key("Menu", IrCodes.MENU, false, KEY_DARK, 14, "Menu"),
            key("Q.Menu", IrCodes.QMENU, false, KEY_DARK, 14, "Menu rápido"),
            key("Info", IrCodes.INFO, false, KEY_DARK, 14, "Informações")
        ), weight());
        vc.addView(column(
            key("∧", IrCodes.CH_UP, true, KEY, 24, "Próximo canal"),
            label("CH"),
            key("∨", IrCodes.CH_DN, true, KEY, 24, "Canal anterior")
        ), weight());
        root.addView(vc, lp(LinearLayout.LayoutParams.WRAP_CONTENT, dp(14)));

        // Direcional
        root.addView(dpad(), lp(LinearLayout.LayoutParams.WRAP_CONTENT, dp(18)));

        // Teclado numérico
        for (int r = 0; r < 3; r++) {
            int a = r * 3 + 1;
            root.addView(row(
                key(String.valueOf(a), IrCodes.DIGITS[a], false, KEY, 22, "Número " + a),
                key(String.valueOf(a + 1), IrCodes.DIGITS[a + 1], false, KEY, 22, "Número " + (a + 1)),
                key(String.valueOf(a + 2), IrCodes.DIGITS[a + 2], false, KEY, 22, "Número " + (a + 2))
            ), lp(dp(56), r == 0 ? dp(18) : dp(8)));
        }
        root.addView(row(
            key("Sleep", IrCodes.SLEEP, false, KEY_DARK, 14, "Timer para desligar"),
            key("0", IrCodes.DIGITS[0], false, KEY, 22, "Número 0"),
            key("Q.View", IrCodes.QVIEW, false, KEY_DARK, 14, "Voltar ao canal anterior")
        ), lp(dp(56), dp(8)));

        // Teclas coloridas
        root.addView(row(
            key("", IrCodes.RED, false, 0xFFC62828, 14, "Vermelho"),
            key("", IrCodes.GREEN, false, 0xFF2E7D32, 14, "Verde"),
            key("", IrCodes.YELLOW, false, 0xFFF9A825, 14, "Amarelo"),
            key("", IrCodes.BLUE, false, 0xFF1565C0, 14, "Azul")
        ), lp(dp(34), dp(18)));

        root.addView(row(
            key("Formato", IrCodes.RATIO, false, KEY_DARK, 14, "Formato da tela"),
            key("Voltar", IrCodes.BACK, false, KEY_DARK, 14, "Voltar"),
            key("Sair", IrCodes.EXIT, false, KEY_DARK, 14, "Sair")
        ), lp(dp(50), dp(8)));

        return scroll;
    }

    private View dpad() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        int h = dp(64);
        g.addView(row(
            spacer(),
            key("▲", IrCodes.UP, true, KEY, 20, "Cima"),
            spacer()
        ), lp(h, 0));
        TextView ok = key("OK", IrCodes.OK, false, 0xFF353A43, 18, "OK");
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        g.addView(row(
            key("◀", IrCodes.LEFT, true, KEY, 20, "Esquerda"),
            ok,
            key("▶", IrCodes.RIGHT, true, KEY, 20, "Direita")
        ), lp(h, dp(8)));
        g.addView(row(
            spacer(),
            key("▼", IrCodes.DOWN, true, KEY, 20, "Baixo"),
            spacer()
        ), lp(h, dp(8)));
        return g;
    }

    // ---------- Helpers ----------

    private TextView key(String text, final long code, final boolean repeat, int color,
                         float sp, String description) {
        final TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(description);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(16));
        t.setBackground(bg);
        t.setClickable(true);

        final Runnable repeater = new Runnable() {
            @Override public void run() {
                send(code);
                ui.postDelayed(this, REPEAT_INTERVAL_MS);
            }
        };

        t.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.setAlpha(0.55f);
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        send(code);
                        if (repeat) ui.postDelayed(repeater, REPEAT_DELAY_MS);
                        return true;
                    case MotionEvent.ACTION_UP:
                        v.performClick();
                        // fall through
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(1f);
                        ui.removeCallbacks(repeater);
                        return true;
                }
                return false;
            }
        });
        // Acessibilidade (TalkBack): duplo toque envia o comando
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { /* o toque já enviou no ACTION_DOWN */ }
        });
        t.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public boolean performAccessibilityAction(View host, int action, Bundle args) {
                if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) {
                    send(code);
                    return true;
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
        return t;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(MUTED);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private View spacer() {
        return new View(this);
    }

    private LinearLayout row(View... views) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) p.leftMargin = dp(8);
            r.addView(views[i], p);
        }
        return r;
    }

    /** Coluna de 3 itens: botão, rótulo/botão, botão. */
    private LinearLayout column(View top, View middle, View bottom) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.addView(top, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(60)));
        LinearLayout.LayoutParams mid =
            new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(60));
        mid.topMargin = dp(8);
        c.addView(middle, mid);
        LinearLayout.LayoutParams bot =
            new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(60));
        bot.topMargin = dp(8);
        c.addView(bottom, bot);
        return c;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.leftMargin = dp(4);
        p.rightMargin = dp(4);
        return p;
    }

    private LinearLayout.LayoutParams lp(int height, int topMargin) {
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height);
        p.topMargin = topMargin;
        return p;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
