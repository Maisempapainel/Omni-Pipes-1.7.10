package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * v19 - OmniCore: resposta com as estatisticas ao vivo da rede.
 * O ID numerico do tunel virou NOME (String, pode ter letras).
 */
public class PacketStatsResposta implements IMessage {

    // cache client-side lido pela GUI
    public static volatile long lastItens = 0;
    public static volatile long lastFluido = 0;
    public static volatile long lastRF = 0;
    public static volatile long lastEU = 0;
    public static volatile long lastJ = 0;
    public static volatile long lastGas = 0;
    /** v46: calor do Mekanism movido no ultimo tick. */
    public static volatile long lastCalor = 0;
    public static volatile int lastNumTubos = 0;
    public static volatile boolean lastTrItens = true;
    public static volatile boolean lastTrFluidos = true;
    public static volatile boolean lastEnergia = true;
    public static volatile String lastTunnelNome = "";

    private long itens, fluido, rf, eu, j, gas, calor;
    private int numTubos;
    private boolean trItens, trFluidos, energia;
    private String tunnelNome;

    public PacketStatsResposta() {
        this.tunnelNome = "";
    }

    public PacketStatsResposta(long itens, long fluido, long rf, long eu, long j, long gas, long calor, int numTubos,
            boolean trItens, boolean trFluidos, boolean energia, String tunnelNome) {
        this.itens = itens;
        this.fluido = fluido;
        this.rf = rf;
        this.eu = eu;
        this.j = j;
        this.gas = gas;
        this.calor = calor;
        this.numTubos = numTubos;
        this.trItens = trItens;
        this.trFluidos = trFluidos;
        this.energia = energia;
        this.tunnelNome = (tunnelNome == null) ? "" : tunnelNome;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.itens = buf.readLong();
        this.fluido = buf.readLong();
        this.rf = buf.readLong();
        this.eu = buf.readLong();
        this.j = buf.readLong();
        this.gas = buf.readLong();
        this.calor = buf.readLong();
        this.numTubos = buf.readInt();
        this.trItens = buf.readBoolean();
        this.trFluidos = buf.readBoolean();
        this.energia = buf.readBoolean();
        this.tunnelNome = PacketTunnel.lerString(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.itens);
        buf.writeLong(this.fluido);
        buf.writeLong(this.rf);
        buf.writeLong(this.eu);
        buf.writeLong(this.j);
        buf.writeLong(this.gas);
        buf.writeLong(this.calor);
        buf.writeInt(this.numTubos);
        buf.writeBoolean(this.trItens);
        buf.writeBoolean(this.trFluidos);
        buf.writeBoolean(this.energia);
        PacketTunnel.escreverString(buf, this.tunnelNome);
    }

    public static class Handler implements IMessageHandler<PacketStatsResposta, IMessage> {
        @Override
        public IMessage onMessage(PacketStatsResposta message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                lastItens = message.itens;
                lastFluido = message.fluido;
                lastRF = message.rf;
                lastEU = message.eu;
                lastJ = message.j;
                lastGas = message.gas;
                lastCalor = message.calor;
                lastNumTubos = message.numTubos;
                lastTrItens = message.trItens;
                lastTrFluidos = message.trFluidos;
                lastEnergia = message.energia;
                lastTunnelNome = message.tunnelNome;
            }
            return null;
        }
    }
}
