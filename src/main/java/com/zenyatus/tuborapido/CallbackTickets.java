package com.zenyatus.tuborapido;

import net.minecraft.world.World;

public final class CallbackTickets {

    public static final CallbackTickets instancia = new CallbackTickets();

    private CallbackTickets() {
    }

    public static boolean incluir(World mundo, int x, int y, int z) {
        return true;
    }

    public static void excluir(World mundo, int x, int y, int z) {
    }
}
