package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;

/**
 * CAMPO DE TEXTO CYBERNETICO DO OMNIPIPE.
 * Fundo escuro recuado com cantoneira ciano quando focado e cursor piscante.
 */
@SideOnly(Side.CLIENT)
public class CampoTech extends GuiTextField {

    private final FontRenderer fonte;
    private final int px, py, pw, ph;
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

        Gui.drawRect(this.px - 1, this.py - 1,
                this.px + this.pw + 1, this.py + this.ph + 1, EstiloTubo.CASCA);
        Gui.drawRect(this.px, this.py,
                this.px + this.pw, this.py + this.ph, focado ? 0xFF0D1620 : 0xFF080C12);

        int cor = focado ? EstiloTubo.CIANO : EstiloTubo.ACO;
        Gui.drawRect(this.px - 1, this.py - 1, this.px + this.pw + 1, this.py, cor);
        Gui.drawRect(this.px - 1, this.py - 1, this.px, this.py + this.ph + 1, cor);
        Gui.drawRect(this.px - 1, this.py + this.ph, this.px + this.pw + 1, this.py + this.ph + 1,
                focado ? 0xFF144B63 : 0xFF212B36);
        Gui.drawRect(this.px + this.pw, this.py - 1, this.px + this.pw + 1, this.py + this.ph + 1,
                focado ? 0xFF144B63 : 0xFF212B36);

        if (focado) {
            Gui.drawRect(this.px + 1, this.py + 2, this.px + 2, this.py + this.ph - 2, EstiloTubo.CIANO);
        }

        String txt = this.getText();
        if (focado && (this.ticks / 6) % 2 == 0) {
            txt = txt + "_";
        }
        String mostrar = this.fonte.trimStringToWidth(txt, this.pw - 8);
        this.fonte.drawString(mostrar, this.px + 4, this.py + (this.ph - 8) / 2,
                focado ? 0xFFFFFF : EstiloTubo.TEXTO_CINZA);
    }
}