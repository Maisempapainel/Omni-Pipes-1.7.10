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
 * v22 - HUD DE CONFIGURAÇÕES DO BOCAL (aberta pelo menuzinho do tubo).
 *
 * Antes prioridade, reserva e os 4 toggles ficavam espremidos numa unica
 * linha da GUI do filtro (a caixinha da reserva invadia o proprio rotulo).
 * Agora cada coisa tem espaco de sobra:
 *
 *  - PRIORIDADE: campo 0-1000 (maior = este bocal recebe primeiro —
 *    itens, liquidos, gases, RF e EU, tipo EnderIO)
 *  - RESERVA: campo 0-64 — quantos itens FICAM na fonte ao puxar.
 *    Maquinas/fornalhas: X por slot. BAUS: SEM reserva (drenam tudo,
 *    pedido do Cassi v23 — reserva e coisa de maquina multi-slot).
 *    So faz sentido em bocal de ENTRADA (vermelho).
 *  - TRANSFERENCIAS: Itens / Líquidos / Energia / Gás / Calor ON-OFF
 *
 * ESQ (ou "Voltar") SALVA os campos e volta pro menuzinho.
 */
@SideOnly(Side.CLIENT)
public class GuiConfigTubo extends GuiScreen {

    private static final int LARG = 236;
    private static final int ALT = 200;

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

    /** O bocal desta configuração puxa itens (modo ENTRADA, vermelho)? */
    private boolean bocalPuxa() {
        ModoConexao modo = this.te.modos[this.lado];
        return modo != null && modo.isBocal() && modo.puxa();
    }

    private String linhaBocal() {
        ModoConexao modo = this.te.modos[this.lado];
        if (modo != null && modo.isBocal()) {
            return Lingua.t("Bocal", "Nozzle") + ": " + EstiloTubo.nomeLado(this.lado)
                    + " (" + EstiloTubo.nomeModo(modo) + ")";
        }
        return Lingua.t("Centro do tubo", "Pipe core");
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        this.buttonList.add(new BotaoTech(0, x0 + 6, y0 + 6, 56, 14, Lingua.t("Voltar", "Back")));

        this.campoPrio = new CampoTech(this.fontRendererObj, x0 + 76, y0 + 36, 64, 14);
        this.campoPrio.setMaxStringLength(4);
        this.campoPrio.setText(String.valueOf(this.te.prioridade[this.lado]));

        this.campoReserva = new CampoTech(this.fontRendererObj, x0 + 76, y0 + 68, 48, 14);
        this.campoReserva.setMaxStringLength(2);
        this.campoReserva.setText(String.valueOf(this.te.retencao[this.lado]));

        // toggles 2x2 + 1 (v46: CALOR ganhou botao proprio — 5 canais)
        this.botaoItens = new BotaoTech(1, x0 + 8, y0 + 118, 108, 18, Lingua.t("Itens: ON", "Items: ON"));
        this.buttonList.add(this.botaoItens);
        this.botaoLiquidos = new BotaoTech(2, x0 + 120, y0 + 118, 108, 18, Lingua.t("Liquidos: ON", "Liquids: ON"));
        this.buttonList.add(this.botaoLiquidos);
        this.botaoEnergia = new BotaoTech(3, x0 + 8, y0 + 140, 108, 18, Lingua.t("Energia: ON", "Energy: ON"));
        this.buttonList.add(this.botaoEnergia);
        this.botaoGas = new BotaoTech(4, x0 + 120, y0 + 140, 108, 18, Lingua.t("Gas: ON", "Gas: ON"));
        this.buttonList.add(this.botaoGas);
        this.botaoCalor = new BotaoTech(5, x0 + 8, y0 + 162, 220, 18, Lingua.t("Calor: ON", "Heat: ON"));
        this.buttonList.add(this.botaoCalor);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.campoPrio != null) this.campoPrio.updateCursorCounter();
        if (this.campoReserva != null) this.campoReserva.updateCursorCounter();
    }

    /** Envia pro server a prioridade/reserva digitadas (se mudaram). */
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
        // ESQ (ou qualquer saida) SALVA o que foi digitado
        salvarPrioReserva();
        super.onGuiClosed();
    }

    private void voltar() {
        salvarPrioReserva();
        this.mc.displayGuiScreen(new GuiMenuTubo(this.te, this.lado));
    }

    /**
     * v44: o jogador esta perto do tubo (mesma regra do servidor: 8 blocos)?
     * So assim a GUI faz o flip otimista — se o clique ia ser RECUSADO no
     * servidor (jogador longe), nao adianta mudar o botao na tela.
     */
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
            // v44: flip otimista NO CLIENTE — o botao muda NA HORA (o
            // servidor confirma logo depois com o pacote de sincronizacao
            // do markBlockForUpdate, que sobrescreve com o estado de verdade).
            if (pertoDoTubo()) {
                this.te.transferenciaItensLigada = !this.te.transferenciaItensLigada;
            }
            TuboRapido.network.sendToServer(new PacketToggleTipo(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord, 0));
        } else if (button.id == 2) {
            if (pertoDoTubo()) {
                this.te.transferenciaFluidosLigada = !this.te.transferenciaFluidosLigada;
            }
            TuboRapido.network.sendToServer(new PacketToggleTipo(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord, 1));
        } else if (button.id == 3) {
            if (pertoDoTubo()) {
                this.te.energiaLigada = !this.te.energiaLigada;
            }
            TuboRapido.network.sendToServer(new PacketToggleTipo(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord, 2));
        } else if (button.id == 4) {
            if (pertoDoTubo()) {
                this.te.transferenciaGasesLigada = !this.te.transferenciaGasesLigada;
            }
            TuboRapido.network.sendToServer(new PacketToggleTipo(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord, 3));
        } else if (button.id == 5) {
            // v46: calor (Mekanism) — 5o canal
            if (pertoDoTubo()) {
                this.te.transferenciaCalorLigada = !this.te.transferenciaCalorLigada;
            }
            TuboRapido.network.sendToServer(new PacketToggleTipo(
                    this.te.xCoord, this.te.yCoord, this.te.zCoord, 4));
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        // ===== campo PRIORIDADE (so digitos) =====
        if (this.campoPrio != null && this.campoPrio.isFocused()) {
            this.campoPrio.textboxKeyTyped(c, key);
            this.campoPrio.setText(this.campoPrio.getText().replaceAll("[^0-9]", ""));
            if (key == 28 || key == 156) { // ENTER: salva e solta o foco
                this.campoPrio.setFocused(false);
                salvarPrioReserva();
            }
            if (key != 1) return;
        }
        // ===== campo RESERVA (so digitos) =====
        else if (this.campoReserva != null && this.campoReserva.isFocused() && bocalPuxa()) {
            this.campoReserva.textboxKeyTyped(c, key);
            this.campoReserva.setText(this.campoReserva.getText().replaceAll("[^0-9]", ""));
            if (key == 28 || key == 156) {
                this.campoReserva.setFocused(false);
                salvarPrioReserva();
            }
            if (key != 1) return;
        }
        if (key == 1) { // ESQ salva (onGuiClosed) e volta pro menuzinho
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
                && mouseX >= x0 + 75 && mouseX <= x0 + 141
                && mouseY >= y0 + 35 && mouseY <= y0 + 51;
        boolean clickRes = this.campoReserva != null && bocalPuxa()
                && mouseX >= x0 + 75 && mouseX <= x0 + 125
                && mouseY >= y0 + 67 && mouseY <= y0 + 83;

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

        // saiu do campo numerico clicando em outro lugar: salva na hora
        if (tinhaFoco && !clickPrio && !clickRes) {
            salvarPrioReserva();
        }

        super.mouseClicked(mouseX, mouseY, button);
    }

    private void desenharTooltip(int x0, int y0, int mouseX, int mouseY) {
        // prioridade (rotulo + campo)
        if (mouseX >= x0 + 6 && mouseX <= x0 + 141
                && mouseY >= y0 + 34 && mouseY <= y0 + 52) {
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
        // reserva (rotulo + campo)
        if (bocalPuxa() && mouseX >= x0 + 6 && mouseX <= x0 + 125
                && mouseY >= y0 + 66 && mouseY <= y0 + 84) {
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

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        EstiloTubo.painel(x0, y0, LARG, ALT);
        EstiloTubo.separador(x0 + 6, y0 + 98, LARG - 12);

        this.drawCenteredString(this.fontRendererObj, Lingua.t("CONFIGURACOES", "SETTINGS"), x0 + 148, y0 + 9, EstiloTubo.OURO);
        this.fontRendererObj.drawString(linhaBocal(), x0 + 8, y0 + 24, EstiloTubo.TEXTO_CINZA);

        // ===== PRIORIDADE =====
        this.fontRendererObj.drawString(Lingua.t("Prioridade", "Priority"), x0 + 8, y0 + 40, EstiloTubo.OURO);
        this.fontRendererObj.drawString("0 - 1000", x0 + 146, y0 + 40, EstiloTubo.TEXTO_ESCURO);
        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                + Lingua.t("Maior = este bocal recebe primeiro", "Higher = this nozzle receives first"), x0 + 8, y0 + 55, 0xFFFFFF);

        // ===== RESERVA =====
        this.fontRendererObj.drawString(Lingua.t("Reserva", "Keep"), x0 + 8, y0 + 72, EstiloTubo.OURO);
        if (bocalPuxa()) {
            this.fontRendererObj.drawString("0 - 64", x0 + 130, y0 + 72, EstiloTubo.TEXTO_ESCURO);
        } else {
            this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                    + Lingua.t("so p/ bocal ENTRADA", "INPUT nozzles only"), x0 + 76, y0 + 72, 0xFFFFFF);
        }
        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                + Lingua.t("Maquina: X/slot  |  Baus: drenam tudo",
                        "Machines: X/slot  |  Chests: drain all"), x0 + 8, y0 + 87, 0xFFFFFF);

        // ===== TRANSFERENCIAS =====
        this.fontRendererObj.drawString(EnumChatFormatting.AQUA + Lingua.t("TRANSFERENCIAS", "TRANSFERS"),
                x0 + 8, y0 + 105, 0xFFFFFF);
        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY + Lingua.t("clique liga/desliga", "click toggles"),
                x0 + 112, y0 + 105, 0xFFFFFF);

        // estado dos toggles (le direto do tubo — atualiza sozinho)
        if (this.botaoItens != null) {
            this.botaoItens.displayString = this.te.transferenciaItensLigada
                    ? Lingua.t("Itens: ON", "Items: ON") : Lingua.t("Itens: OFF", "Items: OFF");
        }
        if (this.botaoLiquidos != null) {
            this.botaoLiquidos.displayString = this.te.transferenciaFluidosLigada
                    ? Lingua.t("Liquidos: ON", "Liquids: ON") : Lingua.t("Liquidos: OFF", "Liquids: OFF");
        }
        if (this.botaoEnergia != null) {
            this.botaoEnergia.displayString = this.te.isEnergiaLigada()
                    ? Lingua.t("Energia: ON", "Energy: ON") : Lingua.t("Energia: OFF", "Energy: OFF");
        }
        if (this.botaoGas != null) {
            this.botaoGas.displayString = this.te.transferenciaGasesLigada
                    ? Lingua.t("Gas: ON", "Gas: ON") : Lingua.t("Gas: OFF", "Gas: OFF");
        }
        if (this.botaoCalor != null) {
            this.botaoCalor.displayString = this.te.transferenciaCalorLigada
                    ? Lingua.t("Calor: ON", "Heat: ON") : Lingua.t("Calor: OFF", "Heat: OFF");
        }

        this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
                + Lingua.t("ESQ salva e volta ao menu", "ESC saves and returns to menu"), x0 + 8, y0 + 186, 0xFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);

        // campos por cima dos botoes (nao sobrepoe nenhum botao mesmo assim)
        if (this.campoPrio != null) this.campoPrio.drawTextBox();
        if (this.campoReserva != null && bocalPuxa()) this.campoReserva.drawTextBox();

        desenharTooltip(x0, y0, mouseX, mouseY);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
