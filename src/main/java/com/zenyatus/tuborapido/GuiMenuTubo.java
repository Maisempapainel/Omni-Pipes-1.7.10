package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import com.zenyatus.tuborapido.network.PacketConfigBocal;

/**
 * HUB DE COMANDO DO TUBO UNIVERSAL (aberto com Shift + Clique Direito).
 * Mostra badge de modo/bocal, LEDs dos 5 canais ativos, tunel conectado e botoes.
 */
@SideOnly(Side.CLIENT)
public class GuiMenuTubo extends GuiScreen {

    private static final int LARG = 224;
    private static final int ALT = 186;

    private final TileEntityTuboUniversal te;
    private final int lado;

    public GuiMenuTubo(TileEntityTuboUniversal te, int lado) {
        this.te = te;
        this.lado = (lado >= 0 && lado <= 5) ? lado : 0;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        this.buttonList.add(new BotaoTech(1, x0 + 27, y0 + 68, 170, 20, Lingua.t("FILTRO", "FILTER")).ciano());
        this.buttonList.add(new BotaoTech(2, x0 + 27, y0 + 92, 170, 20, Lingua.t("TUNEIS DIMENSIONAIS", "DIMENSIONAL TUNNELS")).ouro());
        this.buttonList.add(new BotaoTech(3, x0 + 27, y0 + 116, 170, 20, Lingua.t("CONFIGURACOES", "SETTINGS")));
        this.buttonList.add(new BotaoTech(4, x0 + 67, y0 + 152, 90, 16, Lingua.t("FECHAR", "CLOSE")).perigo());
    }

    private void fecharTudo() {
        TuboRapido.network.sendToServer(new PacketConfigBocal(
                this.te.xCoord, this.te.yCoord, this.te.zCoord,
                PacketConfigBocal.ACAO_FECHAR_MENU, this.lado, 0));
        this.mc.displayGuiScreen((GuiScreen) null);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (this.mc == null) return;

        if (button.id == 1) {
            TuboRapido.network.sendToServer(new PacketConfigBocal(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord,
                    PacketConfigBocal.ACAO_ABRIR_FILTRO, this.lado, 0));
        } else if (button.id == 2) {
            this.mc.displayGuiScreen(new GuiTuneisTubo(this.te, this.lado));
        } else if (button.id == 3) {
            this.mc.displayGuiScreen(new GuiConfigTubo(this.te, this.lado));
        } else if (button.id == 4) {
            fecharTudo();
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1) {
            fecharTudo();
            return;
        }
        super.keyTyped(c, key);
    }

    private String linhaBocal() {
        ModoConexao modo = this.te.modos[this.lado];
        if (modo != null && modo.isBocal()) {
            return Lingua.t("Bocal", "Nozzle") + ": " + EstiloTubo.nomeLado(this.lado);
        }
        return Lingua.t("Nucleo do tubo", "Pipe core");
    }

    private String linhaTunel() {
        if (this.te.temTunnel()) {
            return Lingua.t("Tunel", "Tunnel") + ": " + this.te.tunnelNome;
        }
        return Lingua.t("Sem tunel definido", "No tunnel set");
    }

    private void desenharLedsCanais(int x, int y) {
        String[] nomes = {"ITN", "LIQ", "ENG", "GAS", "CLR"};
        boolean[] estados = {
            this.te.transferenciaItensLigada,
            this.te.transferenciaFluidosLigada,
            this.te.isEnergiaLigada(),
            this.te.transferenciaGasesLigada,
            this.te.transferenciaCalorLigada
        };
        int cellW = 40;
        for (int i = 0; i < 5; i++) {
            int cx = x + i * cellW;
            boolean on = estados[i];
            Gui.drawRect(cx, y, cx + 36, y + 11, 0xFF0A0E14);
            Gui.drawRect(cx, y, cx + 36, y + 1, on ? 0xFF1F4F30 : 0xFF45211D);
            Gui.drawRect(cx + 3, y + 4, cx + 6, y + 7, on ? EstiloTubo.VERDE_LED : EstiloTubo.VERMELHO_LED);
            this.fontRendererObj.drawString(nomes[i], cx + 9, y + 2, on ? 0xFFCFF7DA : 0xFF8C6762);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        EstiloTubo.painel(x0, y0, LARG, ALT);

        this.drawCenteredString(this.fontRendererObj, "OMNIPIPE OS v4.0", x0 + LARG / 2, y0 + 7, EstiloTubo.OURO);

        // Card de telemetria rapida do bocal
        EstiloTubo.card(x0 + 10, y0 + 21, LARG - 20, 41, EstiloTubo.CIANO);
        this.fontRendererObj.drawString(linhaBocal(), x0 + 16, y0 + 25, EstiloTubo.TEXTO_CINZA);

        ModoConexao modo = this.te.modos[this.lado];
        String nomeModo = EstiloTubo.nomeModo(modo);
        boolean isIn = modo != null && modo.puxa();
        boolean isOut = modo != null && modo.empurra();
        int badgeBg = isIn ? 0xFF3D1714 : (isOut ? 0xFF143B22 : 0xFF123040);
        int badgeBorder = (modo != null && modo.isOverall()) ? EstiloTubo.OURO : (isIn ? 0xFFB8392E : (isOut ? 0xFF31A856 : EstiloTubo.CIANO));
        int badgeW = this.fontRendererObj.getStringWidth(nomeModo) + 8;
        EstiloTubo.badge(this.fontRendererObj, x0 + LARG - 16 - badgeW, y0 + 24, nomeModo, badgeBg, badgeBorder, 0xFFFFFF);

        // Barra LED dos 5 canais
        desenharLedsCanais(x0 + 14, y0 + 44);

        // Card do tunel atual
        EstiloTubo.embutido(x0 + 12, y0 + 138, LARG - 24, 12);
        this.drawCenteredString(this.fontRendererObj, linhaTunel(), x0 + LARG / 2, y0 + 140,
                this.te.temTunnel() ? EstiloTubo.OURO : EstiloTubo.TEXTO_ESCURO);

        this.drawCenteredString(this.fontRendererObj, Lingua.t("ESQ fecha", "ESC closes"),
                x0 + LARG / 2, y0 + ALT - 10, 0xFF5C6B7A);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}