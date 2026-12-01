package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.zenyatus.tuborapido.network.PacketFiltroFG;
import com.zenyatus.tuborapido.network.PacketFiltroFGLista;
import com.zenyatus.tuborapido.network.PacketToggleFiltro;

import java.util.ArrayList;

/**
 * OmniPipe v23 - GUI DO FILTRO (emagrecida e mais bonita).
 *
 * O shift+botao-direito agora abre o MENUZINHO do tubo; esta GUI so aparece
 * quando voce escolhe FILTRO la no menu — e so de filtro mesmo:
 *
 *  - Abas ITENS / LIQ / GAS
 *  - ITENS: os 54 slots com scroll (whitelist OU blacklist de itens)
 *  - LIQ/GAS: listas clicaveis com whitelist e blacklist SEPARADAS
 *    (marcar numa tira da outra) — botao direito no Whitelist/Blacklist
 *    limpa o filtro da aba
 *  - v23: BARRINHA DE PESQUISA na aba LIQ/GAS — o modpack inteiro tem
 *    centenas de liquidos/gases; digita "creosote" (ou "creo") e a lista
 *    filtra na hora, sem quebrar a paginacao. Aceita nome bonito OU chave
 *    do fluido, com ou sem acento (Lingua.paraBusca).
 *  - v23: botao WHITELIST verde / BLACKLIST vermelho (degradê suave,
 *    mesmo estilo das HUDs).
 *
 * Tudo que estava amontoado aqui (tunel, prioridade, reserva, toggles,
 * lista de tuneis) foi pro menu: TUNEIS DIMENSIONAIS e CONFIGURACOES.
 * ESQ (ou "Voltar") fecha o container e volta pro menuzinho.
 */
@SideOnly(Side.CLIENT)
public class GuiFiltroTubo extends GuiContainer {

    private static final int FILTRO_Y = 32;   // 1a fileira de slots do filtro
    private static final int INV_Y = 94;      // inventario do jogador
    private static final int HOTBAR_Y = 156;  // hotbar

    private static final int TRACK_X = 176;
    private static final int TRACK_Y = 32;
    private static final int TRACK_H = 54;
    private static final int THUMB_H = 26;
    private static final int MAX_SCROLL = 3; // 6 linhas - 3 visiveis

    private static final int TABS_Y = 18;     // linha das abas

    // abas
    private static final int TAB_ITENS = 0;
    private static final int TAB_FLUIDOS = 1;
    private static final int TAB_GASES = 2;
    private static final int BUSCA_Y = 31;    // barrinha de pesquisa (FG)
    private static final int LISTA_Y = 46;    // 1a linha da lista FG
    private static final int LINHA_H = 10;    // altura de cada linha
    private static final int LINHAS_VIS = 4;  // linhas visiveis (46..86)

    private TileEntityTuboUniversal tileEntity;
    private ContainerFiltroTubo containerFiltro;

    /** Qual BOCAL abriu o menu (0..5) — contexto do cabeçalho. */
    private int ladoBocal;

    private BotaoTech botaoVoltar;
    private BotaoTech botaoModo;
    private BotaoTech botaoTabItens;
    private BotaoTech botaoTabLiquidos;
    private BotaoTech botaoTabGases;

    /** v23: barrinha de pesquisa da aba LIQ/GAS. */
    private CampoTech campoBusca;

    private int tabAtual = TAB_ITENS;
    private int scrollFG = 0;

    private boolean arrastandoThumb = false;
    private int arrasteOffset = 0;
    private boolean arrastandoThumbFG = false;
    private int arrasteOffsetFG = 0;

    // ===== cache da lista filtrada (so re-filtra quando algo muda) =====
    private String[] cacheFiltradas = new String[0];
    private String cacheBusca = null;
    private String[] cacheFonte = null;

    public GuiFiltroTubo(InventoryPlayer inventoryPlayer, TileEntityTuboUniversal te, int lado) {
        super(new ContainerFiltroTubo(inventoryPlayer, te));
        this.tileEntity = te;
        this.ladoBocal = (lado >= 0 && lado <= 5) ? lado : 0;
        this.xSize = 192;
        this.ySize = 182;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.containerFiltro = (ContainerFiltroTubo) this.inventorySlots;
        this.buttonList.clear();
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        this.botaoVoltar = new BotaoTech(20, k + 2, l + 2, 54, 12, Lingua.t("Voltar", "Back"));
        this.buttonList.add(this.botaoVoltar);

        // ===== linha das abas: ITENS | LIQ | GAS | Whitelist/Blacklist =====
        // (LIQ um pouco mais larga: "FLUID" em ingles cabe sem cortar)
        this.botaoTabItens = new BotaoTech(10, k + 2, l + TABS_Y, 42, 12, Lingua.t("ITENS", "ITEMS"));
        this.buttonList.add(this.botaoTabItens);
        this.botaoTabLiquidos = new BotaoTech(11, k + 46, l + TABS_Y, 38, 12, Lingua.t("LIQ", "FLUID"));
        this.buttonList.add(this.botaoTabLiquidos);
        this.botaoTabGases = new BotaoTech(12, k + 86, l + TABS_Y, 34, 12, Lingua.t("GAS", "GAS"));
        this.buttonList.add(this.botaoTabGases);

        String textoModo = this.tileEntity.filtroModoWhitelist ? "Whitelist" : "Blacklist";
        this.botaoModo = new BotaoTech(0, k + 122, l + TABS_Y, 68, 12, textoModo);
        this.buttonList.add(this.botaoModo);

        // v23: barrinha de pesquisa da lista de liquidos/gases
        this.campoBusca = new CampoTech(this.fontRendererObj, k + 4, l + BUSCA_Y, 118, 12);
        this.campoBusca.setMaxStringLength(24);
        this.campoBusca.setText("");

        this.containerFiltro.setScroll(0);
        this.containerFiltro.setItensVisiveis(this.tabAtual == TAB_ITENS);

        // estado do filtro de fluidos/gases (v19)
        TuboRapido.network.sendToServer(new PacketFiltroFG(
                this.tileEntity.xCoord, this.tileEntity.yCoord, this.tileEntity.zCoord,
                PacketFiltroFG.ACAO_PEDIDO, PacketFiltroFG.TIPO_FLUIDO, ""));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.campoBusca != null) this.campoBusca.updateCursorCounter();
    }

    private void trocarAba(int nova) {
        this.tabAtual = nova;
        this.scrollFG = 0;
        if (nova == TAB_ITENS && this.campoBusca != null) {
            this.campoBusca.setFocused(false); // nao digitar no invisivel
        }
        if (this.containerFiltro != null) {
            this.containerFiltro.setItensVisiveis(nova == TAB_ITENS);
        }
    }

    /** Chaves da lista da aba atual (fluidos ou gases). */
    private String[] chavesDaAba() {
        if (this.tabAtual == TAB_FLUIDOS) return PacketFiltroFGLista.fluidos;
        if (this.tabAtual == TAB_GASES) return PacketFiltroFGLista.gases;
        return new String[0];
    }

    /**
     * v23: chaves da aba JÁ FILTRADAS pela barrinha de pesquisa. Casou por
     * nome bonito OU pela chave crua, sem acento e sem maiuscula/minuscula
     * (Lingua.paraBusca). Com cache: so re-filtra quando o texto muda ou
     * quando a lista do servidor chega/atualiza (array novo).
     */
    private String[] chavesVisiveis() {
        String[] todas = chavesDaAba();
        String busca = (this.campoBusca != null) ? this.campoBusca.getText().trim() : "";
        if (busca.isEmpty()) return todas;

        if (this.cacheFonte == todas && this.cacheBusca != null && this.cacheBusca.equals(busca)) {
            return this.cacheFiltradas;
        }

        String alvo = Lingua.paraBusca(busca);
        ArrayList<String> filtradas = new ArrayList<String>();
        for (int i = 0; i < todas.length; i++) {
            String nome = (this.tabAtual == TAB_FLUIDOS)
                    ? PacketFiltroFGLista.nomeBonitoFluido(todas[i])
                    : PacketFiltroFGLista.nomeBonitoGas(todas[i]);
            if (Lingua.paraBusca(nome).contains(alvo)
                    || Lingua.paraBusca(todas[i]).contains(alvo)) {
                filtradas.add(todas[i]);
            }
        }
        this.cacheFiltradas = filtradas.toArray(new String[filtradas.size()]);
        this.cacheBusca = busca;
        this.cacheFonte = todas;

        // a lista encolheu: segura o scroll na nova faixa
        int max = this.cacheFiltradas.length - LINHAS_VIS;
        if (this.scrollFG > max) this.scrollFG = max < 0 ? 0 : max;
        return this.cacheFiltradas;
    }

    /** Filtro da aba atual = lista do MODO (whitelist OU blacklist separadas). */
    private boolean fgNoFiltro(String chave) {
        String[] filtro = null;
        if (this.tabAtual == TAB_FLUIDOS) {
            filtro = PacketFiltroFGLista.fluidosWhite
                    ? PacketFiltroFGLista.fluidosFiltroW : PacketFiltroFGLista.fluidosFiltroB;
        } else if (this.tabAtual == TAB_GASES) {
            filtro = PacketFiltroFGLista.gasesWhite
                    ? PacketFiltroFGLista.gasesFiltroW : PacketFiltroFGLista.gasesFiltroB;
        }
        if (filtro == null) return false;
        for (int i = 0; i < filtro.length; i++) {
            if (filtro[i].equals(chave)) return true;
        }
        return false;
    }

    private boolean fgWhitelist() {
        return (this.tabAtual == TAB_FLUIDOS) ? PacketFiltroFGLista.fluidosWhite : PacketFiltroFGLista.gasesWhite;
    }

    private byte tipoDaAba() {
        return (this.tabAtual == TAB_FLUIDOS) ? PacketFiltroFG.TIPO_FLUIDO : PacketFiltroFG.TIPO_GAS;
    }

    private int scrollMaxFG() {
        int n = chavesVisiveis().length;
        int max = n - LINHAS_VIS;
        return max < 0 ? 0 : max;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            // modo whitelist/blacklist da aba atual
            if (this.tabAtual == TAB_ITENS) {
                // v44: flip otimista NO CLIENTE — o botao muda NA HORA. O
                // filtro sempre FUNCIONOU no servidor, mas o botao lia o
                // campo do tubo DO CLIENTE, que nunca era avisado da troca
                // (o "eu clico e nao muda pra blacklist" do dono). Agora o
                // servidor manda o pacote de sincronizacao do
                // markBlockForUpdate logo depois e sobrescreve com a
                // verdade. A guarda de distancia e a MESMA do servidor (8
                // blocos): clique que seria recusado la nao mexe no botao.
                if (this.mc != null && this.mc.thePlayer != null
                        && this.mc.thePlayer.getDistanceSq(
                                this.tileEntity.xCoord + 0.5,
                                this.tileEntity.yCoord + 0.5,
                                this.tileEntity.zCoord + 0.5) <= 64.0) {
                    this.tileEntity.filtroModoWhitelist = !this.tileEntity.filtroModoWhitelist;
                }
                TuboRapido.network.sendToServer(new PacketToggleFiltro(
                        this.tileEntity.xCoord, this.tileEntity.yCoord, this.tileEntity.zCoord));
            } else {
                TuboRapido.network.sendToServer(new PacketFiltroFG(
                        this.tileEntity.xCoord, this.tileEntity.yCoord, this.tileEntity.zCoord,
                        PacketFiltroFG.ACAO_MODO, tipoDaAba(), ""));
            }
        } else if (button.id == 10) {
            trocarAba(TAB_ITENS);
        } else if (button.id == 11) {
            trocarAba(TAB_FLUIDOS);
        } else if (button.id == 12) {
            trocarAba(TAB_GASES);
        } else if (button.id == 20) {
            voltarAoMenu();
        }
    }

    /**
     * Fecha o container no servidor (igual o vanilla faria) e mostra o
     * menuzinho do tubo — ESQ de novo no menu fecha tudo.
     */
    private void voltarAoMenu() {
        try {
            this.mc.thePlayer.sendQueue.addToSendQueue(
                    new C0DPacketCloseWindow(this.inventorySlots.windowId));
        } catch (Throwable ignorado) {
        }
        this.mc.displayGuiScreen(new GuiMenuTubo(this.tileEntity, this.ladoBocal));
    }

    @Override
    protected void keyTyped(char c, int key) {
        // v23: digitar na pesquisa vem PRIMEIRO (senao o "E" fechava a GUI)
        if (this.campoBusca != null && this.campoBusca.isFocused() && this.tabAtual != TAB_ITENS) {
            String antes = this.campoBusca.getText();
            this.campoBusca.textboxKeyTyped(c, key);
            if (!antes.equals(this.campoBusca.getText())) {
                this.scrollFG = 0; // lista mudou: volta pro topo
            }
            if (key != 1) return; // ESC segue o fluxo normal (fecha)
        }
        // ESQ (ou E) volta pro menuzinho, fechando o container direito
        if (key == 1 || key == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
            voltarAoMenu();
            return;
        }
        super.keyTyped(c, key);
    }

    // ===== SCROLL: roda do mouse sobre a janela =====
    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dw = Mouse.getEventDWheel();
        if (dw == 0) return;

        int mx = Mouse.getEventX() * this.width / Math.max(1, this.mc.displayWidth);
        int my = this.height - Mouse.getEventY() * this.height / Math.max(1, this.mc.displayHeight) - 1;
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        if (mx >= k && mx <= k + this.xSize && my >= l && my <= l + this.ySize) {
            if (this.tabAtual == TAB_ITENS) {
                if (this.containerFiltro != null) {
                    setScroll(getScroll() + (dw > 0 ? -1 : 1));
                }
            } else {
                int novo = this.scrollFG + (dw > 0 ? -1 : 1);
                if (novo < 0) novo = 0;
                if (novo > scrollMaxFG()) novo = scrollMaxFG();
                this.scrollFG = novo;
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        super.mouseClicked(mouseX, mouseY, button);

        if (button == 0) {
            // ===== v23: foco da barrinha de pesquisa (aba LIQ/GAS) =====
            boolean clickBusca = this.campoBusca != null && this.tabAtual != TAB_ITENS
                    && mouseX >= k + 3 && mouseX <= k + 123
                    && mouseY >= l + BUSCA_Y - 1 && mouseY <= l + BUSCA_Y + 13;
            if (this.campoBusca != null && this.tabAtual != TAB_ITENS) {
                this.campoBusca.setFocused(clickBusca);
                if (clickBusca) this.campoBusca.mouseClicked(mouseX, mouseY, button);
            }

            // ===== lista de fluidos/gases: clique na linha = toggle =====
            if (this.tabAtual != TAB_ITENS) {
                int tx0 = k + 4, tx1 = k + 170;
                int ty0 = l + LISTA_Y, ty1 = l + LISTA_Y + LINHAS_VIS * LINHA_H;
                if (mouseX >= tx0 && mouseX <= tx1 && mouseY >= ty0 && mouseY <= ty1) {
                    int linha = (mouseY - ty0) / LINHA_H;
                    int idx = this.scrollFG + linha;
                    String[] chaves = chavesVisiveis();
                    if (idx >= 0 && idx < chaves.length) {
                        TuboRapido.network.sendToServer(new PacketFiltroFG(
                                this.tileEntity.xCoord, this.tileEntity.yCoord, this.tileEntity.zCoord,
                                PacketFiltroFG.ACAO_TOGGLE, tipoDaAba(), chaves[idx]));
                    }
                    return;
                }

                // ===== scrollbar da lista FG =====
                int fx0 = k + TRACK_X, fx1 = fx0 + 8;
                int fy0 = l + TRACK_Y, fy1 = fy0 + TRACK_H;
                if (mouseX >= fx0 && mouseX <= fx1 && mouseY >= fy0 && mouseY <= fy1) {
                    int max = scrollMaxFG();
                    if (max > 0) {
                        int ty = thumbYFG();
                        if (mouseY >= ty && mouseY <= ty + THUMB_H) {
                            this.arrastandoThumbFG = true;
                            this.arrasteOffsetFG = mouseY - ty;
                        } else if (mouseY < ty) {
                            this.scrollFG = Math.max(0, this.scrollFG - 1);
                        } else {
                            this.scrollFG = Math.min(max, this.scrollFG + 1);
                        }
                    }
                }
                return;
            }

            // ===== scrollbar dos itens (aba ITENS) =====
            if (this.containerFiltro != null) {
                int tx0 = k + TRACK_X, tx1 = tx0 + 8;
                int ty0 = l + TRACK_Y, ty1 = ty0 + TRACK_H;

                if (mouseX >= tx0 && mouseX <= tx1 && mouseY >= ty0 && mouseY <= ty1) {
                    int ty = thumbY();
                    if (mouseY >= ty && mouseY <= ty + THUMB_H) {
                        this.arrastandoThumb = true;
                        this.arrasteOffset = mouseY - ty;
                    } else if (mouseY < ty) {
                        setScroll(getScroll() - 1);
                    } else {
                        setScroll(getScroll() + 1);
                    }
                }
            }
        } else if (button == 1) {
            // ===== botao DIREITO no Whitelist/Blacklist = LIMPAR o filtro =====
            if (this.botaoModo != null) {
                int bx0 = k + 122, by0 = l + TABS_Y;
                if (mouseX >= bx0 && mouseX <= bx0 + 68 && mouseY >= by0 && mouseY <= by0 + 12) {
                    byte tipo = (this.tabAtual == TAB_ITENS) ? PacketFiltroFG.TIPO_ITENS : tipoDaAba();
                    TuboRapido.network.sendToServer(new PacketFiltroFG(
                            this.tileEntity.xCoord, this.tileEntity.yCoord, this.tileEntity.zCoord,
                            PacketFiltroFG.ACAO_LIMPAR, tipo, ""));
                }
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        int l = (this.height - this.ySize) / 2;
        if (this.arrastandoThumb) {
            int rel = mouseY - l - TRACK_Y - this.arrasteOffset;
            int maxRel = TRACK_H - THUMB_H;
            if (maxRel < 1) maxRel = 1;
            setScroll((int) Math.round((double) rel * MAX_SCROLL / maxRel));
            return;
        }
        if (this.arrastandoThumbFG) {
            int rel = mouseY - l - TRACK_Y - this.arrasteOffsetFG;
            int maxRel = TRACK_H - THUMB_H;
            if (maxRel < 1) maxRel = 1;
            int max = scrollMaxFG();
            this.scrollFG = Math.max(0, Math.min(max, (int) Math.round((double) rel * max / maxRel)));
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int button) {
        if (this.arrastandoThumb && button == 0) {
            this.arrastandoThumb = false;
        }
        if (this.arrastandoThumbFG && button == 0) {
            this.arrastandoThumbFG = false;
        }
        super.mouseMovedOrUp(mouseX, mouseY, button);
    }

    private void setScroll(int s) {
        if (this.containerFiltro != null) this.containerFiltro.setScroll(s);
    }

    private int getScroll() {
        return this.containerFiltro != null ? this.containerFiltro.getScroll() : 0;
    }

    private int thumbY() {
        int l = (this.height - this.ySize) / 2;
        return l + TRACK_Y + (getScroll() * (TRACK_H - THUMB_H)) / MAX_SCROLL;
    }

    private int thumbYFG() {
        int l = (this.height - this.ySize) / 2;
        int max = scrollMaxFG();
        if (max <= 0) return l + TRACK_Y;
        return l + TRACK_Y + (this.scrollFG * (TRACK_H - THUMB_H)) / max;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        // título + bocal (cabecalho fino, sem nada amontoado)
        this.drawCenteredString(this.fontRendererObj, Lingua.t("FILTRO", "FILTER"), 96, 4, EstiloTubo.OURO);
        String bocal = Lingua.t("Bocal", "Nozzle") + ": " + EstiloTubo.nomeLado(this.ladoBocal);
        this.fontRendererObj.drawString(bocal,
                this.xSize - this.fontRendererObj.getStringWidth(bocal) - 4, 5, EstiloTubo.TEXTO_ESCURO);

        this.fontRendererObj.drawString(I18n.format("container.inventory"), 6, INV_Y - 8, 4210752);

        String marca = "OMNIPIPE";
        this.fontRendererObj.drawString(marca,
                this.xSize - this.fontRendererObj.getStringWidth(marca) - 2, this.ySize - 8, 0xFF3A424B);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.drawDefaultBackground();

        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize) / 2;

        // ===== painel principal + separador do cabecalho =====
        EstiloTubo.painel(k, l, this.xSize, this.ySize);
        EstiloTubo.separador(k + 2, l + 16, this.xSize - 4);

        // ===== area central: slots (aba ITENS) ou lista FG =====
        if (this.tabAtual == TAB_ITENS) {
            EstiloTubo.grade(k + 5, l + FILTRO_Y - 1, 9, 3); // filtro visivel
        } else {
            desenharListaFG(k, l);
        }
        EstiloTubo.grade(k + 5, l + INV_Y - 1, 9, 3);   // inventario
        EstiloTubo.grade(k + 5, l + HOTBAR_Y - 1, 9, 1); // hotbar

        // ===== SCROLLBAR =====
        int tx = k + TRACK_X;
        int ty = l + TRACK_Y;
        Gui.drawRect(tx, ty, tx + 8, ty + TRACK_H, 0xFF0A0D12);
        Gui.drawRect(tx, ty, tx + 8, ty + 1, 0xFF232C38);
        Gui.drawRect(tx, ty + TRACK_H - 1, tx + 8, ty + TRACK_H, EstiloTubo.CASCA);
        int thumb = (this.tabAtual == TAB_ITENS) ? thumbY() : thumbYFG();
        Gui.drawRect(tx + 1, thumb, tx + 7, thumb + THUMB_H, EstiloTubo.CIANO);
        Gui.drawRect(tx + 1, thumb, tx + 7, thumb + 1, 0xFF9CE9FF);
        Gui.drawRect(tx + 1, thumb + THUMB_H - 1, tx + 7, thumb + THUMB_H, 0xFF0F9BD8);

        // ===== rotulos dinamicos dos botoes =====
        // aba ativa fica DOURADA (nao usa prefixo "> " pra nao estourar o botao)
        if (this.botaoTabItens != null) {
            this.botaoTabItens.displayString = Lingua.t("ITENS", "ITEMS");
            this.botaoTabItens.ouro = (this.tabAtual == TAB_ITENS);
        }
        if (this.botaoTabLiquidos != null) {
            this.botaoTabLiquidos.displayString = Lingua.t("LIQ", "FLUID");
            this.botaoTabLiquidos.ouro = (this.tabAtual == TAB_FLUIDOS);
        }
        if (this.botaoTabGases != null) {
            this.botaoTabGases.displayString = Lingua.t("GAS", "GAS");
            this.botaoTabGases.ouro = (this.tabAtual == TAB_GASES);
        }
        if (this.botaoModo != null) {
            boolean white;
            if (this.tabAtual == TAB_ITENS) {
                white = this.tileEntity.filtroModoWhitelist;
            } else {
                white = fgWhitelist();
            }
            // v23: Whitelist = VERDE, Blacklist = VERMELHO (degradê suave)
            this.botaoModo.displayString = white ? "Whitelist" : "Blacklist";
            this.botaoModo.verde = white;
            this.botaoModo.vermelho = !white;
        }
    }

    /** Lista de fluidos/gases da aba atual: linhas clicaveis com marcador. */
    private void desenharListaFG(int k, int l) {
        EstiloTubo.embutido(k + 4, l + LISTA_Y - 2, 168, LINHAS_VIS * LINHA_H + 2);

        String[] todas = chavesDaAba();
        String[] chaves = chavesVisiveis();

        // v23: barrinha de pesquisa (por cima do painel embutido) + contador
        if (this.campoBusca != null) {
            this.campoBusca.drawTextBox();
            if (this.campoBusca.getText().isEmpty() && !this.campoBusca.isFocused()) {
                this.fontRendererObj.drawString(Lingua.t("Pesquisar...", "Search..."),
                        k + 7, l + BUSCA_Y + 2, EstiloTubo.TEXTO_ESCURO);
            }
            String contador = chaves.length + "/" + todas.length;
            this.fontRendererObj.drawString(contador,
                    k + 170 - this.fontRendererObj.getStringWidth(contador),
                    l + BUSCA_Y + 2, EstiloTubo.TEXTO_ESCURO);
        }

        if (todas.length == 0) {
            String aviso = (this.tabAtual == TAB_GASES)
                    ? EnumChatFormatting.GRAY + Lingua.t("Mekanism ausente (sem gases)", "Mekanism missing (no gases)")
                    : EnumChatFormatting.GRAY + Lingua.t("Nenhum fluido registrado", "No fluids registered");
            this.fontRendererObj.drawString(aviso, k + 10, l + LISTA_Y + 14, 0xFFFFFF);
            return;
        }

        if (chaves.length == 0) {
            // tem fluidos, mas a pesquisa nao achou nenhum
            this.fontRendererObj.drawString(EnumChatFormatting.GRAY
                    + Lingua.t("Nenhum resultado", "No results"),
                    k + 10, l + LISTA_Y + 14, 0xFFFFFF);
            return;
        }

        boolean white = fgWhitelist();

        for (int i = 0; i < LINHAS_VIS; i++) {
            int idx = this.scrollFG + i;
            if (idx >= chaves.length) break;

            String chave = chaves[idx];
            boolean noFiltro = fgNoFiltro(chave);

            int ly = l + LISTA_Y + i * LINHA_H;

            // linha de fundo alternada
            if (i % 2 == 0) {
                Gui.drawRect(k + 5, ly - 1, k + 171, ly + LINHA_H - 1, 0xFF10161E);
            }

            // marcador (quadradinho) — cor da lista ATUAL
            int corMarca = noFiltro ? (white ? 0xFF3CE85C : 0xFFFF4632) : 0xFF3A424B;
            Gui.drawRect(k + 7, ly + 1, k + 12, ly + 6, corMarca);
            Gui.drawRect(k + 8, ly + 2, k + 11, ly + 5, 0xFF0A0D12);
            Gui.drawRect(k + 8, ly + 2, k + 11, ly + 5, corMarca);

            // nome (nunca deixa o texto vazar da area da lista)
            String nome = (this.tabAtual == TAB_FLUIDOS)
                    ? PacketFiltroFGLista.nomeBonitoFluido(chave)
                    : PacketFiltroFGLista.nomeBonitoGas(chave);
            String cor = noFiltro
                    ? (white ? EnumChatFormatting.GREEN.toString() : EnumChatFormatting.RED.toString())
                    : EnumChatFormatting.WHITE.toString();
            this.fontRendererObj.drawString(
                    this.fontRendererObj.trimStringToWidth(cor + nome, 148),
                    k + 16, ly + 1, 0xFFFFFF);
        }
    }
}
