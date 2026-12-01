package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;

import java.util.List;

/**
 * v20 - OMNICORE TOOL: a ferramenta de manutencao dos tubos.
 * (Renomeado de "Omni Tool" pra nao conflitar com o item de mesmo
 * nome de outros mods, tipo o OmniTools.)
 *
 *  - Clique num BOCAL: cicla ENTRADA -> ENTRADA_SAIDA -> SAIDA -> NENHUM.
 *    No NENHUM o bocal some (e fica travado: maquinas nao se reconectam
 *    sozinhas naquele lado).
 *  - Clique numa JUNCAO tubo-tubo: DESGRUDA os tubos daquele lado (os dois
 *    lados viram NENHUM). Assim da pra passar um tubo do lado do outro sem
 *    eles se conectarem.
 *  - Clique no CENTRO do tubo: restaura todas as conexoes automaticas
 *    (destrava os lados travados deste tubo).
 *
 * Textura procedural (omniCoreTool.png) gerada pelo pacote virtual.
 */
public class ItemOmniTool extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon icone;

    public ItemOmniTool() {
        setMaxStackSize(1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        this.icone = reg.registerIcon(TuboRapido.MODID + ":omniCoreTool");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return this.icone;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.AQUA + Lingua.t("Bocal: ENTRADA > E/S > SAIDA > NENHUM",
                "Nozzle: INPUT > I/O > OUTPUT > NONE"));
        tooltip.add(EnumChatFormatting.AQUA + Lingua.t("Juncao tubo-tubo: desgruda os tubos",
                "Pipe-pipe joint: detaches the pipes"));
        tooltip.add(EnumChatFormatting.AQUA + Lingua.t("Centro do tubo: restaura conexoes",
                "Pipe center: restores connections"));
    }
}
