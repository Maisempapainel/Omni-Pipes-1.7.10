package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import com.zenyatus.tuborapido.network.PacketConfigBocal;

/**
 * v22 - MENUZINHO DO TUBO (tipo o menu ESC do Minecraft).
 *
 * Antes o shift+botao-direito abria TUDO junto numa GUI so (filtro, tunel,
 * prioridade, reserva, toggles, lista de tuneis) — muita informacao amontoada
 * que confundia ate player veterano. Agora abre este menu com 3 botoes:
 *
 *   FILTRO               -> GUI dos slots de itens + abas Liquidos/Gas
 *                           (com whitelist/blacklist, igual sempre foi)
 *   TUNEIS DIMENSIONAIS  -> definir/remover o tunel (id) e a lista deles
 *                           com duplo-clique pra rastrear (pisca-pisca)
 *   CONFIGURACOES        -> Prioridade, Reserva e os toggles
 *                           Itens/Liquidos/Energia/Gas ON-OFF
 *
 * Navegacao: ESQ dentro de qualquer HUD volta pra ca; ESQ aqui fecha tudo.
 * Cada botao abre uma HUD so, limpa, sem texto saindo das bordas.
 */
@SideOnly(Side.CLIENT)
public class GuiMenuTubo extends GuiScreen {

    private static final int LARG = 204;
    private static final int ALT = 164;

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

        this.buttonList.add(new BotaoTech(1, x0 + 27, y0 + 46, 150, 20, Lingua.t("FILTRO", "FILTER")));
        this.buttonList.add(new BotaoTech(2, x0 + 27, y0 + 70, 150, 20, Lingua.t("TUNEIS DIMENSIONAIS", "DIMENSIONAL TUNNELS")));
        this.buttonList.add(new BotaoTech(3, x0 + 27, y0 + 94, 150, 20, Lingua.t("CONFIGURACOES", "SETTINGS")));
        this.buttonList.add(new BotaoTech(4, x0 + 57, y0 + 134, 90, 16, Lingua.t("FECHAR", "CLOSE")));
    }

    /**
     * Fecha o menu de verdade: avisa o server pra fechar o container dummy
     * (o Forge abre um junto com o menu) e volta pro jogo. Sem o aviso,
     * ficaria uma "janela fantasma" aberta no servidor.
     */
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
            // FILTRO tem slots de verdade (container do servidor): pedimos ao
            // server pra abrir (ele valida a distancia de 8 blocos e responde
            // abrindo a GUI pelo canal do Forge).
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
        if (key == 1) { // ESQ: fecha o menu (avisando o server)
            fecharTudo();
            return;
        }
        super.keyTyped(c, key);
    }

    /** "Bocal: Norte (ENTRADA)" ou "Centro do tubo" quando nao e um bocal. */
    private String linhaBocal() {
        ModoConexao modo = this.te.modos[this.lado];
        if (modo != null && modo.isBocal()) {
            return Lingua.t("Bocal", "Nozzle") + ": " + EstiloTubo.nomeLado(this.lado)
                    + " (" + EstiloTubo.nomeModo(modo) + ")";
        }
        return Lingua.t("Centro do tubo", "Pipe core");
    }

    private String linhaTunel() {
        if (this.te.temTunnel()) {
            return Lingua.t("Tunel", "Tunnel") + ": " + this.te.tunnelNome;
        }
        return Lingua.t("Sem tunel definido", "No tunnel set");
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        EstiloTubo.painel(x0, y0, LARG, ALT);

        this.drawCenteredString(this.fontRendererObj, "OMNIPIPE", x0 + LARG / 2, y0 + 10, EstiloTubo.OURO);
        this.drawCenteredString(this.fontRendererObj, Lingua.t("TUBO UNIVERSAL", "UNIVERSAL PIPE"), x0 + LARG / 2, y0 + 21, EstiloTubo.CIANO);
        this.drawCenteredString(this.fontRendererObj, linhaBocal(), x0 + LARG / 2, y0 + 34, EstiloTubo.TEXTO_CINZA);
        this.drawCenteredString(this.fontRendererObj, linhaTunel(), x0 + LARG / 2, y0 + 122, EstiloTubo.TEXTO_ESCURO);
        this.drawCenteredString(this.fontRendererObj, Lingua.t("ESQ fecha", "ESC closes"), x0 + LARG / 2, y0 + ALT - 10, 0xFF4A545F);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
