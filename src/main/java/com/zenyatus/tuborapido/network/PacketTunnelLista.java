package com.zenyatus.tuborapido.network;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

import com.zenyatus.tuborapido.TileEntityTuboUniversal;

import java.util.ArrayList;

/**
 * v21 - LISTA COMPLETA DE TUNEIS DO JOGADOR (servidor -> cliente).
 *
 * Cada tunel agora traz a POSICAO de todos os bocais ativos (tubos vinculados):
 * dimensao (id + nome do mundo, tipo "Deep Dark", "Nether" etc.) e coordenadas
 * X/Y/Z. E o que alimenta:
 *  - a linha "Ativos" da GUI do filtro (só os bocais do túnel DAQUELE bocal);
 *  - o painel de túneis (botao [»] da GUI): duplo clique num tunel mostra as
 *    coordenadas no chat e faz TODOS os bocais daquele tunel piscarem no mundo.
 */
public class PacketTunnelLista implements IMessage {

    // ===== cache client-side lido pela GUI =====
    public static volatile TileEntityTuboUniversal.TunelInfo[] ultimos =
            new TileEntityTuboUniversal.TunelInfo[0];

    private TileEntityTuboUniversal.TunelInfo[] tuneis;

    public PacketTunnelLista() {
        this.tuneis = new TileEntityTuboUniversal.TunelInfo[0];
    }

    public PacketTunnelLista(ArrayList<TileEntityTuboUniversal.TunelInfo> lista) {
        this.tuneis = (lista != null)
                ? lista.toArray(new TileEntityTuboUniversal.TunelInfo[0])
                : new TileEntityTuboUniversal.TunelInfo[0];
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readInt();
        if (n < 0) n = 0;
        if (n > 4096) n = 4096; // sanidade
        this.tuneis = new TileEntityTuboUniversal.TunelInfo[n];
        for (int i = 0; i < n; i++) {
            String nome = PacketTunnel.lerString(buf);
            String donoUuid = PacketTunnel.lerString(buf);
            String donoNome = PacketTunnel.lerString(buf);
            TileEntityTuboUniversal.TunelInfo info =
                    new TileEntityTuboUniversal.TunelInfo(nome, donoUuid, donoNome);
            int b = buf.readInt();
            if (b < 0) b = 0;
            if (b > 512) b = 512;
            for (int k = 0; k < b; k++) {
                int dim = buf.readInt();
                int x = buf.readInt();
                int y = buf.readInt();
                int z = buf.readInt();
                String dimNome = PacketTunnel.lerString(buf);
                info.bocais.add(new TileEntityTuboUniversal.BocalTunel(dim, x, y, z, dimNome));
            }
            this.tuneis[i] = info;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int n = this.tuneis.length;
        buf.writeInt(n);
        for (int i = 0; i < n; i++) {
            TileEntityTuboUniversal.TunelInfo info = this.tuneis[i];
            PacketTunnel.escreverString(buf, info.nome);
            PacketTunnel.escreverString(buf, info.donoUuid);
            PacketTunnel.escreverString(buf, info.donoNome);
            buf.writeInt(info.bocais.size());
            for (int k = 0; k < info.bocais.size(); k++) {
                TileEntityTuboUniversal.BocalTunel bocal = info.bocais.get(k);
                buf.writeInt(bocal.dim);
                buf.writeInt(bocal.x);
                buf.writeInt(bocal.y);
                buf.writeInt(bocal.z);
                PacketTunnel.escreverString(buf, bocal.dimNome);
            }
        }
    }

    public static class Handler implements IMessageHandler<PacketTunnelLista, IMessage> {
        @Override
        public IMessage onMessage(PacketTunnelLista message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                PacketTunnelLista.ultimos = message.tuneis;
            }
            return null;
        }
    }
}
