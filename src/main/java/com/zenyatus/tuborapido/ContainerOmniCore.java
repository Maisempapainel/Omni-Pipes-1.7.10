package com.zenyatus.tuborapido;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

/** v15 - Container vazio (o Forge exige um server element pra abrir GUIs). */
public class ContainerOmniCore extends Container {

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return null;
    }
}
