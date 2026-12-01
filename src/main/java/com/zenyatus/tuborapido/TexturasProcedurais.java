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
 * PACOTE DE RECURSOS VIRTUAL 32x32 HD - OMNIPIPE ULTRA-TECH.
 * Gera em memoria todas as texturas procedurais deterministicas em 32x32:
 *  - corpo / corpo_ativo: titanio escovado escuro com canal de plasma ciano e micro-rebites
 *  - nucleo / nucleo_ativo: matriz energetica do reator central com cristal ciano + pinos ouro
 *  - anel / anel_overall: aneis de acoplamento mecanico e colares quanticos dourados
 *  - bocais (entrada/saida/duplo + variantes overall)
 *  - icones 32x32 do OmniCore e OmniCore Tool
 */
public class TexturasProcedurais implements IResourcePack {

    private static final int TAM = 32;
    private final Map<String, byte[]> texturas = new HashMap<String, byte[]>();
    private final Set<String> dominios = new HashSet<String>();
    private final BufferedImage imagemPack;
    private final PackMetadataSection metadata;

    public TexturasProcedurais() {
        dominios.add(TuboRapido.MODID);
        metadata = new PackMetadataSection(new ChatComponentText("OmniPipe Ultra-Tech 32x Procedural Textures"), 1);

        // ===== CORPO & REATOR CENTRAL (PADRAO + ATIVO) =====
        int[] corpoPadrao = desenharCorpo(false);
        int[] corpoAtivo = desenharCorpo(true);
        texturas.put("textures/blocks/tuboUniversal_corpo.png", paraPNG(corpoPadrao));
        texturas.put("textures/blocks/tuboUniversal_corpo_ativo.png", paraPNG(corpoAtivo));

        texturas.put("textures/blocks/tuboUniversal_nucleo.png", paraPNG(desenharNucleo(false)));
        texturas.put("textures/blocks/tuboUniversal_nucleo_ativo.png", paraPNG(desenharNucleo(true)));

        // ===== ANEIS DE ACOPLAMENTO (PADRAO + OVERALL DOURADO) =====
        texturas.put("textures/blocks/tuboUniversal_anel.png", paraPNG(desenharAnel(false)));
        texturas.put("textures/blocks/tuboUniversal_anel_overall.png", paraPNG(desenharAnel(true)));

        // ===== BOCAIS: ENTRADA = VERMELHO, SAIDA = VERDE =====
        texturas.put("textures/blocks/tuboUniversal_entrada.png",
                paraPNG(desenharBocal(0xFFFF4632, true, false)));
        texturas.put("textures/blocks/tuboUniversal_saida.png",
                paraPNG(desenharBocal(0xFF3CE85C, false, false)));
        texturas.put("textures/blocks/tuboUniversal_entrada_saida.png",
                paraPNG(desenharBocalDuplo(0xFFFF4632, 0xFF3CE85C, false)));

        // ===== BOCAIS OVERALL (COLAR QUANTICO DOURADO) =====
        texturas.put("textures/blocks/tuboUniversal_entrada_overall.png",
                paraPNG(desenharBocal(0xFFFF4632, true, true)));
        texturas.put("textures/blocks/tuboUniversal_saida_overall.png",
                paraPNG(desenharBocal(0xFF3CE85C, false, true)));
        texturas.put("textures/blocks/tuboUniversal_entrada_saida_overall.png",
                paraPNG(desenharBocalDuplo(0xFFFF4632, 0xFF3CE85C, true)));

        // ===== ITENS (32x32) =====
        texturas.put("textures/items/omniCore.png", paraPNG(desenharIconeOmniCore()));
        texturas.put("textures/items/omniCoreTool.png", paraPNG(desenharIconeOmniTool()));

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
    // CORPO 32x32 (TITANIO ESCOVADO + CANAL CENTRAL DE PLASMA)
    // ============================================================

    private int[] desenharCorpo(boolean ativo) {
        Tela t = new Tela(TAM, TAM);

        // 1) Base titanio escuro escovado
        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 7, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 34 + brilhoColuna + (TAM - 1 - y) / 5 + ruido(x, y, 7, 2);
                t.ponto(x, y, rgb(v, v + 5, v + 11));
            }
        }

        // 2) Moldura externa chanfrada e iluminacao direcional
        t.moldura(0, 0, TAM, TAM, 0xFF090C10);
        t.hlinha(1, TAM - 2, 1, 0xFF5D6A78);
        t.vlinha(1, 2, TAM - 3, 0xFF4F5A66);
        t.hlinha(1, TAM - 2, TAM - 2, 0xFF171C23);
        t.vlinha(TAM - 2, 2, TAM - 3, 0xFF141920);
        t.moldura(2, 2, TAM - 4, TAM - 4, 0xFF1B222B);

        // 3) Costelas / ranhuras horizontais usinadas
        for (int ry = 7; ry <= 24; ry += 8) {
            t.hlinha(2, TAM - 3, ry, 0xFF10151C);
            t.hlinha(2, TAM - 3, ry + 1, 0xFF444F5C);
        }

        // 4) Micro-rebites nos 4 cantos
        rebite(t, 4, 4);
        rebite(t, TAM - 7, 4);
        rebite(t, 4, TAM - 7);
        rebite(t, TAM - 7, TAM - 7);

        // 5) Canal central de plasma (x = 10..21)
        for (int y = 2; y <= TAM - 3; y++) {
            t.ponto(10, y, 0xFF070A0E);
            t.ponto(11, y, 0xFF101822);
            t.ponto(12, y, ativo ? 0xFF163D52 : 0xFF112633);
            t.ponto(19, y, ativo ? 0xFF163D52 : 0xFF112633);
            t.ponto(20, y, 0xFF101822);
            t.ponto(21, y, 0xFF070A0E);

            int baseEsq = ativo ? 0xFF28D8FF : 0xFF16A8D8;
            int baseCentro = ativo ? 0xFFC8F7FF : 0xFF4CE0FF;
            int baseDir = ativo ? 0xFF20C0F0 : 0xFF118BB8;

            t.ponto(13, y, baseEsq);
            t.ponto(14, y, ativo ? 0xFF7BEBFF : 0xFF2ECBF2);
            t.ponto(15, y, baseCentro);
            t.ponto(16, y, baseCentro);
            t.ponto(17, y, ativo ? 0xFF7BEBFF : 0xFF26BAE6);
            t.ponto(18, y, baseDir);
        }

        // 6) Pulsos energeticos e travas ao longo do canal
        for (int y = 3; y <= TAM - 4; y += 6) {
            t.hlinha(13, 18, y, ativo ? 0xFFFFFFFF : 0xFF9CE9FF);
            t.hlinha(13, 18, y + 1, ativo ? 0xFFB8F5FF : 0xFF6ADFF8);
            if (ativo) {
                t.ponto(11, y, 0xFF247896);
                t.ponto(20, y, 0xFF247896);
            }
        }
        // Pequenas presilhas metalicas cruzando o duto
        for (int py = 8; py <= 23; py += 15) {
            t.hlinha(11, 20, py, 0xFF202833);
            t.hlinha(12, 19, py + 1, 0xFF4E5B69);
        }

        return t.pixels();
    }

    // ============================================================
    // NUCLEO 32x32 (REATOR CENTRAL DE PLASMA QUANTICO)
    // ============================================================

    private int[] desenharNucleo(boolean ativo) {
        Tela t = new Tela(TAM, TAM);

        for (int y = 0; y < TAM; y++) {
            for (int x = 0; x < TAM; x++) {
                int dx = Math.abs(x * 2 - (TAM - 1)); // 1..31
                int dy = Math.abs(y * 2 - (TAM - 1));
                int distCheb = Math.max(dx, dy);
                int distManh = dx + dy;

                if (distCheb >= 27) {
                    // Moldura externa escura de titanio
                    int v = 22 + ruido(x, y, 17, 3);
                    t.ponto(x, y, rgb(v, v + 4, v + 9));
                } else if (distManh <= (ativo ? 18 : 14)) {
                    // Cristal de plasma interno
                    double k = 1.0 - (distManh / (ativo ? 19.0 : 15.0));
                    int base = ativo ? 0xFF1BB8E8 : 0xFF0D7CA8;
                    int claro = ativo ? 0xFFFFFFFF : 0xFFBDF4FF;
                    t.ponto(x, y, misturar(base, claro, k * 0.88));
                } else {
                    // Camara escura com circuito radial
                    int v = 14 + (27 - distCheb) / 2 + ruido(x, y, 19, 2);
                    int cor = rgb(v, v + 8, v + 16);
                    if (dx <= 2 || dy <= 2 || Math.abs(dx - dy) <= 1) {
                        cor = ativo ? 0xFF39DCFF : 0xFF198AB3;
                    }
                    t.ponto(x, y, cor);
                }
            }
        }

        // Borda chanfrada
        t.moldura(0, 0, TAM, TAM, 0xFF07090D);
        t.hlinha(1, TAM - 2, 1, 0xFF5C6876);
        t.vlinha(1, 2, TAM - 3, 0xFF4D5763);
        t.moldura(2, 2, TAM - 4, TAM - 4, 0xFF0E141B);

        // Pinos dourados de alta condutividade nos 4 cantos
        t.retangulo(3, 3, 3, 3, ativo ? 0xFFFFD86A : 0xFFE7B02F);
        t.retangulo(TAM - 6, 3, 3, 3, ativo ? 0xFFFFD86A : 0xFFE7B02F);
        t.retangulo(3, TAM - 6, 3, 3, ativo ? 0xFFFFD86A : 0xFFE7B02F);
        t.retangulo(TAM - 6, TAM - 6, 3, 3, ativo ? 0xFFFFD86A : 0xFFE7B02F);
        t.ponto(4, 4, 0xFFFFFFFF);
        t.ponto(TAM - 5, 4, 0xFFFFFFFF);

        // Nucleo incandescente central 4x4
        t.retangulo(14, 14, 4, 4, ativo ? 0xFFFFFFFF : 0xFFC7F7FF);
        if (ativo) {
            t.retangulo(15, 15, 2, 2, 0xFFFFFFFF);
        }

        return t.pixels();
    }

    // ============================================================
    // ANEL DE ACOPLAMENTO 32x32 (PADRAO OU OVERALL DOURADO)
    // ============================================================

    private int[] desenharAnel(boolean overall) {
        Tela t = new Tela(TAM, TAM);

        for (int y = 0; y < TAM; y++) {
            for (int x = 0; x < TAM; x++) {
                int brilho = ruido(x, 0, 29, 4) + (TAM - 1 - y) / 4;
                int v = 46 + brilho + ruido(x, y, 31, 2);
                t.ponto(x, y, rgb(v, v + 5, v + 10));
            }
        }

        // Sulcos e nervuras de travamento
        t.moldura(0, 0, TAM, TAM, 0xFF0A0D12);
        t.hlinha(1, TAM - 2, 1, 0xFF7D8B99);
        t.hlinha(1, TAM - 2, 2, 0xFF626F7D);
        t.hlinha(1, TAM - 2, TAM - 2, 0xFF171C23);

        // Faixa central rebaixada
        t.retangulo(1, 10, TAM - 2, 12, 0xFF151B24);
        t.hlinha(1, TAM - 2, 10, 0xFF0A0D12);
        t.hlinha(1, TAM - 2, 21, 0xFF4F5B68);

        int corLED = overall ? 0xFFFFD257 : 0xFF2BCBF2;
        int corLEDClaro = overall ? 0xFFFFF0A8 : 0xFFA8F1FF;
        int corTrilha = overall ? 0xFFB88318 : 0xFF167B9E;

        // Trilha luminosa ao redor do colar
        t.hlinha(2, TAM - 3, 14, corTrilha);
        t.hlinha(2, TAM - 3, 15, corLED);
        t.hlinha(2, TAM - 3, 16, corLEDClaro);
        t.hlinha(2, TAM - 3, 17, corTrilha);

        // Travas verticais e micro-LEDs
        for (int rx = 3; rx <= TAM - 5; rx += 7) {
            t.retangulo(rx, 4, 3, 5, 0xFF28313C);
            t.retangulo(rx, TAM - 9, 3, 5, 0xFF28313C);
            t.ponto(rx + 1, 6, corLED);
            t.ponto(rx + 1, TAM - 7, corLED);
            t.retangulo(rx, 13, 3, 6, overall ? 0xFFE7B02F : 0xFF4A5663);
            t.ponto(rx + 1, 15, corLEDClaro);
        }

        return t.pixels();
    }

    // ============================================================
    // BOCAIS 32x32 (ENTRADA = VERMELHO, SAIDA = VERDE)
    // ============================================================

    private int[] desenharBocal(int corTema, boolean setasParaDentro, boolean overall) {
        Tela t = new Tela(TAM, TAM);
        int corEscura = escurecer(corTema, 0.34);
        int corMedia = escurecer(corTema, 0.72);
        int corClara = clarear(corTema, 0.62);

        // 1) Base aco titanio escovado
        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 11, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 32 + brilhoColuna + (TAM - 1 - y) / 5 + ruido(x, y, 11, 2);
                t.ponto(x, y, rgb(v, v + 4, v + 9));
            }
        }

        // 2) Soquete externo chanfrado
        t.moldura(0, 0, TAM, TAM, 0xFF080A0E);
        t.hlinha(1, TAM - 2, 1, 0xFF667280);
        t.vlinha(1, 2, TAM - 3, 0xFF56616E);
        t.hlinha(1, TAM - 2, TAM - 2, 0xFF141820);
        t.vlinha(TAM - 2, 2, TAM - 3, 0xFF11151B);
        t.moldura(3, 3, TAM - 6, TAM - 6, 0xFF0C1016);
        t.moldura(4, 4, TAM - 8, TAM - 8, 0xFF28323D);

        // 3) Placa interna radial
        for (int y = 5; y <= TAM - 6; y++) {
            for (int x = 5; x <= TAM - 6; x++) {
                int dist = Math.max(Math.abs(x * 2 - 31), Math.abs(y * 2 - 31)) / 2;
                double centro = Math.max(0.0, (11.0 - dist) / 11.0);
                int base = misturar(0xFF10141A, corEscura, 0.25 + centro * 0.55);
                t.ponto(x, y, ajustar(base, ruido(x, y, 5, 3)));
            }
        }

        // 4) Chevrons 3D nitidos em 32x32
        for (int d = 0; d <= 5; d++) {
            int corSeta = (d <= 1) ? corClara : (d <= 3 ? corTema : corMedia);
            if (setasParaDentro) {
                // topo -> baixo
                t.ponto(15 - d, 11 - d, corSeta); t.ponto(16 + d, 11 - d, corSeta);
                t.ponto(15 - d, 12 - d, corSeta); t.ponto(16 + d, 12 - d, corSeta);
                // base -> cima
                t.ponto(15 - d, 20 + d, corSeta); t.ponto(16 + d, 20 + d, corSeta);
                t.ponto(15 - d, 19 + d, corSeta); t.ponto(16 + d, 19 + d, corSeta);
                // esq -> dir
                t.ponto(11 - d, 15 - d, corSeta); t.ponto(11 - d, 16 + d, corSeta);
                t.ponto(12 - d, 15 - d, corSeta); t.ponto(12 - d, 16 + d, corSeta);
                // dir -> esq
                t.ponto(20 + d, 15 - d, corSeta); t.ponto(20 + d, 16 + d, corSeta);
                t.ponto(19 + d, 15 - d, corSeta); t.ponto(19 + d, 16 + d, corSeta);
            } else {
                // topo -> fora
                t.ponto(15 - d, 6 + d, corSeta); t.ponto(16 + d, 6 + d, corSeta);
                t.ponto(15 - d, 7 + d, corSeta); t.ponto(16 + d, 7 + d, corSeta);
                // base -> fora
                t.ponto(15 - d, 25 - d, corSeta); t.ponto(16 + d, 25 - d, corSeta);
                t.ponto(15 - d, 24 - d, corSeta); t.ponto(16 + d, 24 - d, corSeta);
                // esq -> fora
                t.ponto(6 + d, 15 - d, corSeta); t.ponto(6 + d, 16 + d, corSeta);
                t.ponto(7 + d, 15 - d, corSeta); t.ponto(7 + d, 16 + d, corSeta);
                // dir -> fora
                t.ponto(25 - d, 15 - d, corSeta); t.ponto(25 - d, 16 + d, corSeta);
                t.ponto(24 - d, 15 - d, corSeta); t.ponto(24 - d, 16 + d, corSeta);
            }
        }

        // 5) Nucleo central brilhante
        t.retangulo(14, 14, 4, 4, corTema);
        t.retangulo(15, 15, 2, 2, corClara);

        // 6) Parafusos sextavados nos cantos
        rebite(t, 4, 4);
        rebite(t, TAM - 7, 4);
        rebite(t, 4, TAM - 7);
        rebite(t, TAM - 7, TAM - 7);

        if (overall) aplicarDetalhesOverall(t);
        return t.pixels();
    }

    private int[] desenharBocalDuplo(int corA, int corB, boolean overall) {
        Tela t = new Tela(TAM, TAM);
        int corEscuraA = escurecer(corA, 0.35);
        int corEscuraB = escurecer(corB, 0.35);
        int corClaraA = clarear(corA, 0.60);
        int corClaraB = clarear(corB, 0.60);

        for (int x = 0; x < TAM; x++) {
            int brilhoColuna = ruido(x, 0, 13, 4);
            for (int y = 0; y < TAM; y++) {
                int v = 32 + brilhoColuna + (TAM - 1 - y) / 5 + ruido(x, y, 13, 2);
                t.ponto(x, y, rgb(v, v + 4, v + 9));
            }
        }

        t.moldura(0, 0, TAM, TAM, 0xFF080A0E);
        t.hlinha(1, TAM - 2, 1, 0xFF667280);
        t.vlinha(1, 2, TAM - 3, 0xFF56616E);
        t.hlinha(1, TAM - 2, TAM - 2, 0xFF141820);
        t.vlinha(TAM - 2, 2, TAM - 3, 0xFF11151B);
        t.moldura(3, 3, TAM - 6, TAM - 6, 0xFF0C1016);
        t.moldura(4, 4, TAM - 8, TAM - 8, 0xFF28323D);

        int tinta = misturar(corEscuraA, corEscuraB, 0.5);
        for (int y = 5; y <= TAM - 6; y++) {
            for (int x = 5; x <= TAM - 6; x++) {
                int dist = Math.max(Math.abs(x * 2 - 31), Math.abs(y * 2 - 31)) / 2;
                double centro = Math.max(0.0, (11.0 - dist) / 11.0);
                int base = misturar(0xFF10141A, tinta, 0.25 + centro * 0.50);
                t.ponto(x, y, ajustar(base, ruido(x, y, 5, 3)));
            }
        }

        for (int d = 0; d <= 5; d++) {
            int cA = (d <= 1) ? corClaraA : ajustar(corA, 32 - d * 8);
            int cB = (d <= 1) ? corClaraB : ajustar(corB, 32 - d * 8);
            // A puxa (topo e esquerda)
            t.ponto(15 - d, 11 - d, cA); t.ponto(16 + d, 11 - d, cA);
            t.ponto(11 - d, 15 - d, cA); t.ponto(11 - d, 16 + d, cA);
            // B empurra (base e direita)
            t.ponto(15 - d, 25 - d, cB); t.ponto(16 + d, 25 - d, cB);
            t.ponto(25 - d, 15 - d, cB); t.ponto(25 - d, 16 + d, cB);
        }

        t.retangulo(14, 14, 2, 4, corA);
        t.retangulo(16, 14, 2, 4, corB);
        t.ponto(14, 15, corClaraA);
        t.ponto(17, 16, corClaraB);

        rebite(t, 4, 4);
        rebite(t, TAM - 7, 4);
        rebite(t, 4, TAM - 7);
        rebite(t, TAM - 7, TAM - 7);

        if (overall) aplicarDetalhesOverall(t);
        return t.pixels();
    }

    /** Bracadeiras quanticas douradas e trilhas de rede nos bocais OVERALL. */
    private static void aplicarDetalhesOverall(Tela t) {
        int ouro = 0xFFFFCF4A;
        int ouroMed = 0xFFE7B02F;
        int ouroEsc = 0xFF8A5E12;

        // 4 cantos em L dourado
        t.retangulo(2, 2, 5, 2, ouroMed); t.retangulo(2, 2, 2, 5, ouroMed); t.ponto(2, 2, ouro);
        t.retangulo(TAM - 7, 2, 5, 2, ouroMed); t.retangulo(TAM - 4, 2, 2, 5, ouroMed); t.ponto(TAM - 3, 2, ouro);
        t.retangulo(2, TAM - 4, 5, 2, ouroMed); t.retangulo(2, TAM - 7, 2, 5, ouroMed); t.ponto(2, TAM - 3, ouro);
        t.retangulo(TAM - 7, TAM - 4, 5, 2, ouroMed); t.retangulo(TAM - 4, TAM - 7, 2, 5, ouroMed); t.ponto(TAM - 3, TAM - 3, ouro);

        // Conectores centrais nas 4 bordas
        t.retangulo(14, 1, 4, 2, ouro); t.hlinha(14, 17, 3, ouroEsc);
        t.retangulo(14, TAM - 3, 4, 2, ouro); t.hlinha(14, 17, TAM - 4, ouroEsc);
        t.retangulo(1, 14, 2, 4, ouro); t.vlinha(3, 14, 17, ouroEsc);
        t.retangulo(TAM - 3, 14, 2, 4, ouro); t.vlinha(TAM - 4, 14, 17, ouroEsc);
    }

    // ============================================================
    // ICONES 32x32: OMNICORE & OMNICORE TOOL
    // ============================================================

    private int[] desenharIconeOmniCore() {
        Tela t = new Tela(TAM, TAM);

        for (int y = 0; y < TAM; y++) {
            for (int x = 0; x < TAM; x++) {
                int v = 28 + (TAM - 1 - y) + ruido(x, y, 21, 3);
                t.ponto(x, y, rgb(v, v + 5, v + 12));
            }
        }

        t.moldura(1, 1, TAM - 2, TAM - 2, 0xFF090C10);
        t.moldura(2, 2, TAM - 4, TAM - 4, 0xFF4C5866);
        t.moldura(4, 4, TAM - 8, TAM - 8, 0xFF141B24);

        // Trilhas quanticas cianas (4 direcoes)
        for (int d = 4; d <= 10; d++) {
            t.hlinha(14, 17, d, (d % 2 == 0) ? 0xFF2BCBF2 : 0xFF1398C8);
            t.hlinha(14, 17, TAM - 1 - d, (d % 2 == 0) ? 0xFF2BCBF2 : 0xFF1398C8);
            t.vlinha(d, 14, 17, (d % 2 == 0) ? 0xFF2BCBF2 : 0xFF1398C8);
            t.vlinha(TAM - 1 - d, 14, 17, (d % 2 == 0) ? 0xFF2BCBF2 : 0xFF1398C8);
        }

        // Nucleo processador dourado 12x12
        t.retangulo(10, 10, 12, 12, 0xFFE7B02F);
        t.hlinha(10, 21, 10, 0xFFFFE07A);
        t.vlinha(10, 10, 21, 0xFFFFD15C);
        t.hlinha(10, 21, 21, 0xFF8A5E12);
        t.vlinha(21, 10, 21, 0xFF8A5E12);
        t.moldura(12, 12, 8, 8, 0xFF101820);
        t.retangulo(13, 13, 6, 6, 0xFF2BCBF2);
        t.retangulo(14, 14, 4, 4, 0xFFB8F5FF);
        t.retangulo(15, 15, 2, 2, 0xFFFFFFFF);

        // Pinos dourados nas 4 bordas
        for (int p = 7; p <= 23; p += 4) {
            t.retangulo(p, 1, 2, 2, 0xFFE7B02F);
            t.retangulo(p, TAM - 3, 2, 2, 0xFFE7B02F);
            t.retangulo(1, p, 2, 2, 0xFFE7B02F);
            t.retangulo(TAM - 3, p, 2, 2, 0xFFE7B02F);
        }

        return t.pixels();
    }

    private int[] desenharIconeOmniTool() {
        Tela t = new Tela(TAM, TAM);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                pintarChave32(t, dx, dy, 0xFF080B10);
            }
        }
        pintarChave32(t, 0, 0, -1);
        return t.pixels();
    }

    private static void pintarChave32(Tela t, int dx, int dy, int cor) {
        boolean colorida = cor < 0;

        // Cabo diagonal (baixo-esquerda -> cima-direita)
        for (int d = 0; d < 15; d++) {
            int x = 5 + d + dx;
            int y = 25 - d + dy;
            t.retangulo(x, y, 3, 3, colorida ? 0xFF47525E : cor);
            if (colorida) {
                t.ponto(x, y, 0xFF8492A0);
                t.ponto(x + 1, y + 1, (d % 3 == 0) ? 0xFF2BCBF2 : 0xFF5D6A78);
                t.ponto(x + 2, y + 2, 0xFF252B33);
            }
        }

        // Punho reforcado na base
        t.retangulo(3 + dx, 24 + dy, 5, 5, colorida ? 0xFF2B333D : cor);
        if (colorida) {
            t.moldura(3 + dx, 24 + dy, 5, 5, 0xFF6B7785);
            t.retangulo(4 + dx, 25 + dy, 3, 3, 0xFF2BCBF2);
            t.ponto(5 + dx, 26 + dy, 0xFFC7F7FF);
        }

        // Cabeca da chave em C
        t.retangulo(18 + dx, 3 + dy, 9, 4, colorida ? 0xFFA2B0BE : cor);
        t.retangulo(18 + dx, 11 + dy, 9, 4, colorida ? 0xFF5E6975 : cor);
        t.retangulo(17 + dx, 3 + dy, 4, 12, colorida ? 0xFF778492 : cor);
        if (colorida) {
            t.hlinha(18 + dx, 26 + dx, 3 + dy, 0xFFD0DCE6);
            t.retangulo(21 + dx, 7 + dy, 5, 4, 0xFF141B24);
            t.retangulo(22 + dx, 8 + dy, 3, 2, 0xFF2BCBF2);
            // Pino dourado na juncao
            t.retangulo(18 + dx, 13 + dy, 3, 3, 0xFFE7B02F);
            t.ponto(19 + dx, 14 + dy, 0xFFFFF0A8);
        }
    }

    private static void rebite(Tela t, int x, int y) {
        t.retangulo(x, y, 3, 3, 0xFF12161C);
        t.ponto(x, y, 0xFF8C99A6);
        t.ponto(x + 1, y, 0xFF697582);
        t.ponto(x, y + 1, 0xFF697582);
        t.ponto(x + 1, y + 1, 0xFF3E4752);
        t.ponto(x + 2, y + 2, 0xFF21262D);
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