package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;
import com.zenyatus.tuborapido.TuboRapido;

/**
 * v21 - CONFIGURACAO DO BOCAL PELA GUI (client -> server), canal 8.
 *
 * Substitui o antigo PacketPrioridadeLado (os botoes B0/C0/N0/S0 morreram).
 * Agora a prioridade e um NUMERO digitado (0 a 1000) e a retencao ("reserva",
 * quantos itens por slot o bocal deixa na maquina) tambem e digitada (0 a 64).
 *
 * Acoes:
 *  0 = definir PRIORIDADE do bocal (valor 0..1000)
 *  1 = definir RETENCAO do bocal (valor 0..64)
 *  2 = v22: abrir a GUI DO FILTRO deste bocal (o menu pede; o server abre
 *      via openGui porque o filtro tem slots de verdade)
 *  3 = v22: FECHAR o menuzinho (o Forge abre um container dummy junto com
 *      o menu; este aviso faz closeContainer pra nao sobrar janela fantasma)
 *
 * A prioridade e do BOCAL que abriu a GUI (o lado que voce sneakou), nao tem
 * mais nada a ver com os outros lados do tubo. Maior numero = recebe primeiro
 * (itens, liquidos, gases, RF e EU), igual EnderIO.
 */
public class PacketConfigBocal implements IMessage {

    public static final byte ACAO_PRIORIDADE = 0;
    public static final byte ACAO_RETENCAO = 1;
    public static final byte ACAO_ABRIR_FILTRO = 2;
    public static final byte ACAO_FECHAR_MENU = 3;

    private int x, y, z;
    private byte acao;
    private byte lado;
    private int valor;

    public PacketConfigBocal() {}

    public PacketConfigBocal(int x, int y, int z, int acao, int lado, int valor) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.acao = (byte) acao;
        this.lado = (byte) lado;
        this.valor = valor;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.x = buf.readInt();
        this.y = buf.readInt();
        this.z = buf.readInt();
        this.acao = buf.readByte();
        this.lado = buf.readByte();
        this.valor = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.x);
        buf.writeInt(this.y);
        buf.writeInt(this.z);
        buf.writeByte(this.acao);
        buf.writeByte(this.lado);
        buf.writeInt(this.valor);
    }

    public static class Handler implements IMessageHandler<PacketConfigBocal, IMessage> {
        @Override
        public IMessage onMessage(PacketConfigBocal message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) return null;
            World world = player.worldObj;
            if (world == null) return null;

            // v22: fechar o menuzinho — faz o closeContainer do dummy que o
            // Forge abriu junto com o menu. Nao valida distancia de proposito:
            // fechar menu e inofensivo e o jogador pode ter andado um pouco.
            if (message.acao == ACAO_FECHAR_MENU) {
                player.closeContainer();
                return null;
            }

            // seguranca: jogador precisa estar perto do tubo (8 blocos)
            if (player.getDistanceSq(message.x + 0.5, message.y + 0.5, message.z + 0.5) > 64.0) return null;

            // validacao dos valores
            if (message.lado < 0 || message.lado > 5) return null;

            TileEntity te = world.getTileEntity(message.x, message.y, message.z);
            if (te instanceof TileEntityTuboUniversal) {
                TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
                if (message.acao == ACAO_PRIORIDADE) {
                    int v = message.valor;
                    if (v < 0) v = 0;
                    if (v > TileEntityTuboUniversal.PRIORIDADE_MAX) v = TileEntityTuboUniversal.PRIORIDADE_MAX;
                    tubo.setPrioridade(message.lado, v);
                } else if (message.acao == ACAO_RETENCAO) {
                    int v = message.valor;
                    if (v < 0) v = 0;
                    if (v > TileEntityTuboUniversal.RETENCAO_MAX) v = TileEntityTuboUniversal.RETENCAO_MAX;
                    tubo.setRetencao(message.lado, v);
                } else if (message.acao == ACAO_ABRIR_FILTRO) {
                    // v22: o botao FILTRO do menuzinho — o container dos slots
                    // e do servidor, entao e o server quem abre a GUI.
                    player.openGui(TuboRapido.instance,
                            TuboRapido.GUI_ID_FILTRO_BOCAL + message.lado,
                            world, message.x, message.y, message.z);
                }
            }
            return null;
        }
    }
}
