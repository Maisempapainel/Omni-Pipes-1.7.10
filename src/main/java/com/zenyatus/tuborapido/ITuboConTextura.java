package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.util.IIcon;

public interface ITuboConTextura {

    @SideOnly(Side.CLIENT)
    IIcon getTexturaCorpo();

    /**
     * v19: corpo ATIVO - usado quando ha qualquer coisa fluindo.
     * O azul fica um pouco mais escuro e o bloco inteiro brilha no escuro
     * (brilho via getMixedBrightnessForBlock). Substitui as 16 variantes
     * animadas de FX (que custavam FPS re-renderizando o chunk a cada 6t).
     */
    @SideOnly(Side.CLIENT)
    IIcon getTexturaCorpoAtivo();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntrada();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaSaida();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaSaida();

    // ===== v8: bocais do modo OVERALL =====
    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaOverall();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaSaidaOverall();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaSaidaOverall();
}
