package com.Infinity.Nexus.Farm.screen.warehouse;

import com.Infinity.Nexus.Farm.block.entity.EnergyWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FluidWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.WarehouseBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.client.PlayerFarmData.ItemEntry;
import com.Infinity.Nexus.Farm.items.custom.Resource;
import com.Infinity.Nexus.Farm.items.custom.UsableCoin;
import com.Infinity.Nexus.Farm.networking.packet.WarehouseActionPacket;
import com.Infinity.Nexus.Farm.screen.manager.utils.NumberFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Popup do warehouse: mostra apenas o que está armazenado na máquina
 * (item/fluido/energia), os botões Travar/Limpar/Coletar/Armazenar e, no item
 * warehouse, o catálogo de TODOS os recursos do mod ({@link Resource} e
 * {@link UsableCoin}) para o player escolher qual quer guardar na data — mesmo
 * itens que ele ainda não possui aparecem com quantidade 0.
 * <p>
 * Seleção: clique em um item da lista armazenada ou da lista de armazenar para
 * selecioná-lo (destacado). Depois: "Armazenar" envia o item selecionado da
 * data para a máquina; "Coletar" envia o item selecionado da máquina para a data.
 * Sem seleção, "Coletar" coleta todos os itens core (comportamento antigo).
 */
public class WarehouseScreen extends AbstractContainerScreen<WarehouseMenu> {

    private static final int PANEL_X = 8;
    private static final int PANEL_Y = 8;
    private static final int PANEL_W = 216;
    private static final int PANEL_H = 244; // item warehouse (com lista de armazenar)
    private static final int PANEL_H_SIMPLE = 140; // fluido/energia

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
    private static final int BTN_W = 47;
    private static final int BTN_H = 16;
    private static final int BTN_GAP = 4;

    private static final int DIVIDER_Y = 140;

    private static final int STORE_LABEL_Y = 146;
    private static final int STORE_ROW_START_Y = 156;

    private static final int SELECTED_COLOR = 0xFF2A4A4A;

    private int storageScroll = 0;
    private int storeScroll = 0;

    // Seleção: item selecionado e de qual lista ele veio.
    private String selectedItemId = null;
    private boolean selectedFromStored = false;

    // Catálogo estático de todos os itens Resource/UsableCoin registrados no mod.
    private final List<Item> catalogItems = new ArrayList<>();

    public WarehouseScreen(WarehouseMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = PANEL_W + PANEL_X * 2;
        this.imageHeight = (menu.isItemWarehouse() ? PANEL_H : PANEL_H_SIMPLE) + PANEL_Y * 2;
    }

    @Override
    protected void init() {
        super.init();
        this.storageScroll = 0;
        this.storeScroll = 0;
        this.selectedItemId = null;
        this.selectedFromStored = false;

        buildCatalog();

        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
    }

    /**
     * Todos os itens {@link Resource} e {@link UsableCoin} registrados (por id),
     * na ordem estável do registro. Usado como "catálogo" da lista de armazenar.
     */
    private void buildCatalog() {
        catalogItems.clear();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item instanceof Resource || item instanceof UsableCoin) {
                catalogItems.add(item);
            }
        }
        catalogItems.sort(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
    }

    private void clearSelection() {
        selectedItemId = null;
        selectedFromStored = false;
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

        // Botões: Lock | Clear | Collect | Store(item warehouse)
        if (inRect(mx, my, px + 6, py + BTN_Y, BTN_W, BTN_H)) {
            menu.sendAction(WarehouseActionPacket.Action.LOCK, "");
            return true;
        }
        if (inRect(mx, my, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H)) {
            menu.sendAction(WarehouseActionPacket.Action.CLEAR, "");
            return true;
        }
        if (!menu.isEnergyWarehouse()
                && inRect(mx, my, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H)) {
            String itemId = (selectedItemId != null && selectedFromStored) ? selectedItemId : "";
            menu.sendAction(WarehouseActionPacket.Action.COLLECT, itemId);
            clearSelection();
            return true;
        }
        if (menu.isItemWarehouse()
                && inRect(mx, my, px + 6 + (BTN_W + BTN_GAP) * 3, py + BTN_Y, BTN_W, BTN_H)) {
            if (selectedItemId != null && !selectedFromStored) {
                menu.sendAction(WarehouseActionPacket.Action.STORE, selectedItemId);
                clearSelection();
            }
            return true;
        }

        // Scroll da lista de conteúdo armazenado
        int storageRows = countStoredRows();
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

        // Seleção de item armazenado (item warehouse) para coletar
        if (menu.isItemWarehouse() && menu.blockEntity instanceof WarehouseBlockEntity itemWarehouse) {
            List<ItemStack> items = itemWarehouse.getDisplayItems();
            int rowTop = py + STORAGE_ROW_START_Y;
            if (inRect(mx, my, px + ROW_X, rowTop, ROW_W, MAX_VISIBLE_ROWS * ROW_H)) {
                int idx = (int) ((my - rowTop) / ROW_H) + storageScroll;
                if (idx >= 0 && idx < items.size()) {
                    selectedItemId = BuiltInRegistries.ITEM.getKey(items.get(idx).getItem()).toString();
                    selectedFromStored = true;
                    return true;
                }
            }
        }

        // Seleção na lista de armazenar (catálogo de recursos)
        if (menu.isItemWarehouse()) {
            List<ItemEntry> items = getStorableItems();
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
                    selectedItemId = items.get(idx).itemId();
                    selectedFromStored = false;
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

        if (menu.blockEntity != null && !menu.isEnergyWarehouse()
                && inRect(mouseX, mouseY, px + ROW_X, py + STORAGE_ROW_START_Y, ROW_W, MAX_VISIBLE_ROWS * ROW_H)) {
            int rows = countStoredRows();
            if (scrollY > 0) {
                storageScroll = Math.max(0, storageScroll - 1);
            } else if (scrollY < 0) {
                storageScroll = Math.min(maxScroll(rows), storageScroll + 1);
            }
            return true;
        }
        if (menu.isItemWarehouse()
                && inRect(mouseX, mouseY, px + ROW_X, py + STORE_ROW_START_Y, ROW_W, MAX_VISIBLE_ROWS * ROW_H)) {
            List<ItemEntry> items = getStorableItems();
            if (scrollY > 0) {
                storeScroll = Math.max(0, storeScroll - 1);
            } else if (scrollY < 0) {
                storeScroll = Math.min(maxScroll(items.size()), storeScroll + 1);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int countStoredRows() {
        if (menu.blockEntity == null) {
            return 0;
        }
        if (menu.isFluidWarehouse() && menu.blockEntity instanceof FluidWarehouseBlockEntity fluidWarehouse) {
            return fluidWarehouse.getDisplayFluids().size();
        }
        if (menu.blockEntity instanceof WarehouseBlockEntity itemWarehouse) {
            return itemWarehouse.getDisplayItems().size();
        }
        return menu.blockEntity.getItemList().size();
    }

    private int maxScroll(int size) {
        return Math.max(0, size - MAX_VISIBLE_ROWS);
    }

    /**
     * Catálogo de todos os recursos do mod ({@link Resource} e {@link UsableCoin})
     * registrados, com a quantidade que o player possui na data (0 = ainda não tem).
     */
    private List<ItemEntry> getStorableItems() {
        Map<String, Integer> owned = new HashMap<>();
        for (ItemEntry entry : PlayerFarmData.getClientItems()) {
            owned.merge(entry.itemId(), entry.amount(), Integer::sum);
        }
        List<ItemEntry> result = new ArrayList<>();
        for (Item item : catalogItems) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            result.add(new ItemEntry(id, owned.getOrDefault(id, 0)));
        }
        return result;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        renderTransparentBackground(guiGraphics);
        int px = leftPos + PANEL_X;
        int py = topPos + PANEL_Y;
        int panelH = menu.isItemWarehouse() ? PANEL_H : PANEL_H_SIMPLE;

        // Fundo do diálogo
        guiGraphics.fill(px, py, px + PANEL_W, py + panelH, 0xF0101010);
        guiGraphics.fill(px, py, px + PANEL_W, py + 1, 0xFFAAAAAA);
        guiGraphics.fill(px, py + panelH - 1, px + PANEL_W, py + panelH, 0xFFAAAAAA);
        guiGraphics.fill(px, py, px + 1, py + panelH, 0xFFAAAAAA);
        guiGraphics.fill(px + PANEL_W - 1, py, px + PANEL_W, py + panelH, 0xFFAAAAAA);

        // Título
        String title = menu.blockEntity != null ? menu.blockEntity.getFarmType() : "?";
        guiGraphics.drawString(font, Component.literal(title), px + 6, py + TITLE_Y, 0xFFFFFF);

        // Conteúdo armazenado (item/fluido/energia)
        guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.storage_label"), px + 6, py + STORAGE_LABEL_Y, 0xAAAAAA);
        drawStorageRows(guiGraphics, px, py, mouseX, mouseY);

        // Botões: Lock | Clear | Collect | Store(item warehouse)
        boolean locked = menu.blockEntity != null && menu.blockEntity.isLocked();
        boolean hoverLock = inRect(mouseX, mouseY, px + 6, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable(locked ? "gui.farm.warehouse.unlock" : "gui.farm.warehouse.lock"),
                hoverLock, true, locked);

        boolean hoverClear = inRect(mouseX, mouseY, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6 + BTN_W + BTN_GAP, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.clear"), hoverClear, true, false);

        boolean collectEnabled = !menu.isEnergyWarehouse();
        boolean hoverCollect = collectEnabled
                && inRect(mouseX, mouseY, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6 + (BTN_W + BTN_GAP) * 2, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.collect"), hoverCollect, collectEnabled, false);

        boolean storeEnabled = menu.isItemWarehouse() && selectedItemId != null && !selectedFromStored;
        boolean hoverStore = storeEnabled
                && inRect(mouseX, mouseY, px + 6 + (BTN_W + BTN_GAP) * 3, py + BTN_Y, BTN_W, BTN_H);
        drawButton(guiGraphics, px + 6 + (BTN_W + BTN_GAP) * 3, py + BTN_Y, BTN_W, BTN_H,
                Component.translatable("gui.farm.warehouse.store"), hoverStore, storeEnabled, false);

        // Divisor + lista de armazenar (item warehouse)
        if (menu.isItemWarehouse()) {
            guiGraphics.fill(px + 4, py + DIVIDER_Y, px + PANEL_W - 4, py + DIVIDER_Y + 1, 0xFF555555);
            guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.store_label"), px + 6, py + STORE_LABEL_Y, 0xAAAAAA);
            drawStoreRows(guiGraphics, px, py, mouseX, mouseY);
        }
    }

    private void drawStorageRows(GuiGraphics guiGraphics, int px, int py, int mouseX, int mouseY) {
        if (menu.blockEntity == null) {
            return;
        }
        int rowTop = py + STORAGE_ROW_START_Y;

        if (menu.isEnergyWarehouse()) {
            if (menu.blockEntity instanceof EnergyWarehouseBlockEntity energyWarehouse) {
                long stored = energyWarehouse.getStoredEnergy();
                int capacity = energyWarehouse.getEffectiveEnergyCapacity();
                guiGraphics.fill(px + ROW_X, rowTop, px + ROW_X + ROW_W, rowTop + ROW_H - 1, 0xFF222222);
                float fill = capacity > 0 ? Math.min(1f, (float) stored / capacity) : 0f;
                int barW = (int) ((ROW_W - 4) * fill);
                guiGraphics.fill(px + ROW_X + 2, rowTop + ROW_H - 5, px + ROW_X + 2 + barW, rowTop + ROW_H - 2, 0xFFE04040);
                guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.energy_label"), px + ROW_X + 2, rowTop + 3, 0xFFFFFF);
                String amount = NumberFormatting.compact((int) Math.min(stored, Integer.MAX_VALUE)) + " / "
                        + NumberFormatting.compact(capacity) + " FE";
                guiGraphics.drawString(font, amount, px + ROW_X + ROW_W - font.width(amount), rowTop + 3, 0xAAAAAA);
            }
            return;
        }

        if (menu.isFluidWarehouse()) {
            List<FluidStack> fluids = menu.blockEntity instanceof FluidWarehouseBlockEntity fluidWarehouse
                    ? fluidWarehouse.getDisplayFluids()
                    : List.of();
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
            List<ItemStack> items = menu.blockEntity instanceof WarehouseBlockEntity itemWarehouse
                    ? itemWarehouse.getDisplayItems()
                    : menu.blockEntity.getItemList();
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
                boolean selected = selectedFromStored && selectedItemId != null
                        && selectedItemId.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                guiGraphics.fill(px + ROW_X, y, px + ROW_X + ROW_W, y + ROW_H - 1,
                        selected ? SELECTED_COLOR : (hover ? 0xFF333333 : 0xFF222222));
                // Item reservado (lockedItem) tem count 0: o ícone precisa de count >= 1
                // para o renderItem exibir (ItemStack.isEmpty() ignora count 0).
                ItemStack iconStack = stack.getCount() > 0 ? stack : new ItemStack(stack.getItem(), 1);
                guiGraphics.renderItem(iconStack, px + ROW_X + 1, y + 1);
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
        List<ItemEntry> items = getStorableItems();
        int rowTop = py + STORE_ROW_START_Y;
        if (items.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("gui.farm.warehouse.store_empty"), px + 6, rowTop, 0x888888);
            return;
        }
        if (storeScroll > maxScroll(items.size())) {
            storeScroll = maxScroll(items.size());
        }
        for (int i = 0; i < MAX_VISIBLE_ROWS; i++) {
            int index = i + storeScroll;
            if (index >= items.size()) {
                break;
            }
            ItemEntry entry = items.get(index);
            int y = rowTop + i * ROW_H;
            boolean hover = inRect(mouseX, mouseY, px + ROW_X, y, ROW_W, ROW_H);
            boolean selected = !selectedFromStored && selectedItemId != null && selectedItemId.equals(entry.itemId());
            guiGraphics.fill(px + ROW_X, y, px + ROW_X + ROW_W, y + ROW_H - 1,
                    selected ? SELECTED_COLOR : (hover ? 0xFF333333 : 0xFF222222));
            guiGraphics.renderItem(iconOf(entry), px + ROW_X + 1, y + 1);
            guiGraphics.drawString(font, displayNameOf(entry), px + ROW_X + 18, y + 4, 0xFFFFFF);
            String amount = NumberFormatting.compact(entry.amount());
            guiGraphics.drawString(font, amount, px + ROW_X + ROW_W - font.width(amount), y + 4, 0xAAAAAA);
        }

        // Setas de rolagem
        boolean upHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop, ARROW_W, ARROW_H);
        boolean downHover = inRect(mouseX, mouseY, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H);
        drawArrow(guiGraphics, px + ARROW_X, rowTop, ARROW_W, ARROW_H, true, upHover, storeScroll > 0);
        drawArrow(guiGraphics, px + ARROW_X, rowTop + MAX_VISIBLE_ROWS * ROW_H - ARROW_H, ARROW_W, ARROW_H, false, downHover, storeScroll < maxScroll(items.size()));
    }

    /**
     * Ícone do catálogo: mesmo sem posse (amount 0) o item precisa renderizar.
     */
    private ItemStack iconOf(ItemEntry entry) {
        ItemStack stack = entry.toStack();
        if (!stack.isEmpty()) {
            return stack;
        }
        ResourceLocation id = ResourceLocation.tryParse(entry.itemId());
        if (id != null) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != null && !(item == net.minecraft.world.item.Items.AIR)) {
                return new ItemStack(item);
            }
        }
        return ItemStack.EMPTY;
    }

    private Component displayNameOf(ItemEntry entry) {
        ResourceLocation id = ResourceLocation.tryParse(entry.itemId());
        if (id != null) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != null && !(item == net.minecraft.world.item.Items.AIR)) {
                return item.asItem().getDefaultInstance().getDisplayName();
            }
        }
        return Component.literal("?");
    }

    private void drawButton(GuiGraphics guiGraphics, int x, int y, int w, int h, Component label, boolean hover, boolean enabled, boolean active) {
        int bg = enabled ? (active ? 0xFF2A4A2A : (hover ? 0xFF444444 : 0xFF333333)) : 0xFF1A1A1A;
        int border = enabled ? (active ? 0xFF55FF55 : 0xFF666666) : 0xFF333333;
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