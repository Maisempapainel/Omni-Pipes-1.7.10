package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;

/**
 * KIT VISUAL CYBERNETICO DAS HUDs DO OMNIPIPE.
 * Painel de titanio escuro, cantos tecnologicos L-bracket em ciano/ouro,
 * cards modulares, barras de sinal, badges de status e grade de soquetes.
 */
@SideOnly(Side.CLIENT)
public final class EstiloTubo {

    public static final int FUNDO        = 0xFF0E131B;
    public static final int FUNDO_TOPO   = 0xFF151E2B;
    public static final int FUNDO_CARD   = 0xFF111822;
    public static final int CASCA        = 0xFF05070A;
    public static final int ACO          = 0xFF3A4654;
    public static final int ACO_LUZ      = 0xFF637487;
    public static final int CIANO        = 0xFF2BCBF2;
    public static final int CIANO_ESC    = 0xFF167EA3;
    public static final int CIANO_BRILHO = 0xFFA8F1FF;
    public static final int OURO         = 0xFFE7B02F;
    public static final int OURO_ESC     = 0xFF8A5E12;
    public static final int VERDE_LED    = 0xFF3CE85C;
    public static final int VERMELHO_LED = 0xFFFF4632;
    public static final int TEXTO_CINZA  = 0xFFA6B4C2;
    public static final int TEXTO_ESCURO = 0xFF647382;
    public static final int EMBUTIDO_BG  = 0xFF080B10;

    private EstiloTubo() {}

    public static String nomeLado(int lado) {
        switch (lado) {
            case 0: return Lingua.t("Baixo", "Bottom");
            case 1: return Lingua.t("Cima", "Top");
            case 2: return Lingua.t("Norte", "North");
            case 3: return Lingua.t("Sul", "South");
            case 4: return Lingua.t("Oeste", "West");
            default: return Lingua.t("Leste", "East");
        }
    }

    /** Painel principal futurista com moldura dupla, iluminacao de topo e brackets nos cantos. */
    public static void painel(int x, int y, int w, int h) {
        Gui.drawRect(x - 1, y - 1, x + w + 1, y + h + 1, CASCA);
        Gui.drawRect(x, y, x + w, y + h, ACO);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, FUNDO);

        // Barra superior iluminada
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 14, FUNDO_TOPO);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 3, CIANO_ESC);
        Gui.drawRect(x + 1, y + 3, x + w - 1, y + 4, 0xFF0E536E);

        // Trilho dourado inferior
        Gui.drawRect(x + 1, y + h - 3, x + w - 1, y + h - 1, OURO_ESC);
        Gui.drawRect(x + 1, y + h - 3, x + w - 1, y + h - 2, 0xFFB5801C);

        // Chanfros laterais sutis
        Gui.drawRect(x + 1, y + 4, x + 2, y + h - 3, 0xFF283442);
        Gui.drawRect(x + w - 2, y + 4, x + w - 1, y + h - 3, 0xFF0A0E14);

        // Brackets L-tech nos 4 cantos + micro-LEDs
        cantoTech(x, y, 7, true, true, CIANO);
        cantoTech(x + w, y, 7, false, true, CIANO);
        cantoTech(x, y + h, 7, true, false, OURO);
        cantoTech(x + w, y + h, 7, false, false, OURO);
    }

    /** Desenha um L-bracket tecnologico em um canto do painel. */
    public static void cantoTech(int cx, int cy, int tam, boolean esq, boolean topo, int cor) {
        int sx = esq ? 1 : -1;
        int sy = topo ? 1 : -1;
        int xA = esq ? cx : cx - tam;
        int xB = esq ? cx + tam : cx;
        int yA = topo ? cy : cy - tam;
        int yB = topo ? cy + tam : cy;

        Gui.drawRect(xA, topo ? cy : cy - 1, xB, topo ? cy + 1 : cy, cor);
        Gui.drawRect(esq ? cx : cx - 1, yA, esq ? cx + 1 : cx, yB, cor);
        Gui.drawRect(cx + sx * 2, cy + sy * 2, cx + sx * 3 + (esq ? 0 : 0), cy + sy * 3, cor);
    }

    /** Sub-card modular com borda escura e filete de destaque na esquerda. */
    public static void card(int x, int y, int w, int h, int corDestaque) {
        Gui.drawRect(x, y, x + w, y + h, CASCA);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, FUNDO_CARD);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 2, 0xFF24303D);
        Gui.drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF0A0D12);
        Gui.drawRect(x + 1, y + 1, x + 3, y + h - 1, corDestaque);
    }

    /** Painel embutido para listas e graficos. */
    public static void embutido(int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, EMBUTIDO_BG);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF1E2936);
        Gui.drawRect(x, y + h - 1, x + w, y + h, CASCA);
        Gui.drawRect(x, y, x + 1, y + h, 0xFF17202B);
        Gui.drawRect(x + w - 1, y, x + w, y + h, CASCA);
    }

    /** Separador horizontal estilizado. */
    public static void separador(int x, int y, int w) {
        Gui.drawRect(x, y, x + w, y + 1, CASCA);
        Gui.drawRect(x, y + 1, x + w, y + 2, 0xFF24303D);
        Gui.drawRect(x, y, x + 8, y + 1, CIANO_ESC);
        Gui.drawRect(x + w - 8, y, x + w, y + 1, CIANO_ESC);
    }

    /** Badge angular de status (ex: ON/OFF, OVERALL, MODO). */
    public static void badge(FontRenderer fr, int x, int y, String texto, int corFundo, int corBorda, int corTexto) {
        int tw = fr.getStringWidth(texto);
        int w = tw + 8;
        int h = 11;
        Gui.drawRect(x, y, x + w, y + h, corBorda);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, corFundo);
        fr.drawString(texto, x + 4, y + 2, corTexto);
    }

    /** Barra de progresso segmentada tecnologica. */
    public static void barraProgresso(int x, int y, int w, int h, double fracao, int cor) {
        if (fracao < 0.0) fracao = 0.0;
        if (fracao > 1.0) fracao = 1.0;
        Gui.drawRect(x, y, x + w, y + h, CASCA);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, EMBUTIDO_BG);
        int fillW = (int) ((w - 2) * fracao);
        if (fillW > 0) {
            Gui.drawRect(x + 1, y + 1, x + 1 + fillW, y + h - 1, cor);
            Gui.drawRect(x + 1, y + 1, x + 1 + fillW, y + 2, CIANO_BRILHO);
        }
    }

    /** Grade de soquetes 18x18 estilo placa de circuito. */
    public static void grade(int x, int y, int colunas, int linhas) {
        for (int r = 0; r < linhas; r++) {
            for (int c = 0; c < colunas; c++) {
                int cx = x + c * 18;
                int cy = y + r * 18;
                Gui.drawRect(cx, cy, cx + 18, cy + 18, 0xFF171E27);
                Gui.drawRect(cx, cy, cx + 18, cy + 1, 0xFF283442);
                Gui.drawRect(cx, cy, cx + 1, cy + 18, 0xFF283442);
                Gui.drawRect(cx + 17, cy, cx + 18, cy + 18, CASCA);
                Gui.drawRect(cx, cy + 17, cx + 18, cy + 18, CASCA);
                Gui.drawRect(cx + 1, cy + 1, cx + 17, cy + 17, EMBUTIDO_BG);
                Gui.drawRect(cx + 2, cy + 2, cx + 3, cy + 3, 0xFF144354);
            }
        }
    }

    public static String nomeModo(ModoConexao modo) {
        if (modo == null) return Lingua.t("desativado", "disabled");
        switch (modo) {
            case TUBO:                  return Lingua.t("JUNCAO", "JUNCTION");
            case ENTRADA:               return Lingua.t("ENTRADA", "INPUT");
            case SAIDA:                 return Lingua.t("SAIDA", "OUTPUT");
            case ENTRADA_SAIDA:         return Lingua.t("ENTRADA/SAIDA", "IN/OUT");
            case ENTRADA_OVERALL:       return Lingua.t("ENTRADA + REDE", "INPUT + NET");
            case SAIDA_OVERALL:         return Lingua.t("SAIDA + REDE", "OUTPUT + NET");
            case ENTRADA_SAIDA_OVERALL: return Lingua.t("E/S + REDE", "I/O + NET");
            case ENTRADA_OVER:          return Lingua.t("ENTRADA", "INPUT");
            default:                    return Lingua.t("desativado", "disabled");
        }
    }
}