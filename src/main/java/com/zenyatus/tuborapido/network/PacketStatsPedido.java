package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;

/**
 * v15 - OmniCore: pedido de estatisticas da rede de um tubo (1x/segundo
 * apenas enquanto a GUI esta aberta). v19: tunel agora e NOME (String).
 */
public class PacketStatsPedido implements IMessage {

    private int x, y, z;

    public PacketStatsPedido() {}

    public PacketStatsPedido(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
    }

    public static class Handler implements IMessageHandler<PacketStatsPedido, IMessage> {
        @Override
        public IMessage onMessage(PacketStatsPedido message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) return null;
            World world = player.worldObj;
            if (world == null) return null;

            // seguranca: jogador precisa estar perto do tubo (8 blocos)
            if (player.getDistanceSq(message.x + 0.5, message.y + 0.5, message.z + 0.5) > 64.0) return null;

            TileEntity te = world.getTileEntity(message.x, message.y, message.z);
            if (!(te instanceof TileEntityTuboUniversal)) return null;
            TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;

            TileEntityTuboUniversal master = tubo.obterMasterRede();
            if (master == null) master = tubo;

            long itens = master.itensTransferidoTick;
            long rf = master.rfTransferidoTick;
            long eu = master.euTransferidoTick;
            long j = master.jTransferidoTick;
            long gas = master.gasTransferidoTick;
            // v46: calor do Mekanism (double -> long soh pro display)
            long calor = (long) master.calorTransferidoTick;
            long fluido = (master.ultimoFluido != null) ? master.ultimoFluido.amount : 0L;
            int numTubos = master.contarTubosRede();

            return new PacketStatsResposta(itens, fluido, rf, eu, j, gas, calor, numTubos,
                    master.transferenciaItensLigada, master.transferenciaFluidosLigada,
                    master.isEnergiaLigada(), tubo.tunnelNome);
        }
    }
}
