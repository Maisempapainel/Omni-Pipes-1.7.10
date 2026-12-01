package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;

/**
 * v23 - BOTAO "TECH" DO OMNIPIPE.
 *
 * O botao cinza padrao do Minecraft destoava das HUDs escuras do mod. Este
 * aqui desenha no mesmo estilo dos paineis: aco escuro, topo iluminado,
 * hover ciano brilhante, texto claro. Tem 5 sabores:
 *
 *  - normal  : bordas de aco, hover ciano (abas, voltar, fechar...)
 *  - ouro()  : detalhes dourados (acao principal, tipo DEFINIR)
 *  - perigo(): detalhes vermelhos (acao destrutiva, tipo REMOVER)
 *  - verde() : CORPO em degradê verde suave (botao WHITELIST)
 *  - vermelho(): CORPO em degradê vermelho suave (botao BLACKLIST)
 *
 * Os degradês verde/vermelho (pedido do Cassi) sao propositalmente escuros
 * e dessaturados — nada de neon: o corpo desce em 4 faixas que escurecem,
 * o hover ACENDE de leve e o resto do bevel/led continua igualzinho ao
 * estilo das HUDs, so que tingido.
 *
 * Clique, som e desabilitado continuam 100% do vanilla (mousePressed do
 * GuiButton nao e mexido).
 */
@SideOnly(Side.CLIENT)
public class BotaoTech extends GuiButton {

    public boolean ouro = false;
    public boolean perigo = false;
    public boolean verde = false;
    public boolean vermelho = false;

    // ===== corpos em degradê de 4 faixas (topo -> base) =====
    // [0] desligado, [1] normal, [2] hover
    private static final int[][] CORPO_VERDE = {
        {0xFF16301F, 0xFF132A1C, 0xFF102418, 0xFF0D1E14},
        {0xFF2C6B40, 0xFF235734, 0xFF1C482B, 0xFF153A23},
        {0xFF3A8A50, 0xFF2E7343, 0xFF255F37, 0xFF1B4A2A}
    };
    private static final int[][] CORPO_VERMELHO = {
        {0xFF331B18, 0xFF2C1815, 0xFF261512, 0xFF201110},
        {0xFF7A4038, 0xFF66332C, 0xFF532A25, 0xFF412220},
        {0xFF96504A, 0xFF7C4038, 0xFF63332C, 0xFF4A2622}
    };

    public BotaoTech(int id, int x, int y, int w, int h, String label) {
        super(id, x, y, w, h, label);
    }

    /** Marca o botao como acao principal (detalhes dourados). */
    public BotaoTech ouro() {
        this.ouro = true;
        return this;
    }

    /** Marca o botao como acao destrutiva (detalhes vermelhos). */
    public BotaoTech perigo() {
        this.perigo = true;
        return this;
    }

    /** Marca o botao como WHITELIST (corpo verde em degradê suave). */
    public BotaoTech verde() {
        this.verde = true;
        return this;
    }

    /** Marca o botao como BLACKLIST (corpo vermelho em degradê suave). */
    public BotaoTech vermelho() {
        this.vermelho = true;
        return this;
    }

    @Override
    public void drawButton(Minecraft mc, int mx, int my) {
        if (!this.visible) return;

        boolean hover = this.enabled
                && mx >= this.xPosition && my >= this.yPosition
                && mx < this.xPosition + this.width && my < this.yPosition + this.height;

        boolean colorido = this.verde || this.vermelho;

        int destaque = this.perigo ? 0xFFFF4632 : (this.ouro ? EstiloTubo.OURO : EstiloTubo.CIANO);
        int borda = this.ouro ? 0xFF8A5E12 : (this.perigo ? 0xFF7A2A20 : 0xFF3E4B59);
        int fundo = this.enabled ? (hover ? 0xFF1C2A36 : 0xFF121924) : 0xFF0D1117;

        // paleta do sabor colorido
        int[] corpo = null;
        int luzTopo = 0, bordaEsq = 0, led = 0, corTextoNormal = 0, baseEscura = 0xFF0A0D12;
        if (this.verde) {
            corpo = CORPO_VERDE[this.enabled ? (hover ? 2 : 1) : 0];
            luzTopo = this.enabled ? (hover ? 0xFF8FE0A8 : 0xFF4FA971) : 0xFF274433;
            bordaEsq = 0xFF2F7A4A;
            led = this.enabled ? 0xFF7DE69A : 0xFF2C5638;
            corTextoNormal = 0xFFCDEED9;
            baseEscura = 0xFF0C2114;
        } else if (this.vermelho) {
            corpo = CORPO_VERMELHO[this.enabled ? (hover ? 2 : 1) : 0];
            luzTopo = this.enabled ? (hover ? 0xFFE5A093 : 0xFFB5736A) : 0xFF4A2B26;
            bordaEsq = 0xFF8A4238;
            led = this.enabled ? 0xFFFF9082 : 0xFF5A332C;
            corTextoNormal = 0xFFF4D3CD;
            baseEscura = 0xFF2A100D;
        }

        // casca + corpo (colorido: 4 faixas = degradê; normal: chapado)
        Gui.drawRect(this.xPosition, this.yPosition,
                this.xPosition + this.width, this.yPosition + this.height, EstiloTubo.CASCA);
        if (corpo != null) {
            int faixa = this.height / 4;
            if (faixa < 1) faixa = 1;
            int yy = this.yPosition;
            for (int i = 0; i < 4; i++) {
                int ate = (i == 3) ? this.yPosition + this.height - 1 : yy + faixa;
                if (ate <= yy) ate = yy + 1;
                Gui.drawRect(this.xPosition, yy, this.xPosition + this.width - 1, ate, corpo[i]);
                yy = ate;
            }
        } else {
            Gui.drawRect(this.xPosition, this.yPosition,
                    this.xPosition + this.width - 1, this.yPosition + this.height - 1, fundo);
        }

        // bisel: topo claro (acende no hover), base/linha direita escuras
        int corTopo = colorido ? luzTopo : (hover ? destaque : borda);
        int corEsq = colorido ? bordaEsq : borda;
        Gui.drawRect(this.xPosition, this.yPosition,
                this.xPosition + this.width - 1, this.yPosition + 1, corTopo);
        Gui.drawRect(this.xPosition, this.yPosition + this.height - 2,
                this.xPosition + this.width - 1, this.yPosition + this.height - 1, baseEscura);
        Gui.drawRect(this.xPosition, this.yPosition,
                this.xPosition + 1, this.yPosition + this.height - 1, corEsq);
        Gui.drawRect(this.xPosition + this.width - 2, this.yPosition,
                this.xPosition + this.width - 1, this.yPosition + this.height - 1, baseEscura);

        // pinguinho de luz no canto (parece led de status)
        if (this.enabled) {
            Gui.drawRect(this.xPosition + 2, this.yPosition + 2,
                    this.xPosition + 3, this.yPosition + 3, colorido ? led : destaque);
        }

        FontRenderer fr = mc.fontRenderer;
        String txt = this.displayString;
        if (fr.getStringWidth(txt) > this.width - 6) {
            txt = fr.trimStringToWidth(txt, this.width - 6);
        }
        int corTexto;
        if (!this.enabled) {
            corTexto = 0xFF5C6672;
        } else if (hover) {
            corTexto = 0xFFFFFF;
        } else if (this.verde) {
            corTexto = corTextoNormal;
        } else if (this.vermelho) {
            corTexto = corTextoNormal;
        } else if (this.ouro) {
            corTexto = EstiloTubo.OURO;
        } else if (this.perigo) {
            corTexto = 0xFFB33B31;
        } else {
            corTexto = 0xFFBFD9E4;
        }
        this.drawCenteredString(fr, txt,
                this.xPosition + this.width / 2,
                this.yPosition + (this.height - 8) / 2, corTexto);
    }
}
