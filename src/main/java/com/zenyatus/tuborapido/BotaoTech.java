package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;

/**
 * BOTAO CYBERNETICO DO OMNIPIPE.
 * Estilos: padrao (aco + ciano), ciano(), ouro(), perigo(), verde(), vermelho().
 */
@SideOnly(Side.CLIENT)
public class BotaoTech extends GuiButton {

    public boolean ouro = false;
    public boolean perigo = false;
    public boolean verde = false;
    public boolean vermelho = false;
    public boolean ciano = false;

    private static final int[][] CORPO_VERDE = {
        {0xFF142A1C, 0xFF112418, 0xFF0E1F14, 0xFF0C1A11},
        {0xFF235935, 0xFF1C4A2C, 0xFF163D24, 0xFF11311C},
        {0xFF317A49, 0xFF27663C, 0xFF1F5431, 0xFF174226}
    };
    private static final int[][] CORPO_VERMELHO = {
        {0xFF2D1715, 0xFF271412, 0xFF21110F, 0xFF1C0E0D},
        {0xFF6B352E, 0xFF592B25, 0xFF49231E, 0xFF3B1B18},
        {0xFF87443B, 0xFF703730, 0xFF5C2D27, 0xFF47221E}
    };
    private static final int[][] CORPO_CIANO = {
        {0xFF10242E, 0xFF0E1F28, 0xFF0C1A22, 0xFF0A161D},
        {0xFF164359, 0xFF12384A, 0xFF0F2E3D, 0xFF0C2532},
        {0xFF1E5B78, 0xFF184C65, 0xFF143F54, 0xFF0F3244}
    };

    public BotaoTech(int id, int x, int y, int w, int h, String label) {
        super(id, x, y, w, h, label);
    }

    public BotaoTech ouro() {
        this.ouro = true;
        return this;
    }

    public BotaoTech perigo() {
        this.perigo = true;
        return this;
    }

    public BotaoTech verde() {
        this.verde = true;
        return this;
    }

    public BotaoTech vermelho() {
        this.vermelho = true;
        return this;
    }

    public BotaoTech ciano() {
        this.ciano = true;
        return this;
    }

    @Override
    public void drawButton(Minecraft mc, int mx, int my) {
        if (!this.visible) return;

        boolean hover = this.enabled
                && mx >= this.xPosition && my >= this.yPosition
                && mx < this.xPosition + this.width && my < this.yPosition + this.height;

        boolean colorido = this.verde || this.vermelho || this.ciano;

        int destaque = this.perigo ? EstiloTubo.VERMELHO_LED : (this.ouro ? EstiloTubo.OURO : EstiloTubo.CIANO);
        int borda = this.ouro ? 0xFF9C6D18 : (this.perigo ? 0xFF8C3126 : 0xFF3B4B5C);
        int fundo = this.enabled ? (hover ? 0xFF1B2B3A : 0xFF111924) : 0xFF0B0F15;

        int[] corpo = null;
        int luzTopo = 0, bordaEsq = 0, led = 0, corTextoNormal = 0, baseEscura = 0xFF090C11;
        if (this.verde) {
            corpo = CORPO_VERDE[this.enabled ? (hover ? 2 : 1) : 0];
            luzTopo = this.enabled ? (hover ? 0xFF8CE8AA : 0xFF459E65) : 0xFF233F2E;
            bordaEsq = 0xFF2D7547;
            led = this.enabled ? 0xFF5CF082 : 0xFF294F35;
            corTextoNormal = 0xFFD4F5DF;
            baseEscura = 0xFF0B1F13;
        } else if (this.vermelho) {
            corpo = CORPO_VERMELHO[this.enabled ? (hover ? 2 : 1) : 0];
            luzTopo = this.enabled ? (hover ? 0xFFE5998D : 0xFFB0685F) : 0xFF452722;
            bordaEsq = 0xFF823B32;
            led = this.enabled ? 0xFFFF7A6B : 0xFF522D28;
            corTextoNormal = 0xFFF7D5CF;
            baseEscura = 0xFF260E0B;
        } else if (this.ciano) {
            corpo = CORPO_CIANO[this.enabled ? (hover ? 2 : 1) : 0];
            luzTopo = this.enabled ? (hover ? 0xFF9CE9FF : 0xFF2BCBF2) : 0xFF1D4352;
            bordaEsq = 0xFF1B8FB8;
            led = this.enabled ? 0xFF7BEBFF : 0xFF1F5469;
            corTextoNormal = 0xFFD8F7FF;
            baseEscura = 0xFF071720;
        }

        // Casca externa
        Gui.drawRect(this.xPosition, this.yPosition,
                this.xPosition + this.width, this.yPosition + this.height, EstiloTubo.CASCA);

        if (corpo != null) {
            int faixa = Math.max(1, this.height / 4);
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
            if (this.enabled) {
                Gui.drawRect(this.xPosition + 1, this.yPosition + 1,
                        this.xPosition + this.width - 2, this.yPosition + 2, hover ? 0xFF273F54 : 0xFF192431);
            }
        }

        // Bisel + filete de luz no hover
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

        // Barra LED lateral esquerda + cantinho luminoso no hover
        if (this.enabled) {
            int ledCor = colorido ? led : destaque;
            Gui.drawRect(this.xPosition + 2, this.yPosition + 3,
                    this.xPosition + 3, this.yPosition + this.height - 3, hover ? 0xFFFFFFFF : ledCor);
            if (hover) {
                Gui.drawRect(this.xPosition + this.width - 4, this.yPosition + 2,
                        this.xPosition + this.width - 2, this.yPosition + 3, ledCor);
            }
        }

        FontRenderer fr = mc.fontRenderer;
        String txt = this.displayString;
        if (fr.getStringWidth(txt) > this.width - 8) {
            txt = fr.trimStringToWidth(txt, this.width - 8);
        }
        int corTexto;
        if (!this.enabled) {
            corTexto = 0xFF5C6672;
        } else if (hover) {
            corTexto = 0xFFFFFFFF;
        } else if (colorido) {
            corTexto = corTextoNormal;
        } else if (this.ouro) {
            corTexto = EstiloTubo.OURO;
        } else if (this.perigo) {
            corTexto = 0xFFE36454;
        } else {
            corTexto = 0xFFCBE3ED;
        }
        this.drawCenteredString(fr, txt,
                this.xPosition + this.width / 2,
                this.yPosition + (this.height - 8) / 2, corTexto);
    }
}