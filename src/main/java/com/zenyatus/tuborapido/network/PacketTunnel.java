package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import java.nio.charset.Charset;
import java.util.ArrayList;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;
import com.zenyatus.tuborapido.TuboRapido;

/**
 * v19 - TUNEL DIMENSIONAL POR JOGADOR E COM NOME.
 * Acoes (byte acao): 0 = definir NOME (String, ate 16 letras/numeros/_-),
 * 1 = remover vinculo, 2 = pedir lista de IDs (a lista agora so mostra os
 * tuneis DO PROPRIO JOGADOR + os publicos de mundos antigos).
 */
public class PacketTunnel implements IMessage {

    private int x, y, z;
    private byte acao;
    private String nome;

    public PacketTunnel() {
        this.nome = "";
    }

    public PacketTunnel(int x, int y, int z, byte acao, String nome) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.acao = acao;
        this.nome = (nome == null) ? "" : nome;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.acao = buf.readByte();
        this.nome = lerString(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeByte(this.acao);
        escreverString(buf, this.nome);
    }

    static void escreverString(ByteBuf buf, String s) {
        byte[] b = ((s == null) ? "" : s).getBytes(Charset.forName("UTF-8"));
        buf.writeShort(b.length);
        buf.writeBytes(b);
    }

    static String lerString(ByteBuf buf) {
        int n = buf.readShort();
        if (n < 0) n = 0;
        byte[] b = new byte[n];
        buf.readBytes(b);
        return new String(b, Charset.forName("UTF-8"));
    }

    public static class Handler implements IMessageHandler<PacketTunnel, IMessage> {
        @Override
        public IMessage onMessage(PacketTunnel message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) return null;
            World world = player.worldObj;
            if (world == null) return null;

            // seguranca: jogador precisa estar perto do tubo
            if (player.getDistanceSq(message.x + 0.5, message.y + 0.5, message.z + 0.5) > 64.0) return null;

            TileEntity te = world.getTileEntity(message.x, message.y, message.z);
            if (!(te instanceof TileEntityTuboUniversal)) return null;
            TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;

            if (message.acao == 0) {
                // setTunnel valida o nome e avisa no chat (bilíngue, v23)
                tubo.setTunnel(message.nome, player);
            } else if (message.acao == 1) {
                tubo.removerTunnel(player);
            } else if (message.acao == 2) {
                // v21: monta a lista de tuneis DO JOGADOR (+ publicos) com a
                // POSICAO de cada bocal (dim + coords) e envia pro cliente
                ArrayList<TileEntityTuboUniversal.TunelInfo> stats =
                        TileEntityTuboUniversal.estatisticasTunnels(player);
                TuboRapido.network.sendTo(new PacketTunnelLista(stats), player);
            }
            return null;
        }
    }
}
