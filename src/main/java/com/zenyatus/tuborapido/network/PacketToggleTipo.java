package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;

public class PacketToggleTipo implements IMessage {

    private int x, y, z;
    private byte tipo;

    public PacketToggleTipo() {}

    public PacketToggleTipo(int x, int y, int z, int tipo) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.tipo = (byte) tipo;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.tipo = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeByte(this.tipo);
    }

    public static class Handler implements IMessageHandler<PacketToggleTipo, IMessage> {
        @Override
        public IMessage onMessage(PacketToggleTipo message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) return null;
            World world = player.worldObj;
            if (world == null) return null;

            // seguranca: jogador precisa estar perto do tubo (8 blocos)
            if (player.getDistanceSq(message.x + 0.5, message.y + 0.5, message.z + 0.5) > 64.0) return null;

            TileEntity te = world.getTileEntity(message.x, message.y, message.z);
            if (te instanceof TileEntityTuboUniversal) {
                ((TileEntityTuboUniversal) te).alternarTipoTransferencia(message.tipo);
            }
            return null;
        }
    }
}
