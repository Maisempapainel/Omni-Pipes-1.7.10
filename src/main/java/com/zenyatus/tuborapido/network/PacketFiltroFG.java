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
 * v19 - FILTRO DE LIQUIDOS E GASES (client -> server).
 *
 * Acoes:
 *  0 = pedir o estado completo (servidor responde PacketFiltroFGLista)
 *  1 = alternar um nome no filtro (tipo 0 = fluido, 1 = gas)
 *  2 = alternar modo whitelist/blacklist do tipo
 *  3 = limpar o filtro do tipo (tipo 2 = limpar filtros de ITENS)
 *
 * O filtro e POR TUBO: bloqueia/permite o que este tubo puxa E empurra
 * daquele fluido/gas especifico (ex.: nao mover agua, nao mover helium).
 */
public class PacketFiltroFG implements IMessage {

    public static final byte ACAO_PEDIDO = 0;
    public static final byte ACAO_TOGGLE = 1;
    public static final byte ACAO_MODO = 2;
    public static final byte ACAO_LIMPAR = 3;

    public static final byte TIPO_FLUIDO = 0;
    public static final byte TIPO_GAS = 1;
    public static final byte TIPO_ITENS = 2;

    private int x, y, z;
    private byte acao;
    private byte tipo;
    private String nome;

    public PacketFiltroFG() {
        this.nome = "";
    }

    public PacketFiltroFG(int x, int y, int z, byte acao, byte tipo, String nome) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.acao = acao;
        this.tipo = tipo;
        this.nome = (nome == null) ? "" : nome;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.acao = buf.readByte();
        this.tipo = buf.readByte();
        this.nome = PacketTunnel.lerString(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeByte(this.acao);
        buf.writeByte(this.tipo);
        PacketTunnel.escreverString(buf, this.nome);
    }

    public static class Handler implements IMessageHandler<PacketFiltroFG, IMessage> {
        @Override
        public IMessage onMessage(PacketFiltroFG message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) return null;
            World world = player.worldObj;
            if (world == null) return null;

            // seguranca: jogador precisa estar perto do tubo (8 blocos)
            if (player.getDistanceSq(message.x + 0.5, message.y + 0.5, message.z + 0.5) > 64.0) return null;

            TileEntity te = world.getTileEntity(message.x, message.y, message.z);
            if (!(te instanceof TileEntityTuboUniversal)) return null;
            TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;

            if (message.acao == ACAO_PEDIDO) {
                PacketFiltroFGLista.enviarPara(player, tubo);
                return null;
            }

            if (message.acao == ACAO_TOGGLE) {
                String nome = message.nome;
                if (nome != null && nome.length() <= 64) {
                    if (message.tipo == TIPO_FLUIDO) {
                        tubo.alternarFiltroFluido(nome);
                    } else if (message.tipo == TIPO_GAS) {
                        tubo.alternarFiltroGas(nome);
                    }
                }
            } else if (message.acao == ACAO_MODO) {
                if (message.tipo == TIPO_FLUIDO) {
                    tubo.alternarModoFiltroFluido();
                } else if (message.tipo == TIPO_GAS) {
                    tubo.alternarModoFiltroGas();
                }
            } else if (message.acao == ACAO_LIMPAR) {
                if (message.tipo == TIPO_FLUIDO) {
                    tubo.limparFiltroFluido();
                } else if (message.tipo == TIPO_GAS) {
                    tubo.limparFiltroGas();
                } else if (message.tipo == TIPO_ITENS) {
                    tubo.limparFiltrosItens();
                }
            }

            // devolve o estado atualizado pra GUI
            PacketFiltroFGLista.enviarPara(player, tubo);
            return null;
        }
    }
}
