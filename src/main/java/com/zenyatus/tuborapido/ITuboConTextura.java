package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.util.IIcon;

public interface ITuboConTextura {

    @SideOnly(Side.CLIENT)
    IIcon getTexturaCorpo();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaCorpoAtivo();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaNucleo();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaNucleoAtivo();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaAnel();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaAnelOverall();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntrada();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaSaida();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaSaida();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaOverall();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaSaidaOverall();

    @SideOnly(Side.CLIENT)
    IIcon getTexturaEntradaSaidaOverall();
}