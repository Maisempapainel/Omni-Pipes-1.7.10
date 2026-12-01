package com.zenyatus.tuborapido;

import java.util.HashSet;

import net.minecraft.world.World;

public class EstadoTubos {

    public EstadoTubos(String nome) {
    }

    public static EstadoTubos obter(World mundo) {
        return null;
    }

    public HashSet<Long> conjunto(int dim) {
        return new HashSet<Long>();
    }

    public boolean incluir(int dim, int x, int y, int z) {
        return false;
    }

    public boolean excluir(int dim, int x, int y, int z) {
        return false;
    }

    public void markDirty() {
    }

    public static long empacotar(int x, int y, int z) {
        return (((long) x & 0x3FFFFFFL) << 38) | (((long) z & 0x3FFFFFFL) << 12) | ((long) y & 0xFFFL);
    }

    public static int x(long p) {
        return (int) ((((p >> 38) & 0x3FFFFFFL) << 6) >> 6);
    }

    public static int y(long p) {
        return (int) (p & 0xFFFL);
    }

    public static int z(long p) {
        return (int) ((((p >> 12) & 0x3FFFFFFL) << 6) >> 6);
    }
}
