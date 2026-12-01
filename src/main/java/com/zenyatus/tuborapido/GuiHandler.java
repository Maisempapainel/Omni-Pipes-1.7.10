package com.zenyatus.tuborapido;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class GuiHandler implements IGuiHandler {

    @Override
    public Object getServerGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        // v22: MENUZINHO do tubo (IDs 20..25 = lado 0..5). O Forge exige um
        // container nao-nulo no server pra enviar o "abra a GUI" pro cliente
        // — devolvemos o dummy vazio do OmniCore e o cliente mostra o menu.
        if (ID >= TuboRapido.GUI_ID_MENU && ID < TuboRapido.GUI_ID_MENU + 6) {
            return new ContainerOmniCore();
        }
        // v21: a GUI do filtro agora sabe qual BOCAL abriu (IDs 10..15 =
        // bocal 0..5) — prioridade e reserva sao configuradas por bocal.
        if (ID >= TuboRapido.GUI_ID_FILTRO_BOCAL && ID < TuboRapido.GUI_ID_FILTRO_BOCAL + 6) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                return new ContainerFiltroTubo(player.inventory, (TileEntityTuboUniversal) te);
            }
        }
        // v15: container dummy (obrigatorio pro Forge abrir a GUI no cliente)
        if (ID == TuboRapido.GUI_ID_OMNICORE) {
            return new ContainerOmniCore();
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
        // v22: menuzinho do tubo — Filtro / Tuneis Dimensionais / Configuracoes
        if (ID >= TuboRapido.GUI_ID_MENU && ID < TuboRapido.GUI_ID_MENU + 6) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                return new GuiMenuTubo((TileEntityTuboUniversal) te, ID - TuboRapido.GUI_ID_MENU);
            }
        }
        if (ID >= TuboRapido.GUI_ID_FILTRO_BOCAL && ID < TuboRapido.GUI_ID_FILTRO_BOCAL + 6) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                return new GuiFiltroTubo(player.inventory, (TileEntityTuboUniversal) te, ID - TuboRapido.GUI_ID_FILTRO_BOCAL);
            }
        }
        if (ID == TuboRapido.GUI_ID_OMNICORE) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                return new GuiOmniCore((TileEntityTuboUniversal) te);
            }
        }
        return null;
    }
}
