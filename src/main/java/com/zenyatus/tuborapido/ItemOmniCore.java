package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * v15 - OmniCore Terminal: clique com ele em QUALQUER tubo da rede e veja
 * o painel de controle ao vivo (throughput, grafico 60s, tuneis, toggles).
 */
public class ItemOmniCore extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon icone;

    public ItemOmniCore() {
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        return stack;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            if (world.getBlock(x, y, z) == TuboRapido.blocoTuboUniversal) {
                player.openGui(TuboRapido.instance, TuboRapido.GUI_ID_OMNICORE, world, x, y, z);
                return true;
            }
        }
        return !world.isRemote ? false : (world.getBlock(x, y, z) == TuboRapido.blocoTuboUniversal);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        this.icone = reg.registerIcon(TuboRapido.MODID + ":omniCore");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return this.icone;
    }
}
