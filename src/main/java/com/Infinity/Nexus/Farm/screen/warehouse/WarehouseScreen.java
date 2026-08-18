package com.Infinity.Nexus.Farm.screen.warehouse;

import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.client.PlayerFarmData.ItemEntry;
import com.Infinity.Nexus.Farm.networking.packet.WarehouseActionPacket;
import com.Infinity.Nexus.Farm.screen.manager.utils.NumberFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Popup do warehouse: mostra a lista completa do conteúdo armazenado
 * (item/fluido), botões Limpar/Coletar/Armazenar e, no item warehouse, a lista
 * clicável dos recursos da data do player para armazenar. Sem slots de
 * inventário (diálogo).
 */
public class WarehouseScreen extends AbstractContainerScreen<WarehouseMenu> {

    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 8;
    private static final int PANEL_W = 216;
    private static final int PANEL_H = 244;

    private static final int TITLE_Y = 6;
    private static final int STORAGE_LABEL_Y = 20;

    private static final int ROW_X = 6;
    private static final int ROW_W = 184;
    private static final int ROW_H = 16;
    private static final int MAX_VISIBLE_ROWS = 5;

    private static final int STORAGE_ROW_START_Y = 30;

    private static final int ARROW_X = ROW_X + ROW_W + 4;
    private static final int ARROW_W = 12;
    private static final int ARROW_H = 10;

    private static final int BTN_Y = 116;
    private static final int BTN_W = 64;
    private static final int BTN_H = 16;
    private static final int BTN_GAP = 6;

    private static final int DIVIDER_Y = 140;

    private static final int STORE_LABEL_Y = 146;
    private static final int STORE_ROW_START_Y = 156;

    private int storageScroll = 0;
    private int storeScroll = 0;

    public WarehouseScreen(WarehouseMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = PANEL_W + PANEL_X * 2;
        this.imageHeight = PANEL_H + PANEL_Y * 2;
    }

    @Override
    protected void init() {
        super.init();
        this.storageScroll = 0;
        this.storeScroll = 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int px = leftPos + PANEL_X;
        int py = topPos + PANEL_Y;
        double mx = mouseX;
        double my = mouseY;

        if (inRect(mx, my, px + 6, py + BTN_Y, BTN_W, BTN_H)) {
            menu.sendAction(WarehouseActionPacket.Action.CLEAR, "");
            return true;
        }
        if (inRect(mx, my, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H)) {
            menu.sendAction(WarehouseActionPacket.Action.COLLECT, "");
            return true;
        }
        if (!menu.isFluidWarehouse() && inRect(mx, my, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H)) {
            // Botão "Armazenar" é informativo: a escolha do recurso é feita na lista abaixo.
            return true;
        }

        // Scroll da lista de conteúdo armazenado
        int storageRows = menu.isFluidWarehouse() ? countStoredFluids() : countStoredItems();
        if (storageRows > MAX_VISIBLE_ROWS) {
            if (inRect(mx, my, px + ARROW_X, py + STORAGE_ROW_START_Y, ARROW_W, ARROW_H)) {
                storageScroll = Math.max(0, storageScroll - 1);
                return true;
            }
            if (inRect(mx, my, px + ARROW_X, py + STORAGE_ROW_START_Y + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H)) {
                storageScroll = Math.min(maxScroll(storageRows), storageScroll + 1);
                return true;
            }
        }

        // Lista de armazenar (item warehouse)
        if (!menu.isFluidWarehouse()) {
            List<ItemEntry> items = PlayerFarmData.getClientItems();
            int rowTop = py + STORE_ROW_START_Y;
            if (inRect(mx, my, px + ARROW_X, rowTop, ARROW_W, ARROW_H)) {
                storeScroll = Math.max(0, storeScroll - 1);
                return true;
            }
            if (inRect(mx, my, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H)) {
                storeScroll = Math.min(maxScroll(items.size()), storeScroll + 1);
                return true;
            }
            if (inRect(mx, my, px + ROW_X, rowTop, ROW_W, MAX_VISIBLE_ROWS * ROW_H) && !items.isEmpty()) {
                int idx = (int) ((my - rowTop) / ROW_H) + storeScroll;
                if (idx >= 0 && idx < items.size()) {
                    menu.sendAction(WarehouseActionPacket.Action.STORE, items.get(idx).itemId());
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int px = leftPos + PANEL_X;
        int py = topPos + PANEL_Y;

        if (menu.blockEntity != null
                && inRect(mouseX, mouseY, px + ROW_X, py + STORAGE_ROW_START_Y, ROW_W, MAX_VISIBLE_ROWS * ROW_H)) {
            int rows = menu.isFluidWarehouse() ? countStoredFluids() : countStoredItems();
            if (scrollY > 0) {
                storageScroll = Math.max(0, storageScroll - 1);
            } else if (scrollY < 0) {
                storageScroll = Math.min(maxScroll(rows), storageScroll + 1);
            }
            return true;
        }
        if (!menu.isFluidWarehouse()
                && inRect(mouseX, mouseY, px + ROW_X, py + STORE_ROW_START_Y, ROW_W, MAX_VISIBLE_ROWS * ROW_H)) {
            List<ItemEntry> items = PlayerFarmData.getClientItems();
            if (scrollY > 0) {
                storeScroll = Math.max(0, storeScroll - 1);
            } else if (scrollY < 0) {
                storeScroll = Math.min(maxScroll(items.size()), storeScroll + 1);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int countStoredItems() {
        if (menu.blockEntity == null) {
            return 0;
        }
        return menu.blockEntity.getItemList().size();
    }

    private int countStoredFluids() {
        if (menu.blockEntity == null) {
            return 0;
        }
        int count = 0;
        for (FluidStack fs : menu.blockEntity.getFluidList()) {
            if (!fs.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private int maxScroll(int size) {
        return Math.max(0, size - MAX_VISIBLE_ROWS);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        renderTransparentBackground(guiGraphics);
        int px = leftPos + PANEL_X;
        int py = topPos + PANEL_Y;

        // Fundo do diálogo
        guiGraphics.fill(px, py, px + PANEL_W, py + PANEL_H, 0xF0101010);
        guiGraphics.fill(px, py, px + PANEL_W, py + 1, 0xFFAAAAAA);
        guiGraphics.fill(px, py + PANEL_H - 1, px + PANEL_W, py + PANEL_H, 0xFFAAAAAA);
        guiGraphics.fill(px, py, px + 1, py + PANEL_H, 0xFFAAAAAA);
        guiGraphics.fill(px + PANEL_W - 1, py, px + PANEL_W, py + PANEL_H, 0xFFAAAAAA);

        // Título
        String title = menu.blockEntity != null ? menu.blockEntity.getFarmType() : "?";
        guiGraphics.drawString(font, Component.literal(title), px + 6, py + TITLE_Y, 0xFFFFFF);

        // Conteúdo armazenado (lista completa)
        guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.storage_label"), px + 6, py + STORAGE_LABEL_Y, 0xAAAAAA);
        drawStorageRows(guiGraphics, px, py, mouseX, mouseY);

        // Botões
        boolean hoverClear = inRect(mouseX, mouseY, px + 6, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.clear"), hoverClear, true);

        boolean hoverCollect = inRect(mouseX, mouseY, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.collect"), hoverCollect, true);

        boolean storeEnabled = !menu.isFluidWarehouse();
        boolean hoverStore = storeEnabled && inRect(mouseX, mouseY, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.store"), hoverStore, storeEnabled);

        // Divisor
        guiGraphics.fill(px + 4, py + DIVIDER_Y, px + PANEL_W - 4, py + DIVIDER_Y + 1, 0xFF555555);

        // Lista de armazenar
        if (menu.isFluidWarehouse()) {
            guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.store_fluid_unavailable"), px + 6, py + STORE_LABEL_Y, 0x888888);
        } else {
            guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.store_label"), px + 6, py + STORE_LABEL_Y, 0xAAAAAA);
            drawStoreRows(guiGraphics, px, py, mouseX, mouseY);
        }
    }

    private void drawStorageRows(GuiGraphics guiGraphics, int px, int py, int mouseX, int mouseY) {
        if (menu.blockEntity == null) {
            return;
        }
        int rowTop = py + STORAGE_ROW_START_Y;
        if (menu.isFluidWarehouse()) {
            List<FluidStack> fluids = menu.blockEntity.getFluidList().stream().filter(fs -> !fs.isEmpty()).toList();
            if (fluids.isEmpty()) {
                guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.empty"), px + 6, rowTop, 0x888888);
                return;
            }
            if (storageScroll > maxScroll(fluids.size())) {
                storageScroll = maxScroll(fluids.size());
            }
            for (int i = 0; i < MAX_VISIBLE_ROWS; i++) {
                int index = i + storageScroll;
                if (index >= fluids.size()) {
                    break;
                }
                FluidStack stack = fluids.get(index);
                int y = rowTop + i * ROW_H;
                boolean hover = inRect(mouseX, mouseY, px + ROW_X, y, ROW_W, ROW_H);
                guiGraphics.fill(px + ROW_X, y, px + ROW_X + ROW_W, y + ROW_H - 1, hover ? 0xFF333333 : 0xFF222222);
                int tint = IClientFluidTypeExtensions.of(stack.getFluid().getFluidType()).getTintColor(stack);
                guiGraphics.fill(px + ROW_X + 2, y + 2, px + ROW_X + 15, y + ROW_H - 3, 0xFF000000 | (tint & 0xFFFFFF));
                String name = stack.getFluid().getFluidType().getDescription().getString();
                guiGraphics.drawString(font, name, px + ROW_X + 19, y + 4, 0xFFFFFF);
                String amount = NumberFormatting.compact(stack.getAmount());
                guiGraphics.drawString(font, amount, px + ROW_X + ROW_W - font.width(amount), y + 4, 0xAAAAAA);
            }
            drawStorageArrows(guiGraphics, px, py, mouseX, mouseY, fluids.size());
        } else {
            List<ItemStack> items = menu.blockEntity.getItemList();
            if (items.isEmpty()) {
                guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.empty"), px + 6, rowTop, 0x888888);
                return;
            }
            if (storageScroll > maxScroll(items.size())) {
                storageScroll = maxScroll(items.size());
            }
            for (int i = 0; i < MAX_VISIBLE_ROWS; i++) {
                int index = i + storageScroll;
                if (index >= items.size()) {
                    break;
                }
                ItemStack stack = items.get(index);
                int y = rowTop + i * ROW_H;
                boolean hover = inRect(mouseX, mouseY, px + ROW_X, y, ROW_W, ROW_H);
                guiGraphics.fill(px + ROW_X, y, px + ROW_X + ROW_W, y + ROW_H - 1, hover ? 0xFF333333 : 0xFF222222);
                guiGraphics.renderItem(stack, px + ROW_X + 1, y + 1);
                guiGraphics.drawString(font, stack.getDisplayName(), px + ROW_X + 18, y + 4, 0xFFFFFF);
                String amount = NumberFormatting.compact(stack.getCount());
                guiGraphics.drawString(font, amount, px + ROW_X + ROW_W - font.width(amount), y + 4, 0xAAAAAA);
            }
            drawStorageArrows(guiGraphics, px, py, mouseX, mouseY, items.size());
        }
    }

    private void drawStorageArrows(GuiGraphics guiGraphics, int px, int py, int mouseX, int mouseY, int size) {
        if (size <= MAX_VISIBLE_ROWS) {
            return;
        }
        int rowTop = py + STORAGE_ROW_START_Y;
        boolean upHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop, ARROW_W, ARROW_H);
        boolean downHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H);
        drawArrow(guiGraphics, px + ARROW_X, rowTop, ARROW_W, ARROW_H, true, upHover, storageScroll > 0);
        drawArrow(guiGraphics, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H, false, downHover, storageScroll < maxScroll(size));
    }

    private void drawStoreRows(GuiGraphics guiGraphics, int px, int py, int mouseX, int mouseY) {
        List<ItemEntry> items = PlayerFarmData.getClientItems();
        int rowTop = py + STORE_ROW_START_Y;
        if (storeScroll > maxScroll(items.size())) {
            storeScroll = maxScroll(items.size());
        }
        for (int i = 0; i < MAX_VISIBLE_ROWS; i++) {
            int index = i + storeScroll;
            if (index >= items.size()) {
                break;
            }
            ItemEntry entry = items.get(index);
            ItemStack stack = entry.toStack();
            int y = rowTop + i * ROW_H;
            boolean hover = inRect(mouseX, mouseY, px + ROW_X, y, ROW_W, ROW_H);
            guiGraphics.fill(px + ROW_X, y, px + ROW_X + ROW_W, y + ROW_H - 1, hover ? 0xFF333333 : 0xFF222222);
            guiGraphics.renderItem(stack, px + ROW_X + 1, y + 1);
            guiGraphics.drawString(font, stack.getDisplayName(), px + ROW_X + 18, y + 4, 0xFFFFFF);
            String amount = NumberFormatting.compact(entry.amount());
            guiGraphics.drawString(font, amount, px + ROW_X + ROW_W - font.width(amount), y + 4, 0xAAAAAA);
        }

        // Setas de rolagem
        boolean upHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop, ARROW_W, ARROW_H);
        boolean downHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H);
        drawArrow(guiGraphics, px + ARROW_X, rowTop, ARROW_W, ARROW_H, true, upHover, storeScroll > 0);
        drawArrow(guiGraphics, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H, false, downHover, storeScroll < maxScroll(items.size()));
    }

    private void drawButton(GuiGraphics guiGraphics, int x, int y, int w, int h, Component label, boolean hover, boolean enabled) {
        int bg = enabled ? (hover ? 0xFF444444 : 0xFF333333) : 0xFF1A1A1A;
        int border = enabled ? 0xFF666666 : 0xFF333333;
        guiGraphics.fill(x, y, x + w, y + h, bg);
        guiGraphics.fill(x, y, x + w, y + 1, border);
        guiGraphics.fill(x, y + h - 1, x + w, y + h, border);
        guiGraphics.fill(x, y, x + 1, y + h, border);
        guiGraphics.fill(x + w - 1, y, x + w, y + h, border);
        int labelWidth = font.width(label);
        guiGraphics.drawString(font, label, x + (w - labelWidth) / 2, y + (h - font.lineHeight) / 2, enabled ? 0xFFFFFF : 0x666666);
    }

    private void drawArrow(GuiGraphics guiGraphics, int x, int y, int w, int h, boolean up, boolean hover, boolean enabled) {
        guiGraphics.fill(x, y, x + w, y + h, enabled ? (hover ? 0xFF444444 : 0xFF333333) : 0xFF1A1A1A);
        int color = enabled ? 0xFFFFFF : 0x666666;
        if (up) {
            guiGraphics.fill(x + w / 2 - 2, y + 2, x + w / 2 + 3, y + 3, color);
            guiGraphics.fill(x + w / 2 - 3, y + 4, x + w / 2 + 4, y + 5, color);
            guiGraphics.fill(x + w / 2 - 4, y + 6, x + w / 2 + 5, y + 7, color);
        } else {
            guiGraphics.fill(x + w / 2 - 4, y + h - 8, x + w / 2 + 5, y + h - 7, color);
            guiGraphics.fill(x + w / 2 - 3, y + h - 6, x + w / 2 + 4, y + h - 5, color);
            guiGraphics.fill(x + w / 2 - 2, y + h - 4, x + w / 2 + 3, y + h - 3, color);
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}