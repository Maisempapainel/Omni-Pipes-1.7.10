package com.zenyatus.tuborapido;

import net.minecraft.block.Block;
import net.minecraft.world.World;

/**
 * Stub neutro de compatibilidade: o antigo carregador forçado de chunks
 * por reflection ofuscada foi completamente removido por seguranca e
 * desempenho do servidor.
 */
public final class RegistroRede {

    public static boolean ativo = false;

    public static void registrar(Object mod, Block blocoTubo) {
        ativo = false;
    }

    public static void notificarRede(World mundo, int x, int y, int z, long[] setores, long geracao) {
        // Desativado intencionalmente (chunk-loading forcado removido)
    }

    public static void notificarQuebra(World mundo, int x, int y, int z) {
        // Desativado intencionalmente
    }
}