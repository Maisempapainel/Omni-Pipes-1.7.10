
package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.EnumChatFormatting;

import com.zenyatus.tuborapido.network.PacketStatsPedido;
import com.zenyatus.tuborapido.network.PacketStatsResposta;
import com.zenyatus.tuborapido.network.PacketToggleTipo;
import com.zenyatus.tuborapido.network.PacketTunnel;

/**
 * v15 - OmniCore Terminal: painel de controle da rede.
 * Throughput ao vivo, grafico de 60 segundos, tuneis, toggles remotos,
 * minimapa da area ativa. 1 pacote pequeno por segundo (so com GUI aberta).
 * v19: o tunel agora mostra o NOME (pode ter letras) e e privado por jogador.
 */
@SideOnly(Side.CLIENT)
public class GuiOmniCore extends GuiContainer {

    /** v23: nome da metrica no idioma do jogo. */
    private static String nomeMetrica(int i) {
        switch (i) {
            case 0: return Lingua.t("Itens/t", "Items/t");
            case 1: return Lingua.t("Liquido mB/t", "Liquid mB/t");
            case 2: return Lingua.t("Gas/t", "Gas/t");
            case 3: return "RF/t";
            case 4: return "EU/t";
            case 5: return "J/t";
            default: return Lingua.t("Calor/t", "Heat/t");
        }
    }
    private static final int NUM_METRICAS = 7;

    // historico de 60s por metrica (client-side, 7 x 60 longs = nada de RAM)
    private static final long[][] historico = new long[NUM_METRICAS][60];
    private static int histIdx = 0;
    private static boolean histCheio = false;

    private final TileEntityTuboUniversal tubo;
    private int metricaSelecionada = 3; // RF/t por padrao
    private int ticksContados = 0;

    private GuiButton botaoMetrica;

    public GuiOmniCore(TileEntityTuboUniversal te) {
        super(new ContainerOmniCore());
        this.tubo = te;
        this.xSize = 248;
        this.ySize = 200;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        this.botaoMetrica = new GuiButton(10, k + 6, l + 176, 110, 18,
                Lingua.t("GRAFICO: ", "GRAPH: ") + nomeMetrica(metricaSelecionada));
        this.buttonList.add(this.botaoMetrica);
        this.buttonList.add(new GuiButton(11, k + 122, l + 176, 116, 18, Lingua.t("FECHAR", "CLOSE")));

        this.buttonList.add(new GuiButton(1, k + 6, l + 156, 76, 18, Lingua.t("Itens ON", "Items ON")));
        this.buttonList.add(new GuiButton(2, k + 88, l + 156, 76, 18, Lingua.t("Liq ON", "Liq ON")));
        this.buttonList.add(new GuiButton(3, k + 170, l + 156, 72, 18, Lingua.t("Energ ON", "Power ON")));

        pedirStats();
        TuboRapido.network.sendToServer(new PacketTunnel(this.tubo.xCoord, this.tubo.yCoord, this.tubo.zCoord, (byte) 2, ""));
    }

    private void pedirStats() {
        TuboRapido.network.sendToServer(new PacketStatsPedido(this.tubo.xCoord, this.tubo.yCoord, this.tubo.zCoord));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.ticksContados++;
        if (this.ticksContados >= 20) {
            this.ticksContados = 0;

            long[] amostra = {PacketStatsResposta.lastItens, PacketStatsResposta.lastFluido,
                    PacketStatsResposta.lastGas, PacketStatsResposta.lastRF,
                    PacketStatsResposta.lastEU, PacketStatsResposta.lastJ,
                    PacketStatsResposta.lastCalor};
            for (int m = 0; m < NUM_METRICAS; m++) {
                historico[m][histIdx] = amostra[m];
            }
            histIdx = (histIdx + 1) % 60;
            if (histIdx == 0) histCheio = true;

            pedirStats();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 10) {
            this.metricaSelecionada = (this.metricaSelecionada + 1) % NUM_METRICAS;
            if (this.botaoMetrica != null) {
                this.botaoMetrica.displayString = Lingua.t("GRAFICO: ", "GRAPH: ") + nomeMetrica(this.metricaSelecionada);
            }
        } else if (button.id == 11) {
            this.mc.displayGuiScreen(null);
        } else if (button.id == 1) {
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.tubo.xCoord, this.tubo.yCoord, this.tubo.zCoord, 0));
        } else if (button.id == 2) {
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.tubo.xCoord, this.tubo.yCoord, this.tubo.zCoord, 1));
        } else if (button.id == 3) {
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.tubo.xCoord, this.tubo.yCoord, this.tubo.zCoord, 2));
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1 || key == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        this.drawDefaultBackground();

        // registrar amostra atual no historico (60 amostras)
        long[] amostra = {PacketStatsResposta.lastItens, PacketStatsResposta.lastFluido,
                PacketStatsResposta.lastGas, PacketStatsResposta.lastRF,
                PacketStatsResposta.lastEU, PacketStatsResposta.lastJ,
                PacketStatsResposta.lastCalor};
        for (int m = 0; m < NUM_METRICAS; m++) {
            historico[m][histIdx] = amostra[m];
        }

        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;
        int X = this.xSize, Y = this.ySize;

        // ===== moldura =====
        drawRect(k - 2, l - 2, k + X + 2, l + Y + 2, 0xFF06090D);
        drawRect(k - 1, l - 1, k + X + 1, l + Y + 1, 0xFF2E3A46);
        drawRect(k, l, k + X, l + Y, 0xFF0E141B);
        drawRect(k, l, k + X, l + 2, 0xFF1B8FB8);
        drawRect(k, l + Y - 1, k + X, l + Y, 0xFF0B0D10);

        // ===== titulo =====
        this.fontRendererObj.drawString("\u00a7bOMNICORE" + "\u00a77 - " + "\u00a7f" + PacketStatsResposta.lastNumTubos
                + Lingua.t(" tubos na rede", " pipes in network"), k + 6, l + 6, 0xFFFFFF);

        String nomeTunel = PacketStatsResposta.lastTunnelNome;
        String tunel = (nomeTunel != null && !nomeTunel.isEmpty())
                ? "\u00a76" + Lingua.t("Tunel deste tubo: ", "Tunnel of this pipe: ") + "\u00a7f" + nomeTunel
                : "\u00a78" + Lingua.t("Tunel deste tubo: nenhum", "Tunnel of this pipe: none");
        this.fontRendererObj.drawString(tunel, k + 6, l + 16, 0xFFFFFF);

        // ===== painel de numeros (2 colunas) =====
        desenharPainelNumeros(k, l);

        // ===== grafico sparkline 60s =====
        desenharGrafico(k, l);

        // ===== minimapa da area ativa 6x6 =====
        desenharMinimapa(k, l);

        // ===== rotulos dinamicos =====
        ((GuiButton) this.buttonList.get(1)).displayString = PacketStatsResposta.lastTrItens
                ? Lingua.t("Itens ON", "Items ON") : Lingua.t("Itens OFF", "Items OFF");
        ((GuiButton) this.buttonList.get(2)).displayString = PacketStatsResposta.lastTrFluidos ? "Liq ON" : "Liq OFF";
        ((GuiButton) this.buttonList.get(3)).displayString = PacketStatsResposta.lastEnergia
                ? Lingua.t("Energ ON", "Power ON") : Lingua.t("Energ OFF", "Power OFF");
    }

    private void desenharPainelNumeros(int k, int l) {
        drawRect(k + 6, l + 27, k + 240, l + 90, 0xFF101820);
        drawRect(k + 6, l + 27, k + 240, l + 28, 0xFF1B2836);

        String[][] linhas = {
            {"\u00a7e" + nomeMetrica(0), fmt(PacketStatsResposta.lastItens)},
            {"\u00a79" + nomeMetrica(1), fmt(PacketStatsResposta.lastFluido)},
            {"\u00a76" + nomeMetrica(2), fmt(PacketStatsResposta.lastGas)},
            {"\u00a7b" + nomeMetrica(3), fmt(PacketStatsResposta.lastRF)},
            {"\u00a72" + nomeMetrica(4), fmt(PacketStatsResposta.lastEU)},
            {"\u00a7d" + nomeMetrica(5), fmt(PacketStatsResposta.lastJ)},
            {"\u00a7c" + nomeMetrica(6), fmt(PacketStatsResposta.lastCalor)}
        };
        for (int i = 0; i < linhas.length; i++) {
            int col = (i % 2);
            int row = (i / 2);
            int x = k + 10 + col * 118;
            int y = l + 31 + row * 15;
            this.fontRendererObj.drawString(linhas[i][0] + "\u00a77: \u00a7f" + linhas[i][1], x, y, 0xFFFFFF);
        }
    }

    private void desenharGrafico(int k, int l) {
        int gx = k + 6, gy = l + 94, gw = 176, gh = 58;
        drawRect(gx, gy, gx + gw, gy + gh, 0xFF0A0D12);
        drawRect(gx, gy, gx + gw, gy + 1, 0xFF1B2836);

        long[] h = historico[metricaSelecionada];
        long max = 1;
        int n = histCheio ? 60 : histIdx + 1;
        for (int i = 0; i < n; i++) {
            if (h[i] > max) max = h[i];
        }

        for (int i = 0; i < 60; i++) {
            int idx = (histIdx + 1 + i) % 60;
            long v = (i >= (60 - n)) ? h[idx] : 0L;
            int altura = (int) ((v * (gh - 4)) / max);
            if (altura < 1 && v > 0) altura = 1;
            int x = gx + 2 + i * 2;
            int cor = (i >= 58) ? 0xFF9CE9FF : 0xFF2BCBF2;
            drawRect(x, gy + gh - 2 - altura, x + 1, gy + gh - 2, cor);
        }

        this.fontRendererObj.drawString("\u00a77" + nomeMetrica(metricaSelecionada) + " \u00a78(60s, max " + fmt(max) + ")", gx + 2, gy + 3, 0xFFFFFF);
    }

    private void desenharMinimapa(int k, int l) {
        int mx = k + 186, my = l + 94, cell = 9;
        // grade 6x6 da area ativa
        drawRect(mx - 1, my - 1, mx + 6 * cell + 1, my + 6 * cell + 1, 0xFF8A5E12); // moldura dourada
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 6; c++) {
                drawRect(mx + c * cell, my + r * cell, mx + (c + 1) * cell - 1, my + (r + 1) * cell - 1, 0xFF141A22);
            }
        }
        // chunk do tubo: a area ativa e sempre dx/dz de -3..+2 em torno do chunk
        // do PROPRIO tubo, entao a celula dele e fixa na posicao (3,3) da grade.
        int col = 3;
        int row = 3;
        drawRect(mx + col * cell, my + row * cell, mx + (col + 1) * cell - 1, my + (row + 1) * cell - 1, 0xFF2BCBF2);
        this.fontRendererObj.drawString("\u00a76" + Lingua.t("Area ativa", "Active area"), mx, my + 6 * cell + 3, 0xFFFFFF);
    }

    private static String fmt(long v) {
        if (v >= 1000000000000000L) return String.format("%.1fP", v / 1000000000000000.0);
        if (v >= 1000000000000L) return String.format("%.2fT", v / 1000000000000.0);
        if (v >= 1000000000L) return String.format("%.2fG", v / 1000000000.0);
        if (v >= 1000000L) return String.format("%.2fM", v / 1000000.0);
        if (v >= 10000L) return String.format("%.1fK", v / 1000.0);
        return String.valueOf(v);
    }
}
