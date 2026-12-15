package com.arthur.lgcontrole;

/**
 * Códigos IR das TVs LG (protocolo NEC, endereço 0x04 -> prefixo 0x20DF).
 * Os valores seguem a convenção do IRremote: 32 bits enviados do bit mais significativo para o menos.
 */
public final class IrCodes {
    private IrCodes() {}

    public static final int CARRIER_HZ = 38000;

    // Energia / entrada
    public static final long POWER  = 0x20DF10EFL;
    public static final long INPUT  = 0x20DFD02FL;
    public static final long MUTE   = 0x20DF906FL;

    // Volume / canal
    public static final long VOL_UP = 0x20DF40BFL;
    public static final long VOL_DN = 0x20DFC03FL;
    public static final long CH_UP  = 0x20DF00FFL;
    public static final long CH_DN  = 0x20DF807FL;
    public static final long QVIEW  = 0x20DF58A7L; // canal anterior

    // Navegação
    public static final long UP     = 0x20DF02FDL;
    public static final long DOWN   = 0x20DF827DL;
    public static final long LEFT   = 0x20DFE01FL;
    public static final long RIGHT  = 0x20DF609FL;
    public static final long OK     = 0x20DF22DDL;
    public static final long MENU   = 0x20DFC23DL; // Menu / Configurações
    public static final long BACK   = 0x20DF14EBL;
    public static final long EXIT   = 0x20DFDA25L;
    public static final long INFO   = 0x20DF55AAL;
    public static final long QMENU  = 0x20DFA25DL;
    public static final long RATIO  = 0x20DF9E61L; // formato da tela
    public static final long SLEEP  = 0x20DF708FL;

    // Cores
    public static final long RED    = 0x20DF4EB1L;
    public static final long GREEN  = 0x20DF8E71L;
    public static final long YELLOW = 0x20DFC639L;
    public static final long BLUE   = 0x20DF8679L;

    // Números 0–9
    public static final long[] DIGITS = {
        0x20DF08F7L, 0x20DF8877L, 0x20DF48B7L, 0x20DFC837L, 0x20DF28D7L,
        0x20DFA857L, 0x20DF6897L, 0x20DFE817L, 0x20DF18E7L, 0x20DF9867L
    };

    // Tempos NEC em microssegundos
    private static final int HDR_MARK = 9000, HDR_SPACE = 4500;
    private static final int BIT_MARK = 560, ONE_SPACE = 1690, ZERO_SPACE = 560;

    /** Converte um código NEC de 32 bits no padrão liga/desliga (µs) que o ConsumerIrManager espera. */
    public static int[] nec(long code) {
        int[] p = new int[2 + 32 * 2 + 1];
        int i = 0;
        p[i++] = HDR_MARK;
        p[i++] = HDR_SPACE;
        for (int bit = 31; bit >= 0; bit--) {
            p[i++] = BIT_MARK;
            p[i++] = ((code >> bit) & 1L) == 1L ? ONE_SPACE : ZERO_SPACE;
        }
        p[i] = BIT_MARK;
        return p;
    }
}
