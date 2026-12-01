package com.zenyatus.tuborapido;

import cpw.mods.fml.common.ObfuscationReflectionHelper;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Ponte client-only. Nunca e carregada num servidor dedicado.
 *
 * v22: PISCA-PISCA DO LOCALIZADOR, reescrito por completo. A v21 desenhava
 * pilares de luz de 256 blocos e ligava/desligava o FOG e o LINE_SMOOTH do
 * OpenGL — estados globais que o resto do jogo nao espera ver alterados no
 * meio do frame (pior ainda com Optifine), e o resultado era a TELA INTEIRA
 * piscando corrompida a cada ciclo, em vez de so o bocal.
 *
 * Agora e o padrao canonico de highlight do 1.7.10 (o mesmo que o proprio
 * jogo usa pra desenhar o contorno preto do bloco que voce mira):
 * so a SILHUETA do bocal — caixa wireframe ciano + brilho translucido
 * pulsando — SEM depth test (da pra ver atraves de parede e terreno),
 * SEM mexer em fog, e restaurando cada estado que tocou. A caixa cresce
 * um pouquinho conforme a distancia pra continuar visivel de longe.
 * Duracao do piscar: 5s pertinho, ate 20s a 1000+ blocos de distancia.
 */
public class HookCliente {

    @SuppressWarnings("unchecked")
    public static void registrarTexturasProcedurais() {
        try {
            List<IResourcePack> packs = ObfuscationReflectionHelper.getPrivateValue(
                    Minecraft.class, Minecraft.getMinecraft(),
                    "defaultResourcePacks", "field_110449_ao");
            packs.add(new TexturasProcedurais());
        } catch (Throwable t) {
            System.out.println("[OmniPipe] Nao consegui registrar as texturas procedurais: " + t);
        }
    }

    /** Registra o renderizador do pisca-pisca (chamado no init, so no client). */
    public static void registrarEfeitos() {
        MinecraftForge.EVENT_BUS.register(new HookCliente());
    }

    // ============================================================
    // PISCA-PISCA DO LOCALIZADOR DE TUNEIS
    // ============================================================
    private static class AlvoPiscante {
        final int dim;
        final double x, y, z;
        final long fimMs;

        AlvoPiscante(int dim, double x, double y, double z, long fimMs) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.fimMs = fimMs;
        }
    }

    private static final List<AlvoPiscante> ALVOS = new ArrayList<AlvoPiscante>();

    /**
     * Faz todos os bocais da lista piscarem. A duracao de cada um depende de
     * quao longe voce esta dele: 5 segundos do lado ate 20 segundos a 1000+
     * blocos de distancia (linear). Boca em outra dimensao: 20 segundos.
     * Assinatura inalterada — e exatamente isto que a GUI chama.
     */
    public static void piscarBocais(List<TileEntityTuboUniversal.BocalTunel> bocais) {
        Minecraft mc = Minecraft.getMinecraft();
        if (bocais == null || bocais.isEmpty() || mc.thePlayer == null) return;

        long agora = System.currentTimeMillis();
        for (int i = 0; i < bocais.size(); i++) {
            TileEntityTuboUniversal.BocalTunel b = bocais.get(i);
            long durMs;
            if (mc.thePlayer.dimension == b.dim) {
                double dx = mc.thePlayer.posX - (b.x + 0.5);
                double dy = mc.thePlayer.posY - (b.y + 0.5);
                double dz = mc.thePlayer.posZ - (b.z + 0.5);
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double fator = Math.min(dist / 1000.0, 1.0);
                durMs = 5000L + (long) (15000.0 * fator);
            } else {
                durMs = 20000L; // outra dimensao: tempo maximo
            }
            ALVOS.add(new AlvoPiscante(b.dim, b.x, b.y, b.z, agora + durMs));
        }

        // teto de sanidade (nunca deveria chegar nem perto)
        while (ALVOS.size() > 128) {
            ALVOS.remove(0);
        }
    }

    @SubscribeEvent
    public void aoRenderizarMundo(RenderWorldLastEvent ev) {
        if (ALVOS.isEmpty()) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            ALVOS.clear();
            return;
        }

        long agora = System.currentTimeMillis();
        Iterator<AlvoPiscante> it = ALVOS.iterator();
        while (it.hasNext()) {
            if (it.next().fimMs <= agora) it.remove();
        }
        if (ALVOS.isEmpty()) return;

        // so desenha os alvos da dimensao em que o jogador esta
        int dimPlayer = mc.thePlayer.dimension;
        boolean algumVisivel = false;
        for (int i = 0; i < ALVOS.size(); i++) {
            if (ALVOS.get(i).dim == dimPlayer) {
                algumVisivel = true;
                break;
            }
        }
        if (!algumVisivel) return;

        // piscar: ~0.3s ligado / ~0.3s desligado
        if ((agora / 300L) % 2L != 0L) return;

        Entity cam = (mc.renderViewEntity != null) ? mc.renderViewEntity : mc.thePlayer;
        double ex = cam.lastTickPosX + (cam.posX - cam.lastTickPosX) * ev.partialTicks;
        double ey = cam.lastTickPosY + (cam.posY - cam.lastTickPosY) * ev.partialTicks;
        double ez = cam.lastTickPosZ + (cam.posZ - cam.lastTickPosZ) * ev.partialTicks;

        // brilho "respirando" durante a fase ligada (~1 ciclo a cada 0.6s)
        double pulso = 0.70 + 0.30 * Math.sin(agora * 0.010);
        int alphaGlow = (int) (55 + 35 * pulso);
        int alphaLinha = (int) (140 + 115 * pulso);

        // ===== ESTADO GL MINIMO (mesmo padrao do drawSelectionBox do jogo) =====
        GL11.glPushMatrix();
        GL11.glTranslated(-ex, -ey, -ez);          // daqui pra baixo: coordenadas de mundo
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);        // visivel mesmo atras de parede/terreno
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);  // SRC_ALPHA / ONE_MINUS_SRC_ALPHA
        GL11.glDepthMask(false);

        Tessellator t = Tessellator.instance;

        // ===== BRILHO TRANSLUCIDO (as 6 faces da caixa envolvendo o bocal) =====
        GL11.glDisable(GL11.GL_CULL_FACE);
        t.startDrawingQuads();
        for (int i = 0; i < ALVOS.size(); i++) {
            AlvoPiscante a = ALVOS.get(i);
            if (a.dim != dimPlayer) continue;

            t.setColorRGBA(43, 203, 242, alphaGlow);
            double[] c = caixaDoBocal(mc, a);
            double x0 = c[0], y0 = c[1], z0 = c[2];
            double x1 = c[3], y1 = c[4], z1 = c[5];

            // face z-
            t.addVertex(x0, y0, z0); t.addVertex(x1, y0, z0); t.addVertex(x1, y1, z0); t.addVertex(x0, y1, z0);
            // face z+
            t.addVertex(x0, y0, z1); t.addVertex(x1, y0, z1); t.addVertex(x1, y1, z1); t.addVertex(x0, y1, z1);
            // face x-
            t.addVertex(x0, y0, z0); t.addVertex(x0, y0, z1); t.addVertex(x0, y1, z1); t.addVertex(x0, y1, z0);
            // face x+
            t.addVertex(x1, y0, z0); t.addVertex(x1, y0, z1); t.addVertex(x1, y1, z1); t.addVertex(x1, y1, z0);
            // face y-
            t.addVertex(x0, y0, z0); t.addVertex(x1, y0, z0); t.addVertex(x1, y0, z1); t.addVertex(x0, y0, z1);
            // face y+
            t.addVertex(x0, y1, z0); t.addVertex(x1, y1, z0); t.addVertex(x1, y1, z1); t.addVertex(x0, y1, z1);
        }
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);

        // ===== SILHUETA (as 12 arestas da caixa, linha grossa ciano claro) =====
        GL11.glLineWidth(2.5F);
        t.startDrawing(GL11.GL_LINES);
        for (int i = 0; i < ALVOS.size(); i++) {
            AlvoPiscante a = ALVOS.get(i);
            if (a.dim != dimPlayer) continue;

            t.setColorRGBA(160, 247, 255, alphaLinha);
            double[] c = caixaDoBocal(mc, a);
            double x0 = c[0], y0 = c[1], z0 = c[2];
            double x1 = c[3], y1 = c[4], z1 = c[5];

            // 4 arestas verticais
            t.addVertex(x0, y0, z0); t.addVertex(x0, y1, z0);
            t.addVertex(x1, y0, z0); t.addVertex(x1, y1, z0);
            t.addVertex(x0, y0, z1); t.addVertex(x0, y1, z1);
            t.addVertex(x1, y0, z1); t.addVertex(x1, y1, z1);
            // 4 arestas da base
            t.addVertex(x0, y0, z0); t.addVertex(x1, y0, z0);
            t.addVertex(x0, y0, z1); t.addVertex(x1, y0, z1);
            t.addVertex(x0, y0, z0); t.addVertex(x0, y0, z1);
            t.addVertex(x1, y0, z0); t.addVertex(x1, y0, z1);
            // 4 arestas do topo
            t.addVertex(x0, y1, z0); t.addVertex(x1, y1, z0);
            t.addVertex(x0, y1, z1); t.addVertex(x1, y1, z1);
            t.addVertex(x0, y1, z0); t.addVertex(x0, y1, z1);
            t.addVertex(x1, y1, z0); t.addVertex(x1, y1, z1);
        }
        t.draw();
        GL11.glLineWidth(1.0F);

        // ===== RESTAURA EXATAMENTE O QUE MEXEU, NADA ALEM DISSO =====
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    /**
     * Caixa ao redor do bocal. Rentinha quando voce esta perto (a silhueta
     * do proprio bocal) e vai crescendo devagar conforme a distancia, ate
     * ~5 blocos — pra continuar aparecendo no horizonte quando o tunel
     * esta longe. Nunca vira um "pilar gigante": e so a moldura do bocal.
     */
    private static double[] caixaDoBocal(Minecraft mc, AlvoPiscante a) {
        double dx = (a.x + 0.5) - mc.thePlayer.posX;
        double dy = (a.y + 0.5) - mc.thePlayer.posY;
        double dz = (a.z + 0.5) - mc.thePlayer.posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double m = 0.06 + Math.min(dist / 160.0, 1.94);
        return new double[] {
            a.x - m, a.y - m, a.z - m,
            a.x + 1.0 + m, a.y + 1.0 + m, a.z + 1.0 + m
        };
    }
}
