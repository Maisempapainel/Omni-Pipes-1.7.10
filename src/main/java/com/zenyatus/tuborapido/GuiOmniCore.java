package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;

import com.zenyatus.tuborapido.network.PacketStatsPedido;
import com.zenyatus.tuborapido.network.PacketStatsResposta;
import com.zenyatus.tuborapido.network.PacketToggleTipo;
import com.zenyatus.tuborapido.network.PacketTunnel;

/**
 * OMNICORE TERMINAL v4.0: painel de telemetria cybernetico ao vivo.
 * - Throughput multi-canal com suporte a escala de Trilhoes (T / P) de mB/t
 * - Grafico historico 60s com grade e barra luminosa
 * - Radar 6x6 da area ativa
 * - Toggles remotos usando BotaoTech verde/vermelho (corrigido bug de indice dos botoes)
 */
@SideOnly(Side.CLIENT)
public class GuiOmniCore extends GuiContainer {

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
    private static final long[][] historico = new long[NUM_METRICAS][60];
    private static int histIdx = 0;
    private static boolean histCheio = false;

    private final TileEntityTuboUniversal tubo;
    private int metricaSelecionada = 3;
    private int ticksContados = 0;

    private BotaoTech botaoMetrica;
    private BotaoTech botaoFechar;
    private BotaoTech botaoItens;
    private BotaoTech botaoLiquidos;
    private BotaoTech botaoEnergia;

    public GuiOmniCore(TileEntityTuboUniversal te) {
        super(new ContainerOmniCore());
        this.tubo = te;
        this.xSize = 262;
        this.ySize = 216;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        this.botaoItens = new BotaoTech(1, k + 8, l + 166, 78, 16, Lingua.t("Itens ON", "Items ON"));
        this.botaoLiquidos = new BotaoTech(2, k + 92, l + 166, 78, 16, "Liq ON");
        this.botaoEnergia = new BotaoTech(3, k + 176, l + 166, 78, 16, Lingua.t("Energ ON", "Power ON"));

        this.botaoMetrica = new BotaoTech(10, k + 8, l + 186, 148, 18,
                Lingua.t("GRAFICO: ", "GRAPH: ") + nomeMetrica(metricaSelecionada)).ouro();
        this.botaoFechar = new BotaoTech(11, k + 162, l + 186, 92, 18, Lingua.t("FECHAR", "CLOSE")).perigo();

        this.buttonList.add(this.botaoItens);
        this.buttonList.add(this.botaoLiquidos);
        this.buttonList.add(this.botaoEnergia);
        this.buttonList.add(this.botaoMetrica);
        this.buttonList.add(this.botaoFechar);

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
            long[] amostra = {
                PacketStatsResposta.lastItens,
                PacketStatsResposta.lastFluido,
                PacketStatsResposta.lastGas,
                PacketStatsResposta.lastRF,
                PacketStatsResposta.lastEU,
                PacketStatsResposta.lastJ,
                PacketStatsResposta.lastCalor
            };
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

        long[] amostra = {
            PacketStatsResposta.lastItens,
            PacketStatsResposta.lastFluido,
            PacketStatsResposta.lastGas,
            PacketStatsResposta.lastRF,
            PacketStatsResposta.lastEU,
            PacketStatsResposta.lastJ,
            PacketStatsResposta.lastCalor
        };
        for (int m = 0; m < NUM_METRICAS; m++) {
            historico[m][histIdx] = amostra[m];
        }

        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        EstiloTubo.painel(k, l, this.xSize, this.ySize);

        // Cabecalho e badge de rede
        this.fontRendererObj.drawString("OMNICORE TERMINAL", k + 8, l + 7, EstiloTubo.CIANO);
        String redeBadge = PacketStatsResposta.lastNumTubos + Lingua.t(" TUBOS", " PIPES");
        int rbw = this.fontRendererObj.getStringWidth(redeBadge) + 8;
        EstiloTubo.badge(this.fontRendererObj, k + this.xSize - 8 - rbw, l + 5,
                redeBadge, 0xFF10242E, EstiloTubo.CIANO, EstiloTubo.CIANO_BRILHO);

        String nomeTunel = PacketStatsResposta.lastTunnelNome;
        String tunel = (nomeTunel != null && !nomeTunel.isEmpty())
                ? "\u00a76" + Lingua.t("Tunel: ", "Tunnel: ") + "\u00a7f" + nomeTunel
                : "\u00a78" + Lingua.t("Tunel: nenhum", "Tunnel: none");
        this.fontRendererObj.drawString(tunel, k + 8, l + 19, 0xFFFFFF);

        desenharPainelNumeros(k, l);
        desenharGrafico(k, l);
        desenharMinimapa(k, l);

        // Atualiza toggles com cores verde/vermelho corretas (sem bug de indice)
        if (this.botaoItens != null) {
            boolean on = PacketStatsResposta.lastTrItens;
            this.botaoItens.displayString = on ? Lingua.t("Itens: ON", "Items: ON") : Lingua.t("Itens: OFF", "Items: OFF");
            this.botaoItens.verde = on;
            this.botaoItens.vermelho = !on;
        }
        if (this.botaoLiquidos != null) {
            boolean on = PacketStatsResposta.lastTrFluidos;
            this.botaoLiquidos.displayString = on ? "Liq: ON" : "Liq: OFF";
            this.botaoLiquidos.verde = on;
            this.botaoLiquidos.vermelho = !on;
        }
        if (this.botaoEnergia != null) {
            boolean on = PacketStatsResposta.lastEnergia;
            this.botaoEnergia.displayString = on ? Lingua.t("Energ: ON", "Power: ON") : Lingua.t("Energ: OFF", "Power: OFF");
            this.botaoEnergia.verde = on;
            this.botaoEnergia.vermelho = !on;
        }
    }

    private void desenharPainelNumeros(int k, int l) {
        EstiloTubo.card(k + 8, l + 30, this.xSize - 16, 66, EstiloTubo.OURO);

        int[] coresLed = {
            0xFFE7B02F, 0xFF2BCBF2, 0xFFFFB830,
            0xFF5CE6FF, 0xFF3CE85C, 0xFFD06BFF, 0xFFFF4632
        };
        String[] valores = {
            fmt(PacketStatsResposta.lastItens),
            fmt(PacketStatsResposta.lastFluido),
            fmt(PacketStatsResposta.lastGas),
            fmt(PacketStatsResposta.lastRF),
            fmt(PacketStatsResposta.lastEU),
            fmt(PacketStatsResposta.lastJ),
            fmt(PacketStatsResposta.lastCalor)
        };
        String[] prefixos = {
            "\u00a7e", "\u00a7b", "\u00a76", "\u00a7b", "\u00a7a", "\u00a7d", "\u00a7c"
        };

        for (int i = 0; i < NUM_METRICAS; i++) {
            int col = i % 2;
            int row = i / 2;
            int x = k + 14 + col * 122;
            int y = l + 35 + row * 15;
            Gui.drawRect(x, y + 2, x + 3, y + 7, coresLed[i]);
            this.fontRendererObj.drawString(prefixos[i] + nomeMetrica(i) + "\u00a77: \u00a7f" + valores[i],
                    x + 6, y, 0xFFFFFF);
        }
    }

    private void desenharGrafico(int k, int l) {
        int gx = k + 8, gy = l + 100, gw = 182, gh = 61;
        EstiloTubo.embutido(gx, gy, gw, gh);

        // Linhas horizontais de grade sutil
        Gui.drawRect(gx + 1, gy + gh / 4, gx + gw - 1, gy + gh / 4 + 1, 0xFF101922);
        Gui.drawRect(gx + 1, gy + gh / 2, gx + gw - 1, gy + gh / 2 + 1, 0xFF14202B);
        Gui.drawRect(gx + 1, gy + (gh * 3) / 4, gx + gw - 1, gy + (gh * 3) / 4 + 1, 0xFF101922);

        long[] h = historico[metricaSelecionada];
        long max = 1L;
        int n = histCheio ? 60 : histIdx + 1;
        for (int i = 0; i < n; i++) {
            if (h[i] > max) max = h[i];
        }

        for (int i = 0; i < 60; i++) {
            int idx = (histIdx + 1 + i) % 60;
            long v = (i >= (60 - n)) ? h[idx] : 0L;
            int altura = (int) ((v * (gh - 16)) / max);
            if (altura < 1 && v > 0) altura = 1;
            int x = gx + 3 + i * 3;
            if (altura > 0) {
                int yTop = gy + gh - 2 - altura;
                int corCorpo = (i >= 57) ? 0xFF2BCBF2 : 0xFF16789E;
                Gui.drawRect(x, yTop, x + 2, gy + gh - 2, corCorpo);
                Gui.drawRect(x, yTop, x + 2, yTop + 1, EstiloTubo.CIANO_BRILHO);
            }
        }

        this.fontRendererObj.drawString("\u00a7b" + nomeMetrica(metricaSelecionada)
                + " \u00a78[max " + fmt(max) + "]", gx + 4, gy + 3, 0xFFFFFF);
    }

    private void desenharMinimapa(int k, int l) {
        int mx = k + 196, my = l + 100, cell = 9;
        Gui.drawRect(mx - 2, my - 2, mx + 6 * cell + 2, my + 6 * cell + 2, EstiloTubo.CASCA);
        Gui.drawRect(mx - 1, my - 1, mx + 6 * cell + 1, my + 6 * cell + 1, EstiloTubo.OURO_ESC);

        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 6; c++) {
                boolean eixo = (r == 3 || c == 3);
                int bg = eixo ? 0xFF182432 : 0xFF10161F;
                Gui.drawRect(mx + c * cell, my + r * cell,
                        mx + (c + 1) * cell - 1, my + (r + 1) * cell - 1, bg);
            }
        }
        int col = 3;
        int row = 3;
        Gui.drawRect(mx + col * cell, my + row * cell,
                mx + (col + 1) * cell - 1, my + (row + 1) * cell - 1, EstiloTubo.CIANO);
        Gui.drawRect(mx + col * cell + 2, my + row * cell + 2,
                mx + (col + 1) * cell - 3, my + (row + 1) * cell - 3, EstiloTubo.CIANO_BRILHO);

        this.fontRendererObj.drawString("\u00a76" + Lingua.t("Radar 6x6", "6x6 Radar"), mx + 1, my + 6 * cell + 3, 0xFFFFFF);
    }

    private static String fmt(long v) {
        if (v >= 1000000000000000L) return String.format("%.2fP", v / 1000000000000000.0);
        if (v >= 1000000000000L) return String.format("%.2fT", v / 1000000000000.0);
        if (v >= 1000000000L) return String.format("%.2fG", v / 1000000000.0);
        if (v >= 1000000L) return String.format("%.2fM", v / 1000000.0);
        if (v >= 10000L) return String.format("%.1fK", v / 1000.0);
        return String.valueOf(v);
    }
}