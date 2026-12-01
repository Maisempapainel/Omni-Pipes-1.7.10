package com.zenyatus.tuborapido;

import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * v22 - PACOTE DE RECURSOS VIRTUAL (visual retrabalhado, mesma identidade):
 *  - CORPO: aco escovado com estrias verticais (brilho fixo por coluna,
 *    parece metal polido de verdade), bisel com luz vindo de cima-esquerda,
 *    vincos de painel com par sombra/luz, rebites com brilho especular e o
 *    DUTO central num CANAL RECUADO de 6px (paredes escuras + nucleo ciano
 *    com especulares descendo). A variante ATIVA fica mais clara/energizada
 *    (o brilho no escuro vem do getMixedBrightnessForBlock do bloco).
 *  - BOCAIS: soquete com bisel, placa interna com brilho RADIAL (centro mais
 *    claro), chevrons com a PONTA mais clara (parece 3D iluminado), nucleo
 *    brilhante e parafusos acesos. ENTRADA = VERMELHO, SAIDA = VERDE.
 *  - Icones: OmniCore (chip) e Omni Tool (chave inglesa) inalterados.
 * Formas, tamanhos e hitboxes NAO mudam em nada. Tudo deterministico
 * (mesmo ruido hash de sempre: as texturas ficam identicas pra sempre).
 */
public class TexturasProcedurais implements IResourcePack {

    private static final int TAM = 16;

    private final Map<String, byte[]> texturas = new HashMap<String, byte[]>();
    private final Set<String> dominios = new HashSet<String>();
    private final BufferedImage imagemPack;
    private final PackMetadataSection metadata;

    public TexturasProcedurais() {
        dominios.add(TuboRapido.MODID);
        metadata = new PackMetadataSection(new ChatComponentText("Texturas procedurais do Tubo Universal"), 1);

        // ===== TUBO EM SI: padrao + ativo =====
        int[] corpoPadrao = desenharCorpo(false);
        int[] corpoAtivo = desenharCorpo(true);
        texturas.put("textures/blocks/tuboUniversal_corpo.png", paraPNG(corpoPadrao));
        texturas.put("textures/blocks/tuboUniversal_corpo_ativo.png", paraPNG(corpoAtivo));

        // ===== BOCAIS: ENTRADA = VERMELHO, SAIDA = VERDE =====
        texturas.put("textures/blocks/tuboUniversal_entrada.png",
                paraPNG(desenharBocal(0xFFFF4632, true, false)));          // VERMELHO, setas pra dentro
        texturas.put("textures/blocks/tuboUniversal_saida.png",
                paraPNG(desenharBocal(0xFF3CE85C, false, false)));         // VERDE, setas pra fora
        texturas.put("textures/blocks/tuboUniversal_entrada_saida.png",
                paraPNG(desenharBocalDuplo(0xFFFF4632, 0xFF3CE85C, false))); // vermelho puxa / verde empurra

        // ===== BOCAIS OVERALL (com detalhes dourados de rede) =====
        texturas.put("textures/blocks/tuboUniversal_entrada_overall.png",
                paraPNG(desenharBocal(0xFFFF4632, true, true)));
        texturas.put("textures/blocks/tuboUniversal_saida_overall.png",
                paraPNG(desenharBocal(0xFF3CE85C, false, true)));
        texturas.put("textures/blocks/tuboUniversal_entrada_saida_overall.png",
                paraPNG(desenharBocalDuplo(0xFFFF4632, 0xFF3CE85C, true)));

        // ===== ITENS =====
        texturas.put("textures/items/omniCore.png", paraPNG(desenharIconeOmniCore()));
        texturas.put("textures/items/omniCoreTool.png", paraPNG(desenharIconeOmniTool()));

        // Imagem do "pacote" (so aparece em lista de resource packs, se algum dia)
        imagemPack = new BufferedImage(TAM, TAM, BufferedImage.TYPE_INT_ARGB);
        imagemPack.setRGB(0, 0, TAM, TAM, corpoPadrao, 0, TAM);
    }

    // ============================================================
    // IResourcePack
    // ============================================================
    @Override
    public InputStream getInputStream(ResourceLocation loc) throws IOException {
        byte[] b = texturas.get(loc.getResourcePath());
        if (b == null) throw new FileNotFoundException(loc.toString());
        return new ByteArrayInputStream(b);
    }

    @Override
    public boolean resourceExists(ResourceLocation loc) {
        return TuboRapido.MODID.equals(loc.getResourceDomain())
                && texturas.containsKey(loc.getResourcePath());
    }

    @Override
    public Set<String> getResourceDomains() {
        return dominios;
    }

    @Override
    public IMetadataSection getPackMetadata(IMetadataSerializer serializer, String sectionName) throws IOException {
        if ("pack".equals(sectionName)) {
            return metadata;
        }
        return null;
    }

    @Override
    public BufferedImage getPackImage() {
        return imagemPack;
    }

    @Override
    public String getPackName() {
        return "TuboRapido:TexturasProcedurais";
    }

    // ============================================================
    // v22: DESENHO DO CORPO (aco escovado + canal recuada do duto)
    // ============================================================
    private int[] desenharCorpo(boolean ativo) {
        Tela t = new Tela(TAM, TAM);

        // 1) Aco escovado: cada coluna tem um brilho fixo (estrias verticais
        //    de metal polido) + leve degrade de cima pra baixo + grão fino
        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 7, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 42 + brilhoColuna + (TAM - 1 - y) / 3 + ruido(x, y, 7, 2);
                t.ponto(x, y, rgb(v, v + 4, v + 9));
            }
        }

        // 2) Contorno e bisel (luz vinda de cima/esquerda)
        t.moldura(0, 0, TAM, TAM, 0xFF0B0D11);
        t.hlinha(1, 14, 1, 0xFF68737F);
        t.vlinha(1, 2, 13, 0xFF5A6470);
        t.hlinha(1, 14, 14, 0xFF1F242B);
        t.vlinha(14, 2, 13, 0xFF1B2027);

        // 3) Vincos dos paineis (sombra com luz logo abaixo = ranhura)
        t.hlinha(1, 14, 5, 0xFF12161B);
        t.hlinha(1, 14, 6, 0xFF55606C);
        t.hlinha(1, 14, 10, 0xFF12161B);
        t.hlinha(1, 14, 11, 0xFF55606C);

        // 4) Rebites com brilho especular
        rebite(t, 2, 2); rebite(t, 12, 2); rebite(t, 2, 12); rebite(t, 12, 12);

        // 5) Duto central em CANAL RECUADO (6px: paredes + nucleo)
        for (int y = 1; y <= 14; y++) {
            t.ponto(5, y, 0xFF0A0D12);   // borda interna escura
            t.ponto(6, y, 0xFF151B22);   // parede do canal
            t.ponto(9, y, 0xFF151B22);   // parede do canal
            t.ponto(10, y, 0xFF0A0D12);  // borda interna escura
            if (ativo) {
                t.ponto(7, y, 0xFF35E0FF); // energizado: mais claro
                t.ponto(8, y, 0xFF17B0E2);
            } else {
                t.ponto(7, y, 0xFF2BCBF2); // ciano classico
                t.ponto(8, y, 0xFF0F9BD8);
            }
        }

        // 6) Especulares (pontos de luz "descendo" pelo duto)
        if (!ativo) {
            for (int y = 2; y <= 12; y += 4) {
                t.ponto(7, y, 0xFFC9F6FF);
                t.ponto(8, y + 2, 0xFF6FE3FF);
            }
        } else {
            // energizado: brilho mais denso + luz vazando nas paredes do canal
            for (int y = 1; y <= 14; y += 3) {
                t.ponto(7, y, 0xFFEAFAFF);
                t.ponto(8, y + 1, 0xFF9CE9FF);
                t.ponto(6, y + 1, 0xFF1E4A5C);
                t.ponto(9, y, 0xFF1E4A5C);
            }
        }

        return t.pixels();
    }

    // ============================================================
    // v22: DESENHO DOS BOCAIS (ENTRADA = VERMELHO, SAIDA = VERDE)
    // Soquete com bisel, placa radial, chevrons com ponta iluminada.
    // ============================================================
    private int[] desenharBocal(int corTema, boolean setasParaDentro, boolean overall) {
        Tela t = new Tela(TAM, TAM);
        int corEscura = escurecer(corTema, 0.38);
        int corClara = clarear(corTema, 0.55);

        // 1) Base de aco escovado (estrias verticais, mesma familia do corpo)
        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 11, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 36 + brilhoColuna + (TAM - 1 - y) / 4 + ruido(x, y, 11, 2);
                t.ponto(x, y, rgb(v, v + 3, v + 8));
            }
        }

        // 2) Soquete com bisel (luz de cima-esquerda, sombra embaixo-direita)
        t.moldura(0, 0, TAM, TAM, 0xFF0A0C10);
        t.hlinha(1, 14, 1, 0xFF5F6A76);
        t.vlinha(1, 2, 13, 0xFF525C68);
        t.hlinha(1, 14, 14, 0xFF171B21);
        t.vlinha(14, 2, 13, 0xFF141821);
        t.moldura(2, 2, 12, 12, 0xFF10141A);

        // 3) Placa interna com brilho RADIAL (centro mais claro = luz do nucleo)
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                int dist = Math.max(Math.abs(x - 7), Math.abs(y - 7)); // 0..4
                double centro = (4 - dist) / 8.0;                      // 0.5 no centro
                int base = misturar(0xFF14161B, corEscura, 0.30 + centro * 0.40);
                t.ponto(x, y, ajustar(base, ruido(x, y, 5, 3)));
            }
        }

        // 4) Chevrons de fluxo (a PONTA mais clara que a cauda = sensacao de 3D)
        for (int d = 0; d <= 3; d++) {
            int corSeta = (d == 0) ? corClara : ajustar(corTema, 34 - d * 10);
            if (setasParaDentro) {
                t.ponto(7 - d, 6 - d, corSeta); t.ponto(7 + d, 6 - d, corSeta);   // topo: aponta pra baixo
                t.ponto(7 - d, 9 + d, corSeta); t.ponto(7 + d, 9 + d, corSeta);   // base: aponta pra cima
                t.ponto(6 - d, 7 - d, corSeta); t.ponto(6 - d, 7 + d, corSeta);   // esq: aponta pra direita
                t.ponto(9 + d, 7 - d, corSeta); t.ponto(9 + d, 7 + d, corSeta);   // dir: aponta pra esquerda
            } else {
                t.ponto(7 - d, 3 + d, corSeta); t.ponto(7 + d, 3 + d, corSeta);   // topo: aponta pra fora
                t.ponto(7 - d, 12 - d, corSeta); t.ponto(7 + d, 12 - d, corSeta); // base: aponta pra fora
                t.ponto(3 + d, 7 - d, corSeta); t.ponto(3 + d, 7 + d, corSeta);   // esq: aponta pra fora
                t.ponto(12 - d, 7 - d, corSeta); t.ponto(12 - d, 7 + d, corSeta); // dir: aponta pra fora
            }
        }

        // 5) Nucleo brilhante
        t.retangulo(7, 7, 2, 2, corTema);
        t.ponto(7, 7, corClara);
        t.ponto(8, 8, corClara);

        // 6) Parafusos do soquete (acesos)
        t.ponto(2, 2, 0xFF848F9B); t.ponto(13, 2, 0xFF848F9B);
        t.ponto(2, 13, 0xFF848F9B); t.ponto(13, 13, 0xFF848F9B);

        if (overall) aplicarDetalhesOverall(t);
        return t.pixels();
    }

    private int[] desenharBocalDuplo(int corA, int corB, boolean overall) {
        Tela t = new Tela(TAM, TAM);
        int corEscuraA = escurecer(corA, 0.38);
        int corEscuraB = escurecer(corB, 0.38);
        int corClaraA = clarear(corA, 0.55);
        int corClaraB = clarear(corB, 0.55);

        // 1) Base de aco escovado
        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 13, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 36 + brilhoColuna + (TAM - 1 - y) / 4 + ruido(x, y, 13, 2);
                t.ponto(x, y, rgb(v, v + 3, v + 8));
            }
        }

        // 2) Soquete com bisel
        t.moldura(0, 0, TAM, TAM, 0xFF0A0C10);
        t.hlinha(1, 14, 1, 0xFF5F6A76);
        t.vlinha(1, 2, 13, 0xFF525C68);
        t.hlinha(1, 14, 14, 0xFF171B21);
        t.vlinha(14, 2, 13, 0xFF141821);
        t.moldura(2, 2, 12, 12, 0xFF10141A);

        // 3) Placa interna tingida com as duas cores (brilho radial)
        int tinta = misturar(corEscuraA, corEscuraB, 0.5);
        for (int y = 3; y <= 12; y++) {
            for (int x = 3; x <= 12; x++) {
                int dist = Math.max(Math.abs(x - 7), Math.abs(y - 7));
                double centro = (4 - dist) / 8.0;
                int base = misturar(0xFF14161B, tinta, 0.30 + centro * 0.40);
                t.ponto(x, y, ajustar(base, ruido(x, y, 5, 3)));
            }
        }

        // 4) Seta A (VERMELHO) PUXA: topo e esquerda apontam pra dentro
        //    Seta B (VERDE) EMPURRA: base e direita apontam pra fora
        //    (a ponta d=0 sempre mais clara = sensacao de 3D)
        for (int d = 0; d <= 3; d++) {
            int cA = (d == 0) ? corClaraA : ajustar(corA, 34 - d * 10);
            int cB = (d == 0) ? corClaraB : ajustar(corB, 34 - d * 10);
            t.ponto(7 - d, 6 - d, cA); t.ponto(7 + d, 6 - d, cA);     // topo: pra dentro (A)
            t.ponto(6 - d, 7 - d, cA); t.ponto(6 - d, 7 + d, cA);     // esq: pra dentro (A)
            t.ponto(7 - d, 12 - d, cB); t.ponto(7 + d, 12 - d, cB);   // base: pra fora (B)
            t.ponto(12 - d, 7 - d, cB); t.ponto(12 - d, 7 + d, cB);   // dir: pra fora (B)
        }

        // 5) Nucleo dividido (metade A, metade B)
        t.ponto(7, 7, corClaraA);
        t.ponto(7, 8, corA);
        t.ponto(8, 7, corB);
        t.ponto(8, 8, corClaraB);

        // 6) Parafusos acesos
        t.ponto(2, 2, 0xFF848F9B); t.ponto(13, 2, 0xFF848F9B);
        t.ponto(2, 13, 0xFF848F9B); t.ponto(13, 13, 0xFF848F9B);

        if (overall) aplicarDetalhesOverall(t);
        return t.pixels();
    }

    /** Detalhes dourados exclusivos dos bocais OVERALL (visual de "rede"). */
    private static void aplicarDetalhesOverall(Tela t) {
        int ouro = 0xFFE7B02F;
        int ouroEsc = 0xFF8A5E12;

        // Bracadeiras douradas nos 4 cantos
        t.ponto(1, 1, ouro);    t.ponto(2, 1, ouroEsc); t.ponto(1, 2, ouroEsc);
        t.ponto(13, 1, ouroEsc); t.ponto(14, 1, ouro);  t.ponto(14, 2, ouroEsc);
        t.ponto(1, 13, ouroEsc); t.ponto(1, 14, ouro);  t.ponto(2, 14, ouroEsc);
        t.ponto(14, 13, ouroEsc); t.ponto(13, 14, ouroEsc); t.ponto(14, 14, ouro);

        // Conectores de rede no meio das bordas
        t.ponto(7, 1, ouro);  t.ponto(8, 1, ouroEsc);
        t.ponto(7, 14, ouroEsc); t.ponto(8, 14, ouro);
        t.ponto(1, 7, ouro);  t.ponto(1, 8, ouroEsc);
        t.ponto(14, 7, ouroEsc); t.ponto(14, 8, ouro);
    }

    /** v15 - Icone do OmniCore: chip com nucleo dourado e trilhas cianas. */
    private int[] desenharIconeOmniCore() {
        Tela t = new Tela(TAM, TAM);

        // fundo de aco
        for (int y = 0; y < TAM; y++) {
            for (int x = 0; x < TAM; x++) {
                int v = 40 + (TAM - 1 - y) * 2 + ruido(x, y, 21, 3);
                t.ponto(x, y, rgb(v, v + 4, v + 9));
            }
        }
        // moldura do chip
        t.moldura(0, 0, TAM, TAM, 0xFF0B0D10);
        t.moldura(1, 1, 14, 14, 0xFF4C5661);

        // nucleo dourado 6x6
        t.retangulo(5, 5, 6, 6, 0xFFE7B02F);
        t.retangulo(5, 5, 6, 1, 0xFFFFD968);
        t.retangulo(5, 10, 6, 1, 0xFF8A5E12);
        t.retangulo(7, 7, 2, 2, 0xFFFFFFFF);

        // trilhas cianas (4 direcoes)
        for (int d = 1; d <= 3; d++) {
            t.ponto(7, 5 - d, 0xFF2BCBF2);
            t.ponto(8, 5 - d, 0xFF0F9BD8);
            t.ponto(7, 10 + d, 0xFF2BCBF2);
            t.ponto(8, 10 + d, 0xFF0F9BD8);
            t.ponto(5 - d, 7, 0xFF2BCBF2);
            t.ponto(5 - d, 8, 0xFF0F9BD8);
            t.ponto(10 + d, 7, 0xFF2BCBF2);
            t.ponto(10 + d, 8, 0xFF0F9BD8);
        }

        // pinos dourados nos cantos
        t.ponto(2, 2, 0xFFE7B02F);  t.ponto(13, 2, 0xFFE7B02F);
        t.ponto(2, 13, 0xFFE7B02F); t.ponto(13, 13, 0xFFE7B02F);
        t.ponto(7, 1, 0xFF8A5E12);  t.ponto(8, 1, 0xFF8A5E12);
        t.ponto(7, 14, 0xFF8A5E12); t.ponto(8, 14, 0xFF8A5E12);
        t.ponto(1, 7, 0xFF8A5E12);  t.ponto(1, 8, 0xFF8A5E12);
        t.ponto(14, 7, 0xFF8A5E12); t.ponto(14, 8, 0xFF8A5E12);

        return t.pixels();
    }

    /**
     * v21 - Icone da Omni Tool: SO a chave inglesa, com FUNDO TRANSPARENTE
     * (sem o quadradinho de aco atras). Um contorno escuro de 1px em volta
     * da forma inteira mantem a chave legivel em qualquer fundo (na mao, no
     * chao, no inventario criativo).
     */
    private int[] desenharIconeOmniTool() {
        Tela t = new Tela(TAM, TAM); // comeca 100% transparente (alpha 0)

        // contorno: a chave inteira "estampada" 8x ao redor (deslocada em
        // todas as direcoes) numa cor escura solida
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                pintarChave(t, dx, dy, 0xFF0A0D12);
            }
        }

        // a chave colorida por cima
        pintarChave(t, 0, 0, -1);

        return t.pixels();
    }

    /**
     * Desenha a chave inglesa diagonal. cor < 0 = versao colorida (tons de
     * metal + brilho ciano + pino dourado); cor >= 0 = silhueta uniforme
     * (usada pro contorno transparente).
     */
    private static void pintarChave(Tela t, int dx, int dy, int cor) {
        boolean colorida = cor < 0;

        // cabo diagonal (de baixo-esquerda pra cima-direita)
        for (int d = 0; d < 8; d++) {
            int x = 3 + d + dx;
            int y = 12 - d + dy;
            t.ponto(x, y, colorida ? 0xFF6E7884 : cor);
            t.ponto(x + 1, y, colorida ? 0xFF3A424B : cor);
            t.ponto(x, y + 1, colorida ? 0xFF262C33 : cor);
        }

        // cabeca: boca aberta em C (canto superior direito)
        t.retangulo(9 + dx, 1 + dy, 5, 2, colorida ? 0xFF9AA7B4 : cor);  // braco superior
        t.retangulo(9 + dx, 5 + dy, 5, 2, colorida ? 0xFF5C6672 : cor);  // braco inferior
        t.retangulo(9 + dx, 1 + dy, 1, 6, colorida ? 0xFF6E7884 : cor);  // dorso
        if (colorida) {
            t.ponto(13 + dx, 3 + dy, 0xFF262C33);   // sombra interna da boca
            t.ponto(13 + dx, 4 + dy, 0xFF262C33);

            // brilho ciano (identidade OmniPipe)
            t.ponto(11 + dx, 3 + dy, 0xFF2BCBF2);
            t.ponto(12 + dx, 4 + dy, 0xFF2BCBF2);
            t.ponto(4 + dx, 13 + dy, 0xFF2BCBF2);
            t.ponto(5 + dx, 12 + dy, 0xFF9CE9FF);

            // pino dourado na juncao cabo-cabeca
            t.ponto(10 + dx, 8 + dy, 0xFFE7B02F);
            t.ponto(11 + dx, 8 + dy, 0xFF8A5E12);
            t.ponto(2 + dx, 14 + dy, 0xFF8A5E12);
        }
    }

    private static void rebite(Tela t, int x, int y) {
        t.retangulo(x, y, 2, 2, 0xFF14181D);       // cova do rebite
        t.ponto(x, y, 0xFF7B8794);                  // brilho especular
        t.ponto(x + 1, y + 1, 0xFF2A2F36);          // sombra
    }

    // ============================================================
    // FERRAMENTAS DE PIXEL
    // ============================================================
    private static class Tela {
        private final int[] px;
        private final int largura;
        private final int altura;

        Tela(int largura, int altura) {
            this.largura = largura;
            this.altura = altura;
            this.px = new int[largura * altura];
        }

        void ponto(int x, int y, int cor) {
            if (x >= 0 && x < largura && y >= 0 && y < altura) px[y * largura + x] = cor;
        }

        void hlinha(int x1, int x2, int y, int cor) {
            for (int x = x1; x <= x2; x++) ponto(x, y, cor);
        }

        void vlinha(int x, int y1, int y2, int cor) {
            for (int y = y1; y <= y2; y++) ponto(x, y, cor);
        }

        void retangulo(int x, int y, int w, int h, int cor) {
            for (int j = y; j < y + h; j++) hlinha(x, x + w - 1, j, cor);
        }

        void moldura(int x, int y, int w, int h, int cor) {
            hlinha(x, x + w - 1, y, cor);
            hlinha(x, x + w - 1, y + h - 1, cor);
            vlinha(x, y, y + h - 1, cor);
            vlinha(x + w - 1, y, y + h - 1, cor);
        }

        int[] pixels() {
            return px;
        }
    }

    private static byte[] paraPNG(int[] pixels) {
        try {
            BufferedImage img = new BufferedImage(TAM, TAM, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, TAM, TAM, pixels, 0, TAM);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", bos);
            return bos.toByteArray();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    /** Ruido deterministico (texturas sempre identicas). */
    private static int ruido(int x, int y, int semente, int amplitude) {
        int h = x * 374761393 + y * 668265263 + semente * 1103515245;
        h ^= h >> 13;
        h *= 1274126177;
        h ^= h >> 16;
        int v = (h & 0xFF) % (amplitude * 2 + 1);
        return v - amplitude;
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    private static int escurecer(int cor, double fator) {
        int r = (cor >> 16) & 0xFF, g = (cor >> 8) & 0xFF, b = cor & 0xFF;
        return rgb((int) (r * fator), (int) (g * fator), (int) (b * fator));
    }

    private static int clarear(int cor, double fator) {
        int r = (cor >> 16) & 0xFF, g = (cor >> 8) & 0xFF, b = cor & 0xFF;
        return rgb((int) (r + (255 - r) * fator), (int) (g + (255 - g) * fator), (int) (b + (255 - b) * fator));
    }

    private static int misturar(int a, int b, double pesoB) {
        int ra = (a >> 16) & 0xFF, ga = (a >> 8) & 0xFF, ba = a & 0xFF;
        int rb = (b >> 16) & 0xFF, gb = (b >> 8) & 0xFF, bb = b & 0xFF;
        return rgb((int) (ra + (rb - ra) * pesoB), (int) (ga + (gb - ga) * pesoB), (int) (ba + (bb - ba) * pesoB));
    }

    private static int ajustar(int cor, int delta) {
        int r = (cor >> 16) & 0xFF, g = (cor >> 8) & 0xFF, b = cor & 0xFF;
        return rgb(r + delta, g + delta, b + delta);
    }
}
