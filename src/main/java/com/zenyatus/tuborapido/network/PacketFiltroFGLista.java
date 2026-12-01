package com.zenyatus.tuborapido.network;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;
import com.zenyatus.tuborapido.TuboRapido;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;

/**
 * v19/v21 - ESTADO DO FILTRO DE LIQUIDOS/GASES (servidor -> cliente).
 *
 * v21: whitelist e blacklist agora sao LISTAS SEPARADAS (igual o filtro de
 * itens). O pacote envia as DUAS listas de cada tipo + o modo (qual delas a
 * GUI esta mostrando). Assim, marcar Biogas na whitelist e mudar pra
 * blacklist mostra a lista da blacklist (vazia) — e marcar Biogas na
 * blacklist o tira da whitelist automaticamente (nunca fica nas duas).
 */
public class PacketFiltroFGLista implements IMessage {

    // ===== cache client-side lido pela GUI =====
    /** Todos os fluidos registrados no jogo. */
    public static volatile String[] fluidos = new String[0];
    /** Fluidos na WHITELIST do tubo. */
    public static volatile String[] fluidosFiltroW = new String[0];
    /** Fluidos na BLACKLIST do tubo. */
    public static volatile String[] fluidosFiltroB = new String[0];
    /** Modo atual do filtro de fluidos (true = whitelist). */
    public static volatile boolean fluidosWhite = true;

    public static volatile String[] gases = new String[0];
    public static volatile String[] gasesFiltroW = new String[0];
    public static volatile String[] gasesFiltroB = new String[0];
    public static volatile boolean gasesWhite = true;

    private String[] fTodos, fFiltroW, fFiltroB, gTodos, gFiltroW, gFiltroB;
    private boolean fWhite, gWhite;

    public PacketFiltroFGLista() {
        this.fTodos = new String[0];
        this.fFiltroW = new String[0];
        this.fFiltroB = new String[0];
        this.gTodos = new String[0];
        this.gFiltroW = new String[0];
        this.gFiltroB = new String[0];
    }

    public PacketFiltroFGLista(String[] fTodos, String[] fFiltroW, String[] fFiltroB, boolean fWhite,
            String[] gTodos, String[] gFiltroW, String[] gFiltroB, boolean gWhite) {
        this.fTodos = fTodos != null ? fTodos : new String[0];
        this.fFiltroW = fFiltroW != null ? fFiltroW : new String[0];
        this.fFiltroB = fFiltroB != null ? fFiltroB : new String[0];
        this.fWhite = fWhite;
        this.gTodos = gTodos != null ? gTodos : new String[0];
        this.gFiltroW = gFiltroW != null ? gFiltroW : new String[0];
        this.gFiltroB = gFiltroB != null ? gFiltroB : new String[0];
        this.gWhite = gWhite;
    }

    /** Monta o pacote a partir do tubo + registros globais e envia ao jogador. */
    public static void enviarPara(EntityPlayerMP player, com.zenyatus.tuborapido.TileEntityTuboUniversal tubo) {
        // ===== fluidos de todos os mods (Forge FluidRegistry) =====
        Map<String, Fluid> ordenados = new TreeMap<String, Fluid>(FluidRegistry.getRegisteredFluids());
        String[] fTodos = new String[ordenados.size()];
        int i = 0;
        for (String chave : ordenados.keySet()) {
            fTodos[i++] = chave;
        }

        // ===== gases do Mekanism (via reflection) =====
        String[] gTodos = TileEntityTuboUniversal.listarNomesGases();

        String[] fW = tubo.filtroFluidosWhite.toArray(new String[0]);
        String[] fB = tubo.filtroFluidosBlack.toArray(new String[0]);
        String[] gW = tubo.filtroGasesWhite.toArray(new String[0]);
        String[] gB = tubo.filtroGasesBlack.toArray(new String[0]);

        TuboRapido.network.sendTo(new PacketFiltroFGLista(
                fTodos, fW, fB, tubo.filtroFluidosWhitelist,
                gTodos, gW, gB, tubo.filtroGasesWhitelist), player);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.fTodos = lerArray(buf);
        this.fFiltroW = lerArray(buf);
        this.fFiltroB = lerArray(buf);
        this.fWhite = buf.readBoolean();
        this.gTodos = lerArray(buf);
        this.gFiltroW = lerArray(buf);
        this.gFiltroB = lerArray(buf);
        this.gWhite = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        escreverArray(buf, this.fTodos);
        escreverArray(buf, this.fFiltroW);
        escreverArray(buf, this.fFiltroB);
        buf.writeBoolean(this.fWhite);
        escreverArray(buf, this.gTodos);
        escreverArray(buf, this.gFiltroW);
        escreverArray(buf, this.gFiltroB);
        buf.writeBoolean(this.gWhite);
    }

    private static void escreverArray(ByteBuf buf, String[] arr) {
        buf.writeInt(arr.length);
        for (int i = 0; i < arr.length; i++) {
            PacketTunnel.escreverString(buf, arr[i]);
        }
    }

    private static String[] lerArray(ByteBuf buf) {
        int n = buf.readInt();
        if (n < 0) n = 0;
        if (n > 4096) n = 4096; // sanidade
        String[] arr = new String[n];
        for (int i = 0; i < n; i++) {
            arr[i] = PacketTunnel.lerString(buf);
        }
        return arr;
    }

    public static class Handler implements IMessageHandler<PacketFiltroFGLista, IMessage> {
        @Override
        public IMessage onMessage(PacketFiltroFGLista message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                fluidos = message.fTodos;
                fluidosFiltroW = message.fFiltroW;
                fluidosFiltroB = message.fFiltroB;
                fluidosWhite = message.fWhite;
                gases = message.gTodos;
                gasesFiltroW = message.gFiltroW;
                gasesFiltroB = message.gFiltroB;
                gasesWhite = message.gWhite;
            }
            return null;
        }
    }

    // ============================================================
    // Helpers de exibicao (client-side)
    // ============================================================

    /** Nome bonito de um fluido (localizado; cai pro id se nao achar). */
    @SideOnly(Side.CLIENT)
    public static String nomeBonitoFluido(String chave) {
        try {
            Fluid f = FluidRegistry.getFluid(chave);
            if (f == null) return chave;
            FluidStack fs = new FluidStack(f, 1);
            String loc = fs.getLocalizedName();
            return (loc == null || loc.isEmpty()) ? chave : loc;
        } catch (Throwable t) {
            return chave;
        }
    }

    private static Method metodoGetGas = null;
    private static Method metodoGetNomeGas = null;
    private static boolean gasClientResolvido = false;

    /** Nome bonito de um gas do Mekanism (via reflection no client). */
    @SideOnly(Side.CLIENT)
    public static String nomeBonitoGas(String chave) {
        try {
            if (!gasClientResolvido) {
                gasClientResolvido = true;
                try {
                    Class<?> classeReg = Class.forName("mekanism.api.gas.GasRegistry");
                    metodoGetGas = classeReg.getMethod("getGas", String.class);
                    Class<?> classeGas = Class.forName("mekanism.api.gas.Gas");
                    metodoGetNomeGas = classeGas.getMethod("getLocalizedName");
                } catch (Throwable t) {
                    metodoGetGas = null;
                }
            }
            if (metodoGetGas == null || metodoGetNomeGas == null) return chave;
            Object gas = metodoGetGas.invoke(null, chave);
            if (gas == null) return chave;
            Object nome = metodoGetNomeGas.invoke(gas);
            return (nome instanceof String && !((String) nome).isEmpty()) ? (String) nome : chave;
        } catch (Throwable t) {
            return chave;
        }
    }
}
