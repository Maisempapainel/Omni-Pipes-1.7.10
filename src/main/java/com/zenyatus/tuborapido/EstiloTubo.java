package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.Gui;

/**
 * v22 - KIT VISUAL DAS HUDs DO OMNIPIPE.
 *
 * Toda GUI do mod (menu, filtro, tuneis, configuracoes) desenha com estes
 * helpers pra ficar com a MESMA cara: painel de aco escuro, faixa ciano no
 * topo, rodape dourado, paineis embutidos mais escuros pra listas e campos.
 * E so pixel-art via drawRect — zero textura, zero lag, mesma identidade
 * visual ciano + ouro de sempre, so que mais caprichado.
 */
@SideOnly(Side.CLIENT)
public final class EstiloTubo {

    // ===== paleta (identidade OmniPipe: aco + ciano + ouro) =====
    public static final int FUNDO       = 0xFF10151C;
    public static final int FUNDO_TOPO  = 0xFF171E27;
    public static final int CASCA       = 0xFF05070A;
    public static final int ACO         = 0xFF3A424B;
    public static final int ACO_LUZ     = 0xFF5C6672;
    public static final int CIANO       = 0xFF2BCBF2;
    public static final int CIANO_ESC   = 0xFF1B8FB8;
    public static final int OURO        = 0xFFE7B02F;
    public static final int OURO_ESC    = 0xFF8A5E12;
    public static final int TEXTO_CINZA = 0xFF9AA7B4;
    public static final int TEXTO_ESCURO= 0xFF5C6672;
    public static final int EMBUTIDO_BG = 0xFF0A0D12;

    /** Nome do lado (0..5) no idioma do jogo (v23: bilingue EN/PT). */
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

    private EstiloTubo() {}

    /**
     * Painel principal: casca escura, corpo em aco, faixa ciano no topo e
     * rodape dourado — a moldura "digital" classica do mod, agora com
     * degradê sutil no topo (parece metal iluminado de cima).
     */
    public static void painel(int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, CASCA);               // casca
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + h - 1, FUNDO); // corpo
        Gui.drawRect(x + 1, y + 4, x + w - 1, y + 10, FUNDO_TOPO); // luz do topo
        // faixa ciano (com linha de transicao)
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 3, CIANO_ESC);
        Gui.drawRect(x + 1, y + 3, x + w - 1, y + 4, 0xFF0E6E8F);
        // rodape dourado
        Gui.drawRect(x + 1, y + h - 3, x + w - 1, y + h - 1, OURO_ESC);
        Gui.drawRect(x + 1, y + h - 3, x + w - 1, y + h - 2, 0xFFB07A1B);
        // hairlines laterais
        Gui.drawRect(x + 1, y + 4, x + 2, y + h - 3, 0xFF232C38);
        Gui.drawRect(x + w - 2, y + 4, x + w - 1, y + h - 3, 0xFF141A21);
    }

    /** Painel embutido (listas, areas de texto): mais escuro, bisel pra dentro. */
    public static void embutido(int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, EMBUTIDO_BG);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF232C38);
        Gui.drawRect(x, y + h - 1, x + w, y + h, CASCA);
        Gui.drawRect(x, y, x + 1, y + h, 0xFF1A222B);
        Gui.drawRect(x + w - 1, y, x + w, y + h, CASCA);
    }

    /** Separador horizontal (sombra embaixo, luz em cima). */
    public static void separador(int x, int y, int w) {
        Gui.drawRect(x, y, x + w, y + 1, CASCA);
        Gui.drawRect(x, y + 1, x + w, y + 2, 0xFF2A323B);
    }

    /**
     * Grade de "soquetes" 18x18 estilo placa de circuito (slots de itens).
     * Cada celula tem bisel e um pino ciano-escuro no canto — parece conector.
     */
    public static void grade(int x, int y, int colunas, int linhas) {
        for (int r = 0; r < linhas; r++) {
            for (int c = 0; c < colunas; c++) {
                int cx = x + c * 18;
                int cy = y + r * 18;
                Gui.drawRect(cx, cy, cx + 18, cy + 18, 0xFF171C24);
                Gui.drawRect(cx, cy, cx + 18, cy + 1, 0xFF232C38);
                Gui.drawRect(cx, cy, cx + 1, cy + 18, 0xFF232C38);
                Gui.drawRect(cx + 17, cy, cx + 18, cy + 18, CASCA);
                Gui.drawRect(cx, cy + 17, cx + 18, cy + 18, CASCA);
                Gui.drawRect(cx + 1, cy + 1, cx + 17, cy + 17, EMBUTIDO_BG);
                Gui.drawRect(cx + 2, cy + 2, cx + 3, cy + 3, 0xFF12333F); // pino
            }
        }
    }

    /** Nome bonito do modo de conexao (pro cabeçalho das HUDs, bilingue v23). */
    public static String nomeModo(ModoConexao modo) {
        if (modo == null) return Lingua.t("desativado", "disabled");
        switch (modo) {
            case TUBO: return Lingua.t("JUNCAO", "JUNCTION");
            case ENTRADA: return Lingua.t("ENTRADA", "INPUT");
            case SAIDA: return Lingua.t("SAIDA", "OUTPUT");
            case ENTRADA_SAIDA: return Lingua.t("ENTRADA/SAIDA", "IN/OUT");
            case ENTRADA_OVERALL: return Lingua.t("ENTRADA + REDE", "INPUT + NET");
            case SAIDA_OVERALL: return Lingua.t("SAIDA + REDE", "OUTPUT + NET");
            case ENTRADA_SAIDA_OVERALL: return Lingua.t("E/S + REDE", "I/O + NET");
            case ENTRADA_OVER:         return Lingua.t("ENTRADA + REDE + OVER", "INPUT + NET + OVER");
            default: return Lingua.t("desativado", "disabled");
        }
    }
}
