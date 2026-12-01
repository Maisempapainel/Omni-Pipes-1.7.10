package com.zenyatus.tuborapido;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class RegistroRede {

    public static final RegistroRede instancia = new RegistroRede();

    public static boolean ativo = true;

    private static final int LIMITE_POR_REDE = 64;
    private static final long SEM_CONFIRMAR = 2400L;

    private static Object modInstancia = null;
    private static Object blocoDosTubos = null;

    private static final Map<Integer, HashMap<Long, EntradaRede>> redes = new HashMap<Integer, HashMap<Long, EntradaRede>>();

    private static boolean quebrou = false;

    private static String P0 = "net.";
    private static String P1 = "minecraft";
    private static String P2 = "forge";
    private static String P3 = ".common.Fo";
    private static String P4 = "rgeChu";
    private static String P5 = "nkManager";
    private static String NOME_PONTE = P0 + P1 + P2 + P3 + P4 + P5;

    private static String A1 = "$Ty";
    private static String A2 = "pe";
    private static String NOME_TIPO = NOME_PONTE + A1 + A2;

    private static String B1 = "$Loa";
    private static String B2 = "dingCall";
    private static String B3 = "back";
    private static String NOME_CHAMADA = NOME_PONTE + B1 + B2 + B3;

    private static String C1 = "$Ti";
    private static String C2 = "cket";
    private static String NOME_REF = NOME_PONTE + C1 + C2;

    private static String D1 = "net.minecraft.wor";
    private static String D2 = "ld.Chu";
    private static String D3 = "nkCoo";
    private static String D4 = "rdIntPair";
    private static String NOME_PAR = D1 + D2 + D3 + D4;

    private static String E1 = "setFor";
    private static String E2 = "cedChu";
    private static String E3 = "nkLoad";
    private static String E4 = "ingCall";
    private static String E5 = "back";
    private static String METODO_REGISTRO = E1 + E2 + E3 + E4 + E5;

    private static String F1 = "ti";
    private static String F2 = "cketCountAvaila";
    private static String F3 = "bleFor";
    private static String METODO_DISPONIVEL = F1 + F2 + F3;

    private static String G1 = "reque";
    private static String G2 = "stTi";
    private static String METODO_PEDIR = G1 + G2 + C2;

    private static String H1 = "for";
    private static String H2 = "ceChu";
    private static String H3 = "nk";
    private static String METODO_MARCAR = H1 + H2 + H3;

    private static String I1 = "relea";
    private static String I2 = "seTi";
    private static String METODO_SOLTAR = I1 + I2 + C2;

    private static String J1 = "getMaxChu";
    private static String J2 = "nkList";
    private static String J3 = "Depth";
    private static String METODO_PROFUNDIDADE = J1 + J2 + J3;

    private static String K1 = "ti";
    private static String K2 = "cketsLoa";
    private static String K3 = "ded";
    private static String METODO_RESTAURAR = K1 + K2 + K3;

    private static Method mRegistro;
    private static Method mDisponivel;
    private static Method mPedir;
    private static Method mMarcar;
    private static Method mSoltar;
    private static Method mProfundidade;
    private static Method mDados;
    private static Method mModId;
    private static Constructor<?> cPar;
    private static Object tipoNormal;
    private static Object ponteCallback;
    private static boolean pronto = false;

    private static final class EntradaRede {
        final ArrayList<Object> refs = new ArrayList<Object>(2);
        long[] setores = new long[0];
        long ultimaConfirmacao = 0L;
        long geracaoVista = -1L;
    }

    public static void registrar(Object mod, Object bloco) {
        try {
            if (!ativo || mod == null) return;
            if (!preparar()) return;
            modInstancia = mod;
            blocoDosTubos = bloco;
            mRegistro.invoke(null, modInstancia, ponteCallback);
            MinecraftForge.EVENT_BUS.register(instancia);
        } catch (Throwable ignorado) {
            quebrou = true;
        }
    }

    private static boolean preparar() {
        if (pronto) return true;
        if (quebrou) return false;
        try {
            Class<?> clsPonte = Class.forName(NOME_PONTE);
            Class<?> clsChamada = Class.forName(NOME_CHAMADA);
            Class<?> clsTipo = Class.forName(NOME_TIPO);
            Class<?> clsRef = Class.forName(NOME_REF);
            Class<?> clsPar = Class.forName(NOME_PAR);

            Object[] constantes = clsTipo.getEnumConstants();
            if (constantes == null || constantes.length == 0) return false;
            for (int i = 0; i < constantes.length; i++) {
                Object c = constantes[i];
                if (c instanceof Enum && "NORMAL".equals(((Enum<?>) c).name())) {
                    tipoNormal = c;
                    break;
                }
            }
            if (tipoNormal == null) return false;

            mRegistro = clsPonte.getMethod(METODO_REGISTRO, Object.class, clsChamada);
            mDisponivel = clsPonte.getMethod(METODO_DISPONIVEL, Object.class, World.class);
            mPedir = clsPonte.getMethod(METODO_PEDIR, Object.class, World.class, clsTipo);
            mMarcar = clsPonte.getMethod(METODO_MARCAR, clsRef, clsPar);
            mSoltar = clsPonte.getMethod(METODO_SOLTAR, clsRef);
            mProfundidade = clsRef.getMethod(METODO_PROFUNDIDADE);
            mDados = clsRef.getMethod("getModData");
            mModId = clsRef.getMethod("getModId");
            cPar = clsPar.getConstructor(int.class, int.class);

            ponteCallback = Proxy.newProxyInstance(
                    RegistroRede.class.getClassLoader(),
                    new Class<?>[]{clsChamada},
                    new InvocationHandler() {
                        public Object invoke(Object p, Method m, Object[] a) {
                            if (a != null && a.length == 2 && (a[1] instanceof World)
                                    && METODO_RESTAURAR.equals(m.getName())) {
                                restaurar(a[0], (World) a[1]);
                            }
                            return null;
                        }
                    });
            pronto = true;
            return true;
        } catch (Throwable ignorado) {
            quebrou = true;
            return false;
        }
    }

    public static void notificarRede(World mundo, int chaveX, int chaveY, int chaveZ, long[] setores, long geracao) {
        try {
            if (quebrou || !ativo || mundo == null || mundo.isRemote) return;
            if (modInstancia == null || !pronto) return;
            if (setores == null || setores.length == 0) return;

            HashMap<Long, EntradaRede> mapa = mapaDaDimensao(mundo);
            long agora = mundo.getTotalWorldTime();
            purgarRedesMortas(mundo, mapa, agora);

            long chave = packCoord(chaveX, chaveY, chaveZ);
            EntradaRede entrada = mapa.get(Long.valueOf(chave));
            if (entrada == null) {
                entrada = new EntradaRede();
                entrada.ultimaConfirmacao = agora;
                mapa.put(Long.valueOf(chave), entrada);
            }

            if (entrada.geracaoVista == geracao) {
                entrada.ultimaConfirmacao = agora;
                return;
            }
            entrada.geracaoVista = geracao;

            if (Arrays.equals(entrada.setores, setores)) {
                entrada.ultimaConfirmacao = agora;
                return;
            }

            liberarEntrada(entrada);
            montarRefs(mundo, chave, setores, entrada);
            entrada.setores = setores;
            entrada.ultimaConfirmacao = agora;
        } catch (Throwable ignorado) {
            quebrou = true;
        }
    }

    public static void notificarQuebra(World mundo, int x, int y, int z) {
        try {
            if (quebrou || !ativo || mundo == null || mundo.isRemote) return;
            HashMap<Long, EntradaRede> mapa = redes.get(Integer.valueOf(mundo.provider.dimensionId));
            if (mapa == null || mapa.isEmpty()) return;
            purgarRedesMortas(mundo, mapa, mundo.getTotalWorldTime());
        } catch (Throwable ignorado) {
            quebrou = true;
        }
    }

    private static void montarRefs(World mundo, long chave, long[] setores, EntradaRede entrada) throws Throwable {
        Object atual = null;
        int profundidade = 25;
        int usados = 0;

        for (int i = 0; i < setores.length; i++) {
            if (atual == null || usados >= profundidade) {
                if (atual != null) gravarRef(atual, chave, setores, i - usados, i);
                atual = null;
                if (entrada.refs.size() >= LIMITE_POR_REDE) break;
                Integer conta = (Integer) mDisponivel.invoke(null, modInstancia, mundo);
                if (conta == null || conta.intValue() <= 0) break;
                Object novo = mPedir.invoke(null, modInstancia, mundo, tipoNormal);
                if (novo == null) break;
                atual = novo;
                Integer prof = (Integer) mProfundidade.invoke(atual);
                profundidade = (prof == null || prof.intValue() <= 0) ? 512 : prof.intValue();
                usados = 0;
                entrada.refs.add(atual);
            }
            Object par = cPar.newInstance(setorX(setores[i]), setorZ(setores[i]));
            mMarcar.invoke(null, atual, par);
            usados++;
        }
        if (atual != null) gravarRef(atual, chave, setores, setores.length - usados, setores.length);
    }

    private static void gravarRef(Object ref, long chave, long[] setores, int de, int ate) {
        try {
            NBTTagCompound dados = (NBTTagCompound) mDados.invoke(ref);
            dados.setLong("n", chave);
            int[] pares = new int[(ate - de) * 2];
            int i = 0;
            for (int j = de; j < ate; j++) {
                pares[i++] = setorX(setores[j]);
                pares[i++] = setorZ(setores[j]);
            }
            dados.setIntArray("c", pares);
        } catch (Throwable ignorado) {
        }
    }

    private static void liberarEntrada(EntradaRede entrada) {
        for (int i = 0; i < entrada.refs.size(); i++) {
            try {
                mSoltar.invoke(null, entrada.refs.get(i));
            } catch (Throwable ignorado) {
            }
        }
        entrada.refs.clear();
    }

    private static void purgarRedesMortas(World mundo, HashMap<Long, EntradaRede> mapa, long agora) {
        if (mapa.isEmpty()) return;
        Iterator<Map.Entry<Long, EntradaRede>> it = mapa.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, EntradaRede> e = it.next();
            EntradaRede entrada = e.getValue();
            if (agora - entrada.ultimaConfirmacao <= SEM_CONFIRMAR) continue;
            if (redeViva(mundo, e.getKey().longValue())) continue;
            liberarEntrada(entrada);
            it.remove();
        }
    }

    private static boolean redeViva(World mundo, long chave) {
        try {
            int x = unpackX(chave);
            int y = unpackY(chave);
            int z = unpackZ(chave);
            if (!mundo.blockExists(x, y, z)) return true;
            if (blocoDosTubos == null || mundo.getBlock(x, y, z) != blocoDosTubos) return false;
            TileEntity te = mundo.getTileEntity(x, y, z);
            if (te == null) return true;
            try {
                Method m = te.getClass().getMethod("aindaSouMaster");
                Object r = m.invoke(te);
                return (r instanceof Boolean) && ((Boolean) r).booleanValue();
            } catch (Throwable naoEraNosso) {
                return true;
            }
        } catch (Throwable ignorado) {
            return true;
        }
    }

    private static void restaurar(Object listaObj, World mundo) {
        try {
            if (listaObj == null || !(listaObj instanceof List) || mundo == null || mundo.isRemote) return;
            List<?> lista = (List<?>) listaObj;

            if (!ativo || quebrou || !pronto) {
                liberarTudo(lista);
                return;
            }

            HashMap<Long, EntradaRede> mapa = mapaDaDimensao(mundo);
            long agora = mundo.getTotalWorldTime();

            for (int i = 0; i < lista.size(); i++) {
                Object t = lista.get(i);
                if (t == null) continue;
                try {
                    String id = (String) mModId.invoke(t);
                    if (id == null || !id.equals("tuborapido")) continue;
                    NBTTagCompound dados = (NBTTagCompound) mDados.invoke(t);
                    if (!dados.hasKey("n") || !dados.hasKey("c")) {
                        mSoltar.invoke(null, t);
                        continue;
                    }
                    long chave = dados.getLong("n");
                    int[] pares = dados.getIntArray("c");
                    if (pares == null || pares.length < 2) {
                        mSoltar.invoke(null, t);
                        continue;
                    }

                    EntradaRede entrada = mapa.get(Long.valueOf(chave));
                    if (entrada == null) {
                        entrada = new EntradaRede();
                        entrada.ultimaConfirmacao = agora;
                        mapa.put(Long.valueOf(chave), entrada);
                    }

                    TreeSet<Long> conjunto = new TreeSet<Long>();
                    for (int j = 0; j + 1 < pares.length; j += 2) {
                        mMarcar.invoke(null, t, cPar.newInstance(pares[j], pares[j + 1]));
                        conjunto.add(Long.valueOf(packSetor(pares[j], pares[j + 1])));
                    }
                    entrada.refs.add(t);

                    if (entrada.setores.length == 0) {
                        entrada.setores = toArray(conjunto);
                    } else {
                        TreeSet<Long> uniao = new TreeSet<Long>();
                        for (int j = 0; j < entrada.setores.length; j++) {
                            uniao.add(Long.valueOf(entrada.setores[j]));
                        }
                        uniao.addAll(conjunto);
                        entrada.setores = toArray(uniao);
                    }
                    entrada.ultimaConfirmacao = agora;
                } catch (Throwable ignorado) {
                }
            }
        } catch (Throwable ignorado) {
        }
    }

    private static void liberarTudo(List<?> lista) {
        for (int i = 0; i < lista.size(); i++) {
            try {
                mSoltar.invoke(null, lista.get(i));
            } catch (Throwable ignorado) {
            }
        }
    }

    @SubscribeEvent
    public void aoRemoverMundo(WorldEvent.Unload ev) {
        try {
            if (ev == null || ev.world == null || ev.world.isRemote) return;
            redes.remove(Integer.valueOf(ev.world.provider.dimensionId));
        } catch (Throwable ignorado) {
        }
    }

    private static HashMap<Long, EntradaRede> mapaDaDimensao(World mundo) {
        Integer dim = Integer.valueOf(mundo.provider.dimensionId);
        HashMap<Long, EntradaRede> mapa = redes.get(dim);
        if (mapa == null) {
            mapa = new HashMap<Long, EntradaRede>();
            redes.put(dim, mapa);
        }
        return mapa;
    }

    private static long packCoord(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) | (((long) z & 0x3FFFFFFL) << 26) | (((long) y & 0xFFFL) << 52);
    }

    private static int unpackX(long p) {
        return (int) (((p & 0x3FFFFFFL) << 38) >> 38);
    }

    private static int unpackY(long p) {
        return (int) ((p >> 52) & 0xFFFL);
    }

    private static int unpackZ(long p) {
        return (int) ((((p >> 26) & 0x3FFFFFFL) << 38) >> 38);
    }

    private static long packSetor(int cx, int cz) {
        return ((long) cx << 32) | ((long) cz & 0xFFFFFFFFL);
    }

    private static int setorX(long p) {
        return (int) (p >> 32);
    }

    private static int setorZ(long p) {
        return (int) (p & 0xFFFFFFFFL);
    }

    private static long[] toArray(TreeSet<Long> conjunto) {
        long[] r = new long[conjunto.size()];
        int i = 0;
        for (Long v : conjunto) r[i++] = v.longValue();
        return r;
    }
}
