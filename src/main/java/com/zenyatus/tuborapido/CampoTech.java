package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;

/**
 * v22 - CAMPO DE TEXTO "TECH" DO OMNIPIPE.
 *
 * A caixinha branca padrao do Minecraft (GuiTextField) era o unico ponto
 * "vanilla" feio nas HUDs escuras do mod. Este aqui desenha o campo no
 * mesmo estilo dos paineis: fundo quase preto, borda de aco que ACENDE em
 * ciano quando o campo ta focado, cursor piscando no fim do texto.
 *
 * Toda a logica de digitar/clicar/limitar continua do vanilla (textboxKeyTyped,
 * mouseClicked, setMaxStringLength...) — so o visual mudou.
 */
@SideOnly(Side.CLIENT)
public class CampoTech extends GuiTextField {

    private final FontRenderer fonte;
    private final int px, py, pw, ph; // copia das coords (as da super sao private)
    private int ticks = 0;

    public CampoTech(FontRenderer fr, int x, int y, int w, int h) {
        super(fr, x, y, w, h);
        this.fonte = fr;
        this.px = x;
        this.py = y;
        this.pw = w;
        this.ph = h;
    }

    @Override
    public void updateCursorCounter() {
        super.updateCursorCounter();
        this.ticks++;
    }

    @Override
    public void drawTextBox() {
        boolean focado = this.isFocused();

        // casca escura de fora
        Gui.drawRect(this.px - 1, this.py - 1,
                this.px + this.pw + 1, this.py + this.ph + 1, EstiloTubo.CASCA);
        // fundo do campo
        Gui.drawRect(this.px, this.py,
                this.px + this.pw, this.py + this.ph, focado ? 0xFF0E141B : 0xFF0A0F14);
        // borda: topo/esquerda acendem ciano quando focado; base/direita ficam escuras
        int cor = focado ? EstiloTubo.CIANO : EstiloTubo.ACO;
        Gui.drawRect(this.px - 1, this.py - 1, this.px + this.pw + 1, this.py, cor);
        Gui.drawRect(this.px - 1, this.py - 1, this.px, this.py + this.ph + 1, cor);
        Gui.drawRect(this.px - 1, this.py + this.ph, this.px + this.pw + 1, this.py + this.ph + 1, 0xFF232C38);
        Gui.drawRect(this.px + this.pw, this.py - 1, this.px + this.pw + 1, this.py + this.ph + 1, 0xFF232C38);

        // texto + cursor piscando no fim
        String txt = this.getText();
        if (focado && (this.ticks / 6) % 2 == 0) {
            txt = txt + "_";
        }
        String mostrar = this.fonte.trimStringToWidth(txt, this.pw - 6);
        this.fonte.drawString(mostrar, this.px + 3, this.py + (this.ph - 8) / 2,
                focado ? 0xFFFFFF : EstiloTubo.TEXTO_CINZA);
    }
}
