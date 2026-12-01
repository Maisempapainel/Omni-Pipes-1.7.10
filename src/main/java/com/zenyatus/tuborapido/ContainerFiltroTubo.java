// ========== ARQUIVO: ContainerFiltroTubo.java (OmniPipe v22 - MENU) ==========
// 54 slots de filtro de ITENS continuam existindo, mas so 3 fileiras (27)
// ficam visiveis. As demais sao posicionadas fora da tela e entram em cena
// conforme o scroll. Quando a GUI esta na aba LIQUIDOS ou GASES, TODOS os 54
// slots saem da tela (o espaco vira a lista de fluidos/gases).
// Shift-click e cliques continuam 100% funcionais (logica por indice).
// v22: a GUI do filtro emagreceu (so abas + slots) porque tunel/prio/reserva/
// toggles foram pro MENU -> layout ficou mais alto pros slots.
package com.zenyatus.tuborapido;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

public class ContainerFiltroTubo extends Container {

    private final TileEntityTuboUniversal tileEntity;
    private static final int TAMANHO_FILTRO = 54;

    public static final int LINHAS_TOTAIS = 6;
    public static final int LINHAS_VISIVEIS = 3;
    public static final int SCROLL_MAX = LINHAS_TOTAIS - LINHAS_VISIVEIS; // 3

    // layout (igual ao da GUI) — v22: GUI mais compacta (sem linhas de tunel/
    // prioridade/reserva/toggles: tudo isso migrou pro menuzinho)
    private static final int FILTRO_X = 6;
    private static final int FILTRO_Y = 32;
    private static final int INV_Y = 94;
    private static final int HOTBAR_Y = 156;

    private int scrollAtual = 0;
    private boolean itensVisiveis = true;

    public ContainerFiltroTubo(InventoryPlayer inventoryPlayer, TileEntityTuboUniversal te) {
        this.tileEntity = te;
        te.openInventory();

        // Slots do Filtro (posicoes aplicadas pelo scroll)
        for (int i = 0; i < TAMANHO_FILTRO; ++i) {
            this.addSlotToContainer(new SlotFiltro(te, i, 0, 0));
        }

        // Slots do Inventário do Jogador
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlotToContainer(new Slot(inventoryPlayer, j + i * 9 + 9, FILTRO_X + j * 18, INV_Y + i * 18));
            }
        }
        // Hotbar
        for (int i = 0; i < 9; ++i) {
            this.addSlotToContainer(new Slot(inventoryPlayer, i, FILTRO_X + i * 18, HOTBAR_Y));
        }

        aplicarScroll();
    }

    /** Define o scroll (0..3) e reposiciona as 54 slots do filtro. */
    public void setScroll(int novoScroll) {
        if (novoScroll < 0) novoScroll = 0;
        if (novoScroll > SCROLL_MAX) novoScroll = SCROLL_MAX;
        this.scrollAtual = novoScroll;
        aplicarScroll();
    }

    public int getScroll() {
        return this.scrollAtual;
    }

    /** v19: mostra ou esconde os slots do filtro de itens (abas da GUI). */
    public void setItensVisiveis(boolean visiveis) {
        this.itensVisiveis = visiveis;
        aplicarScroll();
    }

    private void aplicarScroll() {
        for (int i = 0; i < TAMANHO_FILTRO; i++) {
            Slot slot = (Slot) this.inventorySlots.get(i);
            int linha = i / 9;
            if (itensVisiveis && linha >= scrollAtual && linha < scrollAtual + LINHAS_VISIVEIS) {
                slot.xDisplayPosition = FILTRO_X + (i % 9) * 18;
                slot.yDisplayPosition = FILTRO_Y + (linha - scrollAtual) * 18;
            } else {
                // fora da tela: nao desenha, nao clica, nao da tooltip
                slot.xDisplayPosition = -2000;
                slot.yDisplayPosition = -2000;
            }
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return null;
        }

        ItemStack stackOriginal = slot.getStack();
        ItemStack stackCopia = stackOriginal.copy();

        // Shift+Click de DENTRO DO FILTRO para o INVENTÁRIO
        if (index < TAMANHO_FILTRO) {
            if (!this.mergeItemStack(stackOriginal, TAMANHO_FILTRO, this.inventorySlots.size(), true)) {
                return null;
            }
            slot.onSlotChange(stackOriginal, stackCopia);
        }
        // Shift+Click de DENTRO DO INVENTÁRIO para o FILTRO
        else {
            if (this.tileEntity.filtroModoWhitelist) {
                if (this.tileEntity.blacklistContemItem(stackOriginal)) {
                    if (!player.worldObj.isRemote) {
                        ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.jaBlacklist");
                        msg.getChatStyle().setColor(EnumChatFormatting.RED);
                        player.addChatMessage(msg);
                    }
                    return null;
                }
                if (this.tileEntity.whitelistContemItem(stackOriginal)) return null;
            } else {
                if (this.tileEntity.whitelistContemItem(stackOriginal)) {
                    if (!player.worldObj.isRemote) {
                        ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.jaWhitelist");
                        msg.getChatStyle().setColor(EnumChatFormatting.RED);
                        player.addChatMessage(msg);
                    }
                    return null;
                }
                if (this.tileEntity.blacklistContemItem(stackOriginal)) return null;
            }

            ItemStack paraFiltro = stackOriginal.copy();
            paraFiltro.stackSize = 1;

            if (!this.mergeItemStack(paraFiltro, 0, TAMANHO_FILTRO, false)) {
                return null;
            }

            stackOriginal.stackSize--;
        }

        if (stackOriginal.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }

        slot.onPickupFromSlot(player, stackCopia);
        return stackCopia;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.tileEntity.isUseableByPlayer(player);
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.tileEntity.closeInventory();
    }

    // Slot customizado que só aceita 1 item e sem duplicados
    public class SlotFiltro extends Slot {
        private final TileEntityTuboUniversal tubo;
        /** Indice capturado no construtor — o slotIndex do Slot do 1.7.10 e
         * PRIVATE (nao compila lendo this.slotIndex); guardar o nosso e o
         * padrao dos mods 1.7.10. */
        private final int indice;

        public SlotFiltro(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
            this.indice = index;
            this.tubo = (inventory instanceof TileEntityTuboUniversal) ? (TileEntityTuboUniversal) inventory : null;
        }

        // v40: o IInventory do tubo não entrega mais o FILTRO pra
        // automação (getStackInSlot/decrStackSize/setInventorySlotContents
        // só respondem pela faixa do BUFFER, slots 54..62). A GUI continua
        // funcionando porque o SlotFiltro roteia leitura/escrita/retirada
        // pelos métodos *PeloGui do tubo — automação e GUI não dividem
        // mais a mesma porta (era por ela que o ME Interface do AE2
        // empurrava os ingredientes do padrão DENTRO do filtro).
        @Override
        public ItemStack getStack() {
            return this.tubo != null ? this.tubo.lerFiltroPeloGui(this.indice) : super.getStack();
        }

        @Override
        public void putStack(ItemStack stack) {
            if (this.tubo != null) {
                this.tubo.gravarFiltroPeloGui(this.indice, stack);
                this.onSlotChanged();
            } else {
                super.putStack(stack);
            }
        }

        @Override
        public ItemStack decrStackSize(int amount) {
            return this.tubo != null ? this.tubo.tirarFiltroPeloGui(this.indice) : super.decrStackSize(amount);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            if (tubo == null) return false;
            if (tubo.filtroModoWhitelist) {
                return !tubo.blacklistContemItem(stack) && !tubo.whitelistContemItem(stack);
            } else {
                return !tubo.whitelistContemItem(stack) && !tubo.blacklistContemItem(stack);
            }
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }
    }
}
