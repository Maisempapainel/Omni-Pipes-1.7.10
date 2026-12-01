package com.zenyatus.tuborapido;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import java.util.List;

public class WailaTuboProvider implements IWailaDataProvider {

    public static void callbackRegister(IWailaRegistrar registrar) {
        registrar.registerBodyProvider(new WailaTuboProvider(), TileEntityTuboUniversal.class);
        registrar.registerNBTProvider(new WailaTuboProvider(), TileEntityTuboUniversal.class);
    }

    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        TileEntity te = accessor.getTileEntity();
        if (te instanceof TileEntityTuboUniversal) {
            NBTTagCompound nbt = accessor.getNBTData();

            // ===== info do BOCAL olhado =====
            int subHit = accessor.getPosition().subHit;
            if (subHit >= 0 && subHit < 6) {
                int[] masks = nbt.getIntArray("canaisMask");
                if (masks != null && masks.length == 6) {
                    currenttip.add(Lingua.t("Canal: ", "Channel: ")
                            + TileEntityTuboUniversal.nomesCanais(masks[subHit]));
                }
                int[] prio = nbt.getIntArray("prio");
                if (prio != null && prio.length == 6 && prio[subHit] > 0) {
                    currenttip.add(EnumChatFormatting.AQUA + Lingua.t("Prioridade: ", "Priority: ") + prio[subHit]);
                }
                int[] ret = nbt.getIntArray("retencao");
                if (ret != null && ret.length == 6 && ret[subHit] > 0) {
                    currenttip.add(EnumChatFormatting.GREEN + Lingua.t("Reserva: ", "Keep: ")
                            + ret[subHit] + Lingua.t("/slot (maquinas)", "/slot (machines)"));
                }
                byte[] trav = nbt.getByteArray("ladoDesativado");
                if (trav != null && trav.length == 6 && trav[subHit] == 1) {
                    currenttip.add(EnumChatFormatting.RED + Lingua.t("Lado desligado (Omni Tool)", "Side disabled (Omni Tool)"));
                }
            }

            // ===== universal: energia =====
            boolean energiaLigada = nbt.getBoolean("energiaLigada");
            if (energiaLigada) {
                long rf = nbt.getLong("rfT");
                long eu = nbt.getLong("euT");
                long j = nbt.getLong("jT");
                boolean algo = false;
                if (rf > 0) {
                    currenttip.add(EnumChatFormatting.AQUA + "RF/t: " + formatar(rf));
                    algo = true;
                }
                if (eu > 0) {
                    currenttip.add(EnumChatFormatting.AQUA + "EU/t: " + formatar(eu));
                    algo = true;
                }
                if (j > 0) {
                    currenttip.add(EnumChatFormatting.AQUA + "J/t: " + formatar(j));
                    algo = true;
                }
                if (!algo) {
                    currenttip.add(EnumChatFormatting.GRAY + Lingua.t("Energia: aguardando...", "Energy: waiting..."));
                }
            } else {
                currenttip.add(EnumChatFormatting.RED + Lingua.t("Energia: Desligado", "Energy: Off"));
            }

            // ===== fluido / gas =====
            if (nbt.hasKey("fluidName")) {
                long fluidAmount = nbt.hasKey("fluidAmountLong")
                        ? nbt.getLong("fluidAmountLong")
                        : (long) nbt.getInteger("fluidAmount");
                if (fluidAmount > 0L) {
                    currenttip.add(EnumChatFormatting.BLUE + nbt.getString("fluidName") + ": " + formatar(fluidAmount) + " mB/t");
                }
            }
            long gas = nbt.getLong("gasT");
            if (gas > 0) {
                currenttip.add(EnumChatFormatting.YELLOW + Lingua.t("Gas", "Gas") + ": " + formatar(gas) + "/t");
            }

            // ===== v46: calor (Mekanism) =====
            long calor = nbt.getLong("calorT");
            if (calor > 0) {
                currenttip.add(EnumChatFormatting.RED + Lingua.t("Calor", "Heat") + ": " + formatar(calor) + "/t");
            }

            // ===== tunel (v19: nome + dono; privado por jogador) =====
            String tunnelNome = nbt.getString("tunnelNome");
            if (tunnelNome != null && !tunnelNome.isEmpty()) {
                String dono = nbt.getString("tunnelDonoNome");
                String sufixo = (dono == null || dono.isEmpty())
                        ? EnumChatFormatting.GRAY + Lingua.t(" (publico)", " (public)")
                        : EnumChatFormatting.GRAY + " (" + dono + ")";
                currenttip.add(EnumChatFormatting.GOLD + Lingua.t("Tunel", "Tunnel") + ": "
                        + EnumChatFormatting.YELLOW + tunnelNome + sufixo);
            }
        }
        return currenttip;
    }

    private static String formatar(long v) {
        if (v >= 1000000000000000L) return String.format("%.1fP", v / 1000000000000000.0);
        if (v >= 1000000000000L) return String.format("%.2fT", v / 1000000000000.0);
        if (v >= 1000000000L) return String.format("%.2fG", v / 1000000000.0);
        if (v >= 1000000L) return String.format("%.1fM", v / 1000000.0);
        if (v >= 10000L) return String.format("%.1fK", v / 1000.0);
        return String.valueOf(v);
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y, int z) {
        if (te instanceof TileEntityTuboUniversal) {
            TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;

            tag.setBoolean("energiaLigada", tubo.isEnergiaLigada());
            tag.setLong("rfT", tubo.rfTransferidoTick);
            tag.setLong("euT", tubo.euTransferidoTick);
            tag.setLong("jT", tubo.jTransferidoTick);
            tag.setLong("gasT", tubo.gasTransferidoTick);
            tag.setLong("calorT", (long) tubo.calorTransferidoTick);
            tag.setIntArray("canaisMask", tubo.canais);
            tag.setIntArray("prio", tubo.prioridade);
            tag.setIntArray("retencao", tubo.retencao);
            tag.setString("tunnelNome", tubo.tunnelNome == null ? "" : tubo.tunnelNome);
            tag.setString("tunnelDonoNome", tubo.tunnelDonoNome == null ? "" : tubo.tunnelDonoNome);

            byte[] travado = new byte[6];
            for (int i = 0; i < 6; i++) {
                travado[i] = tubo.ladoDesativado[i] ? (byte) 1 : (byte) 0;
            }
            tag.setByteArray("ladoDesativado", travado);

            if (tubo.ultimoFluido != null) {
                tag.setString("fluidName", tubo.ultimoFluido.getLocalizedName());
                tag.setInteger("fluidAmount", tubo.ultimoFluido.amount);
                tag.setLong("fluidAmountLong", tubo.fluidTransferidoTick > 0L ? tubo.fluidTransferidoTick : (long) tubo.ultimoFluido.amount);
            }
        }
        return tag;
    }

    @Override public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) { return null; }
    @Override public List<String> getWailaHead(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config) { return currenttip; }
    @Override public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config) { return currenttip; }
}