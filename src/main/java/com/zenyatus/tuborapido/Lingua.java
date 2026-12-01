package com.zenyatus.tuborapido;

/**
 * v23 - IDIOMA DO MOD: portugues ou ingles, SEMPRE acompanhando o jogo.
 *
 * Se o Minecraft da pessoa estiver em portugues, o mod inteiro fala
 * portugues; se estiver em ingles (ou qualquer outro idioma), fala ingles
 * perfeito. A deteccao e o gameSettings.language do proprio jogo
 * ("pt_BR", "pt_PT", "en_US"...), entao trocar o idioma nas opcoes troca
 * o idioma das HUDs na hora (so reabrir a GUI).
 *
 * COMO USAR (strings das GUIs, tooltips, Waila — tudo client-side):
 *   String titulo = Lingua.t("TUNEIS DIMENSIONAIS", "DIMENSIONAL TUNNELS");
 *
 * REGRAS DE OURO (pedido do Cassi):
 *  - PORTUGUES SEM ACENTO NENHUM ("Tuneis", "Gas", "Voce") — acento buga
 *    com certos resource packs/shaders.
 *  - NUNCA usar caracteres especiais alem dos codigos \u00A7 do Minecraft.
 *
 * SEGURANCA EM SERVIDOR DEDICADO: as classes de servidor nao chamam Lingua
 * diretamente — os chats do servidor usam ChatComponentTranslation com as
 * chaves registradas no LanguageRegistry (traduzidas NO CLIENTE de quem
 * recebe). Se algo aqui rodar num dedicated server por acidente, o
 * try/catch devolve ingles e o mundo continua girando.
 */
public final class Lingua {

    private Lingua() {}

    /**
     * O jogo esta em portugues? (pt_BR, pt_PT...). Em servidor dedicado
     * (sem cliente) devolve false = ingles, sem explodir nunca.
     */
    public static boolean portugues() {
        try {
            String lang = linguaDoJogo();
            return lang != null && lang.toLowerCase().startsWith("pt");
        } catch (Throwable t) {
            return false; // classe Minecraft nao existe no dedicated server
        }
    }

    /** Le o idioma configurado no jogo (so existe no client). */
    private static String linguaDoJogo() {
        return net.minecraft.client.Minecraft.getMinecraft().gameSettings.language;
    }

    /**
     * Texto bilingue: t("Meus Tuneis", "My Tunnels"). O primeiro valor e o
     * portugues SEM ACENTO; o segundo e o ingles. Eh so isso — sem arquivo
     * de idioma, sem chave, sem misterio.
     */
    public static String t(String pt, String en) {
        return portugues() ? pt : en;
    }

    /**
     * Singular/plural com idioma: t(1, "bocal", "bocais", "nozzle", "nozzles").
     */
    public static String t(int quantidade, String ptSingular, String ptPlural, String enSingular, String enPlural) {
        if (portugues()) {
            return quantidade == 1 ? ptSingular : ptPlural;
        }
        return quantidade == 1 ? enSingular : enPlural;
    }

    /**
     * Normaliza um texto pra BUSCA: minusculas e sem acento ("Água" -> "agua",
     * "Gás" -> "gas"). Usada pela barrinha de pesquisa do filtro de
     * liquidos/gas pra achar "Agua" digitando "agua", "Gás" digitando "gas"
     * e assim por diante — nomes de mods gringos com acento tambem acham.
     */
    public static String paraBusca(String s) {
        if (s == null) return "";
        String r = s.toLowerCase();
        r = r.replace('\u00e1', 'a').replace('\u00e0', 'a').replace('\u00e2', 'a')
             .replace('\u00e3', 'a').replace('\u00e4', 'a')
             .replace('\u00e9', 'e').replace('\u00e8', 'e').replace('\u00ea', 'e')
             .replace('\u00eb', 'e')
             .replace('\u00ed', 'i').replace('\u00ec', 'i').replace('\u00ee', 'i')
             .replace('\u00ef', 'i')
             .replace('\u00f3', 'o').replace('\u00f2', 'o').replace('\u00f4', 'o')
             .replace('\u00f5', 'o').replace('\u00f6', 'o')
             .replace('\u00fa', 'u').replace('\u00f9', 'u').replace('\u00fb', 'u')
             .replace('\u00fc', 'u')
             .replace('\u00e7', 'c').replace('\u00f1', 'n');
        return r;
    }
}
