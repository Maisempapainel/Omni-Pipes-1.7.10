package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.EnumChatFormatting;

import com.zenyatus.tuborapido.network.PacketConfigBocal;
import com.zenyatus.tuborapido.network.PacketToggleTipo;

import java.util.ArrayList;
import java.util.List;

/**
 * HUD DE CONFIGURACOES DO BOCAL.
 * Prioridade (0-1000), Reserva (0-64) e os 5 Canais (Itens/Liquidos/Energia/Gas/Calor)
 * com indicadores verde/vermelho ao vivo.
 */
@SideOnly(Side.CLIENT)
public class GuiConfigTubo extends GuiScreen {

    private static final int LARG = 246;
    private static final int ALT = 212;

    private final TileEntityTuboUniversal te;
    private final int lado;

    private CampoTech campoPrio;
    private CampoTech campoReserva;
    private BotaoTech botaoItens;
    private BotaoTech botaoLiquidos;
    private BotaoTech botaoEnergia;
    private BotaoTech botaoGas;
    private BotaoTech botaoCalor;

    public GuiConfigTubo(TileEntityTuboUniversal te, int lado) {
        this.te = te;
        this.lado = (lado >= 0 && lado <= 5) ? lado : 0;
    }

    private boolean bocalPuxa() {
        ModoConexao modo = this.te.modos[this.lado];
        return modo != null && modo.isBocal() && modo.puxa();
    }

    private String linhaBocal() {
        ModoConexao modo = this.te.modos[this.lado];
        if (modo != null && modo.isBocal()) {
            return Lingua.t("Bocal", "Nozzle") + ": " + EstiloTubo.nomeLado(this.lado);
        }
        return Lingua.t("Nucleo do tubo", "Pipe core");
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        this.buttonList.add(new BotaoTech(0, x0 + 6, y0 + 6, 56, 14, Lingua.t("Voltar", "Back")));

        this.campoPrio = new CampoTech(this.fontRendererObj, x0 + 82, y0 + 40, 64, 14);
        this.campoPrio.setMaxStringLength(4);
        this.campoPrio.setText(String.valueOf(this.te.prioridade[this.lado]));

        this.campoReserva = new CampoTech(this.fontRendererObj, x0 + 82, y0 + 72, 48, 14);
        this.campoReserva.setMaxStringLength(2);
        this.campoReserva.setText(String.valueOf(this.te.retencao[this.lado]));

        this.botaoItens = new BotaoTech(1, x0 + 10, y0 + 126, 111, 18, Lingua.t("Itens: ON", "Items: ON"));
        this.buttonList.add(this.botaoItens);

        this.botaoLiquidos = new BotaoTech(2, x0 + 125, y0 + 126, 111, 18, Lingua.t("Liquidos: ON", "Liquids: ON"));
        this.buttonList.add(this.botaoLiquidos);

        this.botaoEnergia = new BotaoTech(3, x0 + 10, y0 + 148, 111, 18, Lingua.t("Energia: ON", "Energy: ON"));
        this.buttonList.add(this.botaoEnergia);

        this.botaoGas = new BotaoTech(4, x0 + 125, y0 + 148, 111, 18, Lingua.t("Gas: ON", "Gas: ON"));
        this.buttonList.add(this.botaoGas);

        this.botaoCalor = new BotaoTech(5, x0 + 10, y0 + 170, 226, 18, Lingua.t("Calor: ON", "Heat: ON"));
        this.buttonList.add(this.botaoCalor);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.campoPrio != null) this.campoPrio.updateCursorCounter();
        if (this.campoReserva != null) this.campoReserva.updateCursorCounter();
    }

    private void salvarPrioReserva() {
        if (this.te == null) return;
        int x = this.te.xCoord, y = this.te.yCoord, z = this.te.zCoord;

        if (this.campoPrio != null) {
            try {
                int v = Integer.parseInt(this.campoPrio.getText().trim());
                if (v < 0) v = 0;
                if (v > TileEntityTuboUniversal.PRIORIDADE_MAX) {
                    v = TileEntityTuboUniversal.PRIORIDADE_MAX;
                    this.campoPrio.setText(String.valueOf(v));
                }
                if (v != this.te.prioridade[this.lado]) {
                    TuboRapido.network.sendToServer(new PacketConfigBocal(
                            x, y, z, PacketConfigBocal.ACAO_PRIORIDADE, this.lado, v));
                }
            } catch (NumberFormatException ignorado) {
            }
        }

        if (this.campoReserva != null && bocalPuxa()) {
            try {
                int v = Integer.parseInt(this.campoReserva.getText().trim());
                if (v < 0) v = 0;
                if (v > TileEntityTuboUniversal.RETENCAO_MAX) {
                    v = TileEntityTuboUniversal.RETENCAO_MAX;
                    this.campoReserva.setText(String.valueOf(v));
                }
                if (v != this.te.retencao[this.lado]) {
                    TuboRapido.network.sendToServer(new PacketConfigBocal(
                            x, y, z, PacketConfigBocal.ACAO_RETENCAO, this.lado, v));
                }
            } catch (NumberFormatException ignorado) {
            }
        }
    }

    @Override
    public void onGuiClosed() {
        salvarPrioReserva();
        super.onGuiClosed();
    }

    private void voltar() {
        salvarPrioReserva();
        this.mc.displayGuiScreen(new GuiMenuTubo(this.te, this.lado));
    }

    private boolean pertoDoTubo() {
        if (this.te == null || this.mc == null || this.mc.thePlayer == null) return false;
        return this.mc.thePlayer.getDistanceSq(
                this.te.xCoord + 0.5, this.te.yCoord + 0.5, this.te.zCoord + 0.5) <= 64.0;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            voltar();
        } else if (button.id == 1) {
            if (pertoDoTubo()) this.te.transferenciaItensLigada = !this.te.transferenciaItensLigada;
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.te.xCoord, this.te.yCoord, this.te.zCoord, 0));
        } else if (button.id == 2) {
            if (pertoDoTubo()) this.te.transferenciaFluidosLigada = !this.te.transferenciaFluidosLigada;
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.te.xCoord, this.te.yCoord, this.te.zCoord, 1));
        } else if (button.id == 3) {
            if (pertoDoTubo()) this.te.energiaLigada = !this.te.energiaLigada;
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.te.xCoord, this.te.yCoord, this.te.zCoord, 2));
        } else if (button.id == 4) {
            if (pertoDoTubo()) this.te.transferenciaGasesLigada = !this.te.transferenciaGasesLigada;
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.te.xCoord, this.te.yCoord, this.te.zCoord, 3));
        } else if (button.id == 5) {
            if (pertoDoTubo()) this.te.transferenciaCalorLigada = !this.te.transferenciaCalorLigada;
            TuboRapido.network.sendToServer(new PacketToggleTipo(this.te.xCoord, this.te.yCoord, this.te.zCoord, 4));
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (this.campoPrio != null && this.campoPrio.isFocused()) {
            this.campoPrio.textboxKeyTyped(c, key);
            this.campoPrio.setText(this.campoPrio.getText().replaceAll("[^0-9]", ""));
            if (key == 28 || key == 156) {
                this.campoPrio.setFocused(false);
                salvarPrioReserva();
            }
            if (key != 1) return;
        } else if (this.campoReserva != null && this.campoReserva.isFocused() && bocalPuxa()) {
            this.campoReserva.textboxKeyTyped(c, key);
            this.campoReserva.setText(this.campoReserva.getText().replaceAll("[^0-9]", ""));
            if (key == 28 || key == 156) {
                this.campoReserva.setFocused(false);
                salvarPrioReserva();
            }
            if (key != 1) return;
        }

        if (key == 1) {
            this.mc.displayGuiScreen(new GuiMenuTubo(this.te, this.lado));
            return;
        }
        super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        boolean clickPrio = this.campoPrio != null
                && mouseX >= x0 + 81 && mouseX <= x0 + 147
                && mouseY >= y0 + 39 && mouseY <= y0 + 55;
        boolean clickRes = this.campoReserva != null && bocalPuxa()
                && mouseX >= x0 + 81 && mouseX <= x0 + 131
                && mouseY >= y0 + 71 && mouseY <= y0 + 87;

        boolean tinhaFoco = (this.campoPrio != null && this.campoPrio.isFocused())
                || (this.campoReserva != null && this.campoReserva.isFocused());

        if (this.campoPrio != null) {
            this.campoPrio.setFocused(clickPrio);
            if (clickPrio) this.campoPrio.mouseClicked(mouseX, mouseY, button);
        }
        if (this.campoReserva != null) {
            this.campoReserva.setFocused(clickRes);
            if (clickRes) this.campoReserva.mouseClicked(mouseX, mouseY, button);
        }

        if (tinhaFoco && !clickPrio && !clickRes) {
            salvarPrioReserva();
        }

        super.mouseClicked(mouseX, mouseY, button);
    }

    private void desenharTooltip(int x0, int y0, int mouseX, int mouseY) {
        if (mouseX >= x0 + 8 && mouseX <= x0 + 148
                && mouseY >= y0 + 38 && mouseY <= y0 + 56) {
            List<String> linhas = new ArrayList<String>();
            linhas.add(EnumChatFormatting.GOLD + Lingua.t("Prioridade do bocal", "Nozzle priority")
                    + EnumChatFormatting.WHITE + " (" + EstiloTubo.nomeLado(this.lado) + ")");
            linhas.add(EnumChatFormatting.GRAY + Lingua.t("0 a 1000 - maior = recebe primeiro",
                    "0 to 1000 - higher = receives first"));
            linhas.add(EnumChatFormatting.GRAY + Lingua.t("(itens, liquidos, gases, RF, EU e calor)",
                    "(items, liquids, gases, RF, EU and heat)"));
            linhas.add(EnumChatFormatting.DARK_GRAY + Lingua.t("ENTER salva  |  ESQ salva e volta",
                    "ENTER saves  |  ESC saves and back"));
            this.drawHoveringText(linhas, mouseX, mouseY, this.fontRendererObj);
            return;
        }

        if (bocalPuxa() && mouseX >= x0 + 8 && mouseX <= x0 + 132
                && mouseY >= y0 + 70 && mouseY <= y0 + 88) {
            List<String> linhas = new ArrayList<String>();
            linhas.add(EnumChatFormatting.GOLD + Lingua.t("Reserva do bocal", "Nozzle keep")
                    + EnumChatFormatting.WHITE + " (" + EstiloTubo.nomeLado(this.lado) + ")");
            linhas.add(EnumChatFormatting.GRAY + Lingua.t("Itens que FICAM na fonte ao puxar.",
                    "Items that STAY in the source when pulling."));
            linhas.add(EnumChatFormatting.GRAY + Lingua.t("Maquinas e fornalhas: X por slot.",
                    "Machines and furnaces: X per slot."));
            linhas.add(EnumChatFormatting.GRAY + Lingua.t("Baus: SEM reserva - drenam tudo.",
                    "Chests: NO keep - they drain fully."));
            linhas.add(EnumChatFormatting.DARK_GRAY + Lingua.t("So para bocal de ENTRADA (vermelho).",
                    "Only for INPUT nozzles (red)."));
            this.drawHoveringText(linhas, mouseX, mouseY, this.fontRendererObj);
        }
    }

    private void atualizarBotaoCanal(BotaoTech btn, String nome, boolean ativo) {
        if (btn == null) return;
        btn.displayString = nome + (ativo ? ": ON" : ": OFF");
        btn.verde = ativo;
        btn.vermelho = !ativo;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        EstiloTubo.painel(x0, y0, LARG, ALT);
        this.drawCenteredString(this.fontRendererObj, Lingua.t("CONFIGURACOES", "SETTINGS"), x0 + 154, y0 + 9, EstiloTubo.OURO);

        // Info do bocal + badge
        this.fontRendererObj.drawString(linhaBocal(), x0 + 10, y0 + 23, EstiloTubo.TEXTO_CINZA);
        ModoConexao modo = this.te.modos[this.lado];
        String nomeModo = EstiloTubo.nomeModo(modo);
        boolean isIn = modo != null && modo.puxa();
        boolean isOut = modo != null && modo.empurra();
        int badgeBg = isIn ? 0xFF3D1714 : (isOut ? 0xFF143B22 : 0xFF123040);
        int badgeBorder = (modo != null && modo.isOverall()) ? EstiloTubo.OURO : (isIn ? 0xFFB8392E : (isOut ? 0xFF31A856 : EstiloTubo.CIANO));
        int bw = this.fontRendererObj.getStringWidth(nomeModo) + 8;
        EstiloTubo.badge(this.fontRendererObj, x0 + LARG - 10 - bw, y0 + 21, nomeModo, badgeBg, badgeBorder, 0xFFFFFF);

        // Card 1: Prioridade e Reserva
        EstiloTubo.card(x0 + 8, y0 + 35, LARG - 16, 70, EstiloTubo.OURO);
        this.fontRendererObj.drawString(Lingua.t("Prioridade", "Priority"), x0 + 14, y0 + 43, EstiloTubo.OURO);
        this.fontRendererObj.drawString("0 - 1000", x0 + 152, y0 + 43, EstiloTubo.TEXTO_ESCURO);
        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                + Lingua.t("Maior = recebe primeiro", "Higher = receives first"), x0 + 14, y0 + 57, 0xFFFFFF);

        this.fontRendererObj.drawString(Lingua.t("Reserva", "Keep"), x0 + 14, y0 + 75, EstiloTubo.OURO);
        if (bocalPuxa()) {
            this.fontRendererObj.drawString("0 - 64", x0 + 136, y0 + 75, EstiloTubo.TEXTO_ESCURO);
        } else {
            this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                    + Lingua.t("so p/ bocal ENTRADA", "INPUT nozzles only"), x0 + 82, y0 + 75, 0xFFFFFF);
        }
        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                + Lingua.t("Maquina: X/slot | Baus: drenam tudo",
                        "Machines: X/slot | Chests: drain all"), x0 + 14, y0 + 91, 0xFFFFFF);

        // Card 2: Canais de transferencia
        EstiloTubo.card(x0 + 8, y0 + 110, LARG - 16, 84, EstiloTubo.CIANO);
        this.fontRendererObj.drawString(EnumChatFormatting.AQUA + Lingua.t("CANAIS DE TRANSFERENCIA", "TRANSFER CHANNELS"),
                x0 + 14, y0 + 114, 0xFFFFFF);

        atualizarBotaoCanal(this.botaoItens, Lingua.t("Itens", "Items"), this.te.transferenciaItensLigada);
        atualizarBotaoCanal(this.botaoLiquidos, Lingua.t("Liquidos", "Liquids"), this.te.transferenciaFluidosLigada);
        atualizarBotaoCanal(this.botaoEnergia, Lingua.t("Energia", "Energy"), this.te.isEnergiaLigada());
        atualizarBotaoCanal(this.botaoGas, Lingua.t("Gas", "Gas"), this.te.transferenciaGasesLigada);
        atualizarBotaoCanal(this.botaoCalor, Lingua.t("Calor", "Heat"), this.te.transferenciaCalorLigada);

        this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.DARK_GRAY
                + Lingua.t("ESQ salva e volta ao menu", "ESC saves and returns to menu"),
                x0 + LARG / 2, y0 + ALT - 11, 0xFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);

        if (this.campoPrio != null) this.campoPrio.drawTextBox();
        if (this.campoReserva != null && bocalPuxa()) this.campoReserva.drawTextBox();

        desenharTooltip(x0, y0, mouseX, mouseY);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}