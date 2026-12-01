package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Mouse;

import com.zenyatus.tuborapido.network.PacketTunnel;
import com.zenyatus.tuborapido.network.PacketTunnelLista;

import java.util.ArrayList;
import java.util.List;

/**
 * HUD DE TUNEIS DIMENSIONAIS DO OMNIPIPE OS.
 * Clique esquerdo na lista define o tunel neste bocal; clique direito localiza
 * todos os bocais daquele tunel no chat e os destaca piscando no mundo.
 */
@SideOnly(Side.CLIENT)
public class GuiTuneisTubo extends GuiScreen {

    private static final int LARG = 242;
    private static final int ALT = 204;
    private static final int TRACK_X = 224;
    private static final int TRACK_Y = 88;
    private static final int TRACK_H = 88;
    private static final int THUMB_H = 26;
    private static final int LISTA_Y = 86;
    private static final int LINHA_H = 11;
    private static final int LINHAS_VIS = 8;

    private final TileEntityTuboUniversal te;
    private final int lado;

    private CampoTech campoNome;
    private int scrollTuneis = 0;
    private boolean arrastandoThumbTuneis = false;
    private int arrasteOffsetTuneis = 0;

    private String msgConfirmacao = null;
    private long msgConfirmacaoAte = 0L;

    public GuiTuneisTubo(TileEntityTuboUniversal te, int lado) {
        this.te = te;
        this.lado = (lado >= 0 && lado <= 5) ? lado : 0;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        this.buttonList.add(new BotaoTech(0, x0 + 6, y0 + 6, 56, 14, Lingua.t("Voltar", "Back")));
        this.buttonList.add(new BotaoTech(1, x0 + 120, y0 + 36, 56, 14, Lingua.t("DEFINIR", "SET")).ouro());
        this.buttonList.add(new BotaoTech(2, x0 + 180, y0 + 36, 54, 14, Lingua.t("REMOVER", "REMOVE")).perigo());

        this.campoNome = new CampoTech(this.fontRendererObj, x0 + 8, y0 + 36, 106, 14);
        this.campoNome.setMaxStringLength(16);
        this.campoNome.setText(this.te.temTunnel() ? this.te.tunnelNome : "");
        this.campoNome.setFocused(true);

        this.scrollTuneis = 0;

        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 2, ""));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.campoNome != null) this.campoNome.updateCursorCounter();
    }

    private void definirTunel() {
        if (this.campoNome == null) return;
        String txt = this.campoNome.getText().trim();
        if (txt.isEmpty()) return;
        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 0, txt));
        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 2, ""));
    }

    private void removerTunel() {
        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 1, ""));
        if (this.campoNome != null) this.campoNome.setText("");
        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 2, ""));
    }

    private void definirTunelDaLista(TileEntityTuboUniversal.TunelInfo tunel) {
        if (tunel == null || tunel.nome == null || tunel.nome.isEmpty()) return;
        TuboRapido.network.sendToServer(new PacketTunnel(
                this.te.xCoord, this.te.yCoord, this.te.zCoord, (byte) 0, tunel.nome));
        if (this.campoNome != null) this.campoNome.setText(tunel.nome);
        this.msgConfirmacao = tunel.nome;
        this.msgConfirmacaoAte = System.currentTimeMillis() + 2500L;
    }

    private void voltar() {
        this.mc.displayGuiScreen(new GuiMenuTubo(this.te, this.lado));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            voltar();
        } else if (button.id == 1) {
            definirTunel();
        } else if (button.id == 2) {
            removerTunel();
        }
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (this.campoNome != null && this.campoNome.isFocused()) {
            this.campoNome.textboxKeyTyped(c, key);
            this.campoNome.setText(this.campoNome.getText().replaceAll("[^0-9a-zA-Z_\\-]", ""));
            if (key == 28 || key == 156) {
                definirTunel();
            }
            if (key != 1) return;
        }
        if (key == 1) {
            voltar();
            return;
        }
        super.keyTyped(c, key);
    }

    private int scrollMaxTuneis() {
        int n = PacketTunnelLista.ultimos.length;
        int max = n - LINHAS_VIS;
        return max < 0 ? 0 : max;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dw = Mouse.getEventDWheel();
        if (dw == 0) return;

        int mx = Mouse.getEventX() * this.width / Math.max(1, this.mc.displayWidth);
        int my = this.height - Mouse.getEventY() * this.height / Math.max(1, this.mc.displayHeight) - 1;
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;
        if (mx >= x0 && mx <= x0 + LARG && my >= y0 && my <= y0 + ALT) {
            int novo = this.scrollTuneis + (dw > 0 ? -1 : 1);
            if (novo < 0) novo = 0;
            if (novo > scrollMaxTuneis()) novo = scrollMaxTuneis();
            this.scrollTuneis = novo;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        if (this.campoNome != null && button == 0) {
            boolean clickCampo = mouseX >= x0 + 7 && mouseX <= x0 + 115
                    && mouseY >= y0 + 35 && mouseY <= y0 + 51;
            this.campoNome.setFocused(clickCampo);
            if (clickCampo) this.campoNome.mouseClicked(mouseX, mouseY, button);
        }

        super.mouseClicked(mouseX, mouseY, button);

        if (button == 0 || button == 1) {
            int tx0 = x0 + 6, tx1 = x0 + 218;
            int ty0 = y0 + LISTA_Y, ty1 = ty0 + LINHAS_VIS * LINHA_H;
            if (mouseX >= tx0 && mouseX <= tx1 && mouseY >= ty0 && mouseY <= ty1) {
                int linha = (mouseY - ty0) / LINHA_H;
                int idx = this.scrollTuneis + linha;
                TileEntityTuboUniversal.TunelInfo[] tuneis = PacketTunnelLista.ultimos;
                if (idx >= 0 && idx < tuneis.length) {
                    if (button == 0) {
                        definirTunelDaLista(tuneis[idx]);
                    } else {
                        localizarTunel(tuneis[idx]);
                    }
                }
                return;
            }
        }

        if (button == 0) {
            int fx0 = x0 + TRACK_X, fx1 = fx0 + 8;
            int fy0 = y0 + TRACK_Y, fy1 = fy0 + TRACK_H;
            if (mouseX >= fx0 && mouseX <= fx1 && mouseY >= fy0 && mouseY <= fy1) {
                int max = scrollMaxTuneis();
                if (max > 0) {
                    int ty = thumbYTuneis();
                    if (mouseY >= ty && mouseY <= ty + THUMB_H) {
                        this.arrastandoThumbTuneis = true;
                        this.arrasteOffsetTuneis = mouseY - ty;
                    } else if (mouseY < ty) {
                        this.scrollTuneis = Math.max(0, this.scrollTuneis - 1);
                    } else {
                        this.scrollTuneis = Math.min(max, this.scrollTuneis + 1);
                    }
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (this.arrastandoThumbTuneis) {
            int y0 = (this.height - ALT) / 2;
            int rel = mouseY - y0 - TRACK_Y - this.arrasteOffsetTuneis;
            int maxRel = TRACK_H - THUMB_H;
            if (maxRel < 1) maxRel = 1;
            int max = scrollMaxTuneis();
            this.scrollTuneis = Math.max(0, Math.min(max,
                    (int) Math.round((double) rel * max / maxRel)));
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int button) {
        if (this.arrastandoThumbTuneis && button == 0) {
            this.arrastandoThumbTuneis = false;
        }
        super.mouseMovedOrUp(mouseX, mouseY, button);
    }

    private int thumbYTuneis() {
        int y0 = (this.height - ALT) / 2;
        int max = scrollMaxTuneis();
        if (max <= 0) return y0 + TRACK_Y;
        return y0 + TRACK_Y + (this.scrollTuneis * (TRACK_H - THUMB_H)) / max;
    }

    private void localizarTunel(TileEntityTuboUniversal.TunelInfo tunel) {
        if (tunel == null || this.mc == null || this.mc.thePlayer == null) return;
        for (int i = 0; i < tunel.bocais.size(); i++) {
            TileEntityTuboUniversal.BocalTunel b = tunel.bocais.get(i);
            String distStr;
            if (this.mc.thePlayer.dimension == b.dim) {
                double dx = this.mc.thePlayer.posX - (b.x + 0.5);
                double dy = this.mc.thePlayer.posY - (b.y + 0.5);
                double dz = this.mc.thePlayer.posZ - (b.z + 0.5);
                int dist = (int) Math.sqrt(dx * dx + dy * dy + dz * dz);
                distStr = dist + Lingua.t(" blocos de voce", " blocks away");
            } else {
                distStr = Lingua.t("outra dimensao", "another dimension");
            }
            this.mc.thePlayer.addChatMessage(new ChatComponentText(
                    EnumChatFormatting.GOLD + Lingua.t("Tunel", "Tunnel") + " '" + tunel.nome + "': " + EnumChatFormatting.YELLOW
                            + "X " + b.x + "  Y " + b.y + "  Z " + b.z
                            + EnumChatFormatting.GRAY + "  - " + b.dimNome + " (" + distStr + ")"));
        }
        this.mc.thePlayer.addChatMessage(new ChatComponentText(
                EnumChatFormatting.AQUA + (tunel.bocais.size() > 1
                        ? Lingua.t("Todos os " + tunel.bocais.size() + " bocais deste tunel estao piscando!",
                                "All " + tunel.bocais.size() + " nozzles of this tunnel are blinking!")
                        : Lingua.t("O bocal esta piscando no mundo!", "The nozzle is blinking in the world!"))));
        HookCliente.piscarBocais(tunel.bocais);
    }

    private String formatarLinhaTunnel() {
        String prefixo;
        if (this.te.temTunnel()) {
            String dono = this.te.tunnelDonoNome;
            String sufixo = "";
            if (dono != null && !dono.isEmpty()
                    && this.mc != null && this.mc.thePlayer != null
                    && !dono.equals(this.mc.thePlayer.getCommandSenderName())) {
                sufixo = EnumChatFormatting.GRAY + " (" + dono + ")";
            } else if (dono == null || dono.isEmpty()) {
                sufixo = EnumChatFormatting.GRAY + Lingua.t(" (publico)", " (public)");
            }
            prefixo = EnumChatFormatting.GOLD + Lingua.t("Tunel", "Tunnel") + ": " + EnumChatFormatting.YELLOW
                    + this.te.tunnelNome + sufixo;
        } else {
            prefixo = EnumChatFormatting.GOLD + Lingua.t("Tunel", "Tunnel") + ": "
                    + EnumChatFormatting.GRAY + Lingua.t("sem vinculo", "not linked");
        }
        int ativos = -1;
        if (this.te.temTunnel()) {
            TileEntityTuboUniversal.TunelInfo[] tuneis = PacketTunnelLista.ultimos;
            for (int i = 0; i < tuneis.length; i++) {
                TileEntityTuboUniversal.TunelInfo t = tuneis[i];
                if (this.te.tunnelNome.equals(t.nome)
                        && this.te.tunnelDono.equals(t.donoUuid)) {
                    ativos = t.bocais.size();
                    break;
                }
            }
        }
        if (ativos < 0) {
            return prefixo + EnumChatFormatting.DARK_GRAY + "  |  "
                    + EnumChatFormatting.GRAY + Lingua.t("Ativos", "Active") + ": --";
        }
        return prefixo + EnumChatFormatting.DARK_GRAY + "  |  "
                + EnumChatFormatting.GRAY + Lingua.t("Ativos", "Active") + ": " + EnumChatFormatting.WHITE + ativos;
    }

    private void desenharListaTuneis(int x0, int y0, int mouseX, int mouseY) {
        EstiloTubo.embutido(x0 + 6, y0 + LISTA_Y - 2, 212, LINHAS_VIS * LINHA_H + 2);
        TileEntityTuboUniversal.TunelInfo[] tuneis = PacketTunnelLista.ultimos;
        if (tuneis.length == 0) {
            this.fontRendererObj.drawString(EnumChatFormatting.GRAY
                    + Lingua.t("Nenhum tunel ativo (defina um acima)",
                            "No active tunnels (set one above)"), x0 + 12, y0 + LISTA_Y + 18, 0xFFFFFF);
            return;
        }
        String meuNome = this.te.tunnelNome;
        String meuDono = this.te.tunnelDono;
        for (int i = 0; i < LINHAS_VIS; i++) {
            int idx = this.scrollTuneis + i;
            if (idx >= tuneis.length) break;

            TileEntityTuboUniversal.TunelInfo t = tuneis[idx];
            boolean eMeuTunelAtual = this.te.temTunnel()
                    && meuNome != null && meuNome.equals(t.nome)
                    && meuDono != null && meuDono.equals(t.donoUuid);
            int ly = y0 + LISTA_Y + i * LINHA_H;
            boolean hover = (mouseX >= x0 + 6 && mouseX <= x0 + 218
                    && mouseY >= ly - 1 && mouseY <= ly + LINHA_H - 1);
            if (i % 2 == 0 || hover || eMeuTunelAtual) {
                int bg = eMeuTunelAtual ? (hover ? 0xFF1A3242 : 0xFF132532) : (hover ? 0xFF182430 : 0xFF0E141D);
                Gui.drawRect(x0 + 7, ly - 1, x0 + 217, ly + LINHA_H - 1, bg);
            }

            int corMarca = eMeuTunelAtual ? EstiloTubo.CIANO : EstiloTubo.OURO;
            Gui.drawRect(x0 + 9, ly + 1, x0 + 14, ly + 6, corMarca);
            Gui.drawRect(x0 + 10, ly + 2, x0 + 13, ly + 5, eMeuTunelAtual ? EstiloTubo.CIANO_BRILHO : corMarca);

            StringBuilder sb = new StringBuilder();
            sb.append(eMeuTunelAtual ? EnumChatFormatting.AQUA : EnumChatFormatting.YELLOW).append(t.nome);
            sb.append(EnumChatFormatting.WHITE).append(" - ").append(t.bocais.size());
            sb.append(t.bocais.size() == 1
                    ? Lingua.t(" bocal", " nozzle") : Lingua.t(" bocais", " nozzles"));
            if (t.donoUuid == null || t.donoUuid.isEmpty()) {
                sb.append(EnumChatFormatting.DARK_GRAY).append(Lingua.t(" (publico)", " (public)"));
            }
            this.fontRendererObj.drawString(
                    this.fontRendererObj.trimStringToWidth(sb.toString(), 196),
                    x0 + 18, ly + 1, 0xFFFFFF);
        }
    }

    private void desenharScrollbar(int x0, int y0) {
        int tx = x0 + TRACK_X;
        int ty = y0 + TRACK_Y;
        Gui.drawRect(tx, ty, tx + 8, ty + TRACK_H, 0xFF080B10);
        Gui.drawRect(tx, ty, tx + 8, ty + 1, 0xFF232C38);
        Gui.drawRect(tx, ty + TRACK_H - 1, tx + 8, ty + TRACK_H, EstiloTubo.CASCA);
        int thumb = thumbYTuneis();
        Gui.drawRect(tx + 1, thumb, tx + 7, thumb + THUMB_H, EstiloTubo.CIANO);
        Gui.drawRect(tx + 1, thumb, tx + 7, thumb + 1, EstiloTubo.CIANO_BRILHO);
        Gui.drawRect(tx + 1, thumb + THUMB_H - 1, tx + 7, thumb + THUMB_H, 0xFF0F82AD);
    }

    private void desenharTooltipLinha(int x0, int y0, int mouseX, int mouseY) {
        if (mouseX < x0 + 6 || mouseX > x0 + 218
                || mouseY < y0 + LISTA_Y || mouseY > y0 + LISTA_Y + LINHAS_VIS * LINHA_H) {
            return;
        }
        int linha = (mouseY - (y0 + LISTA_Y)) / LINHA_H;
        int idx = this.scrollTuneis + linha;
        TileEntityTuboUniversal.TunelInfo[] tuneis = PacketTunnelLista.ultimos;
        if (idx < 0 || idx >= tuneis.length) return;
        TileEntityTuboUniversal.TunelInfo t = tuneis[idx];

        List<String> linhas = new ArrayList<String>();
        linhas.add(EnumChatFormatting.GOLD + Lingua.t("Tunel", "Tunnel") + " '" + t.nome + "'"
                + EnumChatFormatting.GRAY + " - " + t.bocais.size()
                + Lingua.t(" bocal(is)", " nozzle(s)"));
        int maxMostrar = Math.min(t.bocais.size(), 8);
        for (int i = 0; i < maxMostrar; i++) {
            TileEntityTuboUniversal.BocalTunel b = t.bocais.get(i);
            linhas.add(EnumChatFormatting.YELLOW + "X " + b.x + "  Y " + b.y + "  Z " + b.z
                    + EnumChatFormatting.GRAY + "  - " + b.dimNome);
        }
        if (t.bocais.size() > maxMostrar) {
            linhas.add(EnumChatFormatting.DARK_GRAY + "+ " + (t.bocais.size() - maxMostrar)
                    + Lingua.t(" mais...", " more..."));
        }
        linhas.add(EnumChatFormatting.YELLOW + Lingua.t("Clique esq: define este bocal neste tunel",
                "Left click: set this nozzle to this tunnel"));
        linhas.add(EnumChatFormatting.AQUA + Lingua.t("Clique dir: localizar (chat + pisca)",
                "Right click: locate (chat + blink)"));
        this.drawHoveringText(linhas, mouseX, mouseY, this.fontRendererObj);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x0 = (this.width - LARG) / 2;
        int y0 = (this.height - ALT) / 2;

        EstiloTubo.painel(x0, y0, LARG, ALT);
        EstiloTubo.separador(x0 + 6, y0 + 66, LARG - 12);

        this.drawCenteredString(this.fontRendererObj, Lingua.t("TUNEIS DIMENSIONAIS", "DIMENSIONAL TUNNELS"), x0 + 150, y0 + 9, EstiloTubo.OURO);
        this.fontRendererObj.drawString(Lingua.t("Nome do tunel:", "Tunnel name:"), x0 + 8, y0 + 25, EstiloTubo.TEXTO_CINZA);
        this.fontRendererObj.drawString(formatarLinhaTunnel(), x0 + 8, y0 + 55, 0xFFFFFF);
        this.fontRendererObj.drawString(EnumChatFormatting.AQUA + Lingua.t("MEUS TUNEIS", "MY TUNNELS"),
                x0 + 8, y0 + 74, 0xFFFFFF);

        if (this.msgConfirmacao != null && System.currentTimeMillis() < this.msgConfirmacaoAte) {
            String msg = EnumChatFormatting.GREEN + Lingua.t("vinculado: ", "linked: ") + this.msgConfirmacao;
            String recorte = this.fontRendererObj.trimStringToWidth(msg, 120);
            this.fontRendererObj.drawString(recorte,
                    x0 + LARG - this.fontRendererObj.getStringWidth(recorte) - 8,
                    y0 + 74, 0xFFFFFF);
        }

        desenharListaTuneis(x0, y0, mouseX, mouseY);
        desenharScrollbar(x0, y0);

        this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.DARK_GRAY
                + Lingua.t("esq: define  |  dir: localiza  |  ESQ volta",
                        "left: set  |  right: locate  |  ESC back"), x0 + LARG / 2, y0 + ALT - 12, 0xFFFFFF);

        super.drawScreen(mouseX, mouseY, partialTicks);
        if (this.campoNome != null) this.campoNome.drawTextBox();
        desenharTooltipLinha(x0, y0, mouseX, mouseY);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}