package com.Infinity.Nexus.Farm.client;

import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyGeneratorBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FluidWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.networking.packet.CycleRecipePacket;
import com.Infinity.Nexus.Farm.recipe.RecipeDisplayInfo;
import com.Infinity.Nexus.Farm.screen.manager.utils.NumberFormatting;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Overlay mostrado quando o player mira em uma farm: exibe o que a farm gera,
 * os recursos que ela precisa da receita e se o player já possui esses recursos
 * nos seus dados coletados. Com o scroll sobre o painel o player alterna entre
 * as receitas disponíveis para o tier da farm.
 * <p>
 * Totalmente desacoplado de receitas específicas: usa apenas
 * {@link RecipeDisplayInfo} exposto pela {@link BaseFarmBlockEntity}.
 */
public class FarmLookOverlay {

    private static final int PAD_X = 6;
    private static final int PAD_Y = 4;
    private static final int ICON_SIZE = 16;
    private static final int ROW_GAP = 2;
    private static final int LINE_HEIGHT = 9;

    private static final int BG_COLOR = 0xCC111111;
    private static final int BORDER_COLOR = 0xFF444444;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int SECTION_COLOR = 0xFFD484;
    private static final int TEXT_COLOR = 0xAAAAAA;
    private static final int OK_COLOR = 0x55FF55;
    private static final int MISS_COLOR = 0xFF5555;

    private FarmLookOverlay() {
    }

    private record Row(ItemStack icon, String text, int color, boolean drawIcon) {
    }

    private record IconArea(ItemStack stack, int x, int y, int size) {
    }

    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || !mc.player.isShiftKeyDown())
            return;

        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() != HitResult.Type.BLOCK)
            return;
        if (!(hit instanceof BlockHitResult blockHit))
            return;
        if (!(mc.level.getBlockEntity(blockHit.getBlockPos()) instanceof BaseFarmBlockEntity farm))
            return;

        GuiGraphics gui = event.getGuiGraphics();

        List<Row> rows = new ArrayList<>();
        rows.add(new Row(ItemStack.EMPTY,
                farm.getFarmType() + "  " + Component.translatable("gui.farm.tier", farm.getTier()).getString(),
                TITLE_COLOR, false));

        // Seção "Armazenado": o que o clique vai depositar nos warehouses.
        // Sempre exibida, com ou sem receitas desbloqueadas, para o popup ser
        // coerente com a interação.
        boolean anyStored = false;
        for (ItemStack stored : farm.getItemList()) {
            if (stored.isEmpty())
                continue;
            rows.add(new Row(stored,
                    stored.getHoverName().getString() + " §7x" + stored.getCount(), TEXT_COLOR, true));
            anyStored = true;
        }
        for (FluidStack fluid : farm instanceof FluidWarehouseBlockEntity fluidWarehouse
                ? fluidWarehouse.getDisplayFluids() : farm.getFluidList()) {
            if (fluid.isEmpty())
                continue;
            rows.add(new Row(ItemStack.EMPTY,
                    fluid.getHoverName().getString() + " §7" + fluid.getAmount() + "mB", TEXT_COLOR, false));
            anyStored = true;
        }
        if (!anyStored && !farm.getLastGen().isEmpty()) {
            ItemStack last = farm.getLastGen();
            rows.add(new Row(last,
                    last.getHoverName().getString() + " §7x" + last.getCount(), TEXT_COLOR, true));
            anyStored = true;
        }
        if (farm instanceof EnergyGeneratorBlockEntity generator) {
            long stored = generator.getVirtualEnergy();
            rows.add(new Row(ItemStack.EMPTY,
                    Component.translatable("overlay.farm.energy_stored",
                            NumberFormatting.compact((int) Math.min(stored, Integer.MAX_VALUE))).getString(),
                    TEXT_COLOR, false));
            anyStored = true;
        } else if (farm instanceof EnergyWarehouseBlockEntity energyWarehouse) {
            long stored = energyWarehouse.getStoredEnergy();
            int capacity = energyWarehouse.getEffectiveEnergyCapacity();
            rows.add(new Row(ItemStack.EMPTY,
                    Component.translatable("overlay.farm.energy_stored_capacity",
                            NumberFormatting.compact((int) Math.min(stored, Integer.MAX_VALUE)),
                            NumberFormatting.compact(capacity)).getString(),
                    TEXT_COLOR, false));
            anyStored = true;
        }
        if (anyStored) {
            rows.add(1, new Row(ItemStack.EMPTY,
                    Component.translatable("overlay.farm.stored").getString(), SECTION_COLOR, false));
        }

        List<RecipeDisplayInfo> available = farm.getRecipeDisplayInfoList().stream()
                .filter(info -> PlayerFarmData.isClientRecipeUnlocked(info.id()))
                .toList();
        if (!available.isEmpty()) {
            RecipeDisplayInfo selected = null;
            int selectedIndex = -1;
            String selectedId = farm.getSelectedRecipeId();
            if (selectedId != null) {
                for (int i = 0; i < available.size(); i++) {
                    if (available.get(i).id().equals(selectedId)) {
                        selectedIndex = i;
                        selected = available.get(i);
                        break;
                    }
                }
            }

            if (selected == null) {
                rows.add(new Row(ItemStack.EMPTY,
                        Component.translatable("overlay.farm.no_recipe").getString(), SECTION_COLOR, false));
            } else {
                String name = selected.name();
                rows.add(new Row(ItemStack.EMPTY,
                        Component.translatable("overlay.farm.recipe", selectedIndex + 1, available.size(), name).getString(),
                        SECTION_COLOR, false));
            }
            rows.add(new Row(ItemStack.EMPTY,
                    Component.translatable("overlay.farm.scroll_hint").getString(), TEXT_COLOR, false));

            if (selected != null && !selected.outputs().isEmpty()) {
                rows.add(new Row(ItemStack.EMPTY,
                        Component.translatable("overlay.farm.producing").getString(), SECTION_COLOR, false));
                for (ItemStack stack : selected.outputs()) {
                    if (stack.isEmpty())
                        continue;
                    int stored = getStoredCount(farm, stack);
                    String text = stack.getHoverName().getString() + " §7x" + stack.getCount()
                            + (stored > 0 ? " " + Component.translatable("overlay.farm.stored_count", stored).getString() : "");
                    rows.add(new Row(stack, text, TEXT_COLOR, true));
                }
            }

            if (selected != null && !selected.inputs().isEmpty()) {
                rows.add(new Row(ItemStack.EMPTY,
                        Component.translatable("overlay.farm.requires").getString(), SECTION_COLOR, false));
                for (ItemStack stack : selected.inputs()) {
                    if (stack.isEmpty())
                        continue;
                    int owned = getOwnedCount(stack);
                    boolean ok = owned >= stack.getCount();
                    String text = stack.getHoverName().getString() + " §7" + stack.getCount() + "x"
                            + " " + Component.translatable("overlay.farm.owned", owned, stack.getCount()).getString();
                    rows.add(new Row(stack, text, ok ? OK_COLOR : MISS_COLOR, true));
                }
            }

            if (selected != null) {
                rows.add(new Row(ItemStack.EMPTY,
                        Component.translatable("overlay.farm.energy", selected.energy()).getString(),
                        TEXT_COLOR, false));
            }
        }

        renderPanel(gui, mc, rows, getMouseX(mc), getMouseY(mc));
    }

    private static void renderPanel(GuiGraphics gui, Minecraft mc, List<Row> rows, int mouseX, int mouseY) {
        int width = 0;
        int height = PAD_Y * 2;
        for (Row row : rows) {
            int h = row.drawIcon() ? ICON_SIZE : LINE_HEIGHT;
            int w = (row.drawIcon() ? ICON_SIZE + 4 : 0) + mc.font.width(row.text());
            width = Math.max(width, w);
            height += h + ROW_GAP;
        }
        width += PAD_X * 2;

        int x = gui.guiWidth() / 2 + 16;
        int y = gui.guiHeight() / 2 - height / 2;
        if (x + width > gui.guiWidth() - 2) x = gui.guiWidth() - width - 2;
        if (x < 2) x = 2;
        if (y + height > gui.guiHeight() - 2) y = gui.guiHeight() - height - 2;
        if (y < 2) y = 2;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        gui.fill(x, y, x + width, y + height, BG_COLOR);
        gui.fill(x, y, x + width, y + 1, BORDER_COLOR);
        gui.fill(x, y + height - 1, x + width, y + height, BORDER_COLOR);
        gui.fill(x, y, x + 1, y + height, BORDER_COLOR);
        gui.fill(x + width - 1, y, x + width, y + height, BORDER_COLOR);

        List<IconArea> icons = new ArrayList<>();
        int curY = y + PAD_Y;
        for (Row row : rows) {
            if (row.drawIcon()) {
                int iconX = x + PAD_X;
                int iconY = curY;
                gui.renderItem(row.icon(), iconX, iconY);
                gui.drawString(mc.font, row.text(), iconX + ICON_SIZE + 4,
                        iconY + (ICON_SIZE - LINE_HEIGHT) / 2, row.color(), true);
                icons.add(new IconArea(row.icon(), iconX, iconY, ICON_SIZE));
            } else {
                gui.drawString(mc.font, row.text(), x + PAD_X, curY, row.color(), true);
            }
            curY += (row.drawIcon() ? ICON_SIZE : LINE_HEIGHT) + ROW_GAP;
        }

        RenderSystem.disableBlend();

        for (IconArea area : icons) {
            if (mouseX >= area.x() && mouseX <= area.x() + area.size()
                    && mouseY >= area.y() && mouseY <= area.y() + area.size()) {
                gui.renderTooltip(mc.font, area.stack(), mouseX, mouseY);
                break;
            }
        }
    }

    public static void handleScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || !mc.player.isShiftKeyDown())
            return;

        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() != HitResult.Type.BLOCK)
            return;
        if (!(hit instanceof BlockHitResult blockHit))
            return;
        if (!(mc.level.getBlockEntity(blockHit.getBlockPos()) instanceof BaseFarmBlockEntity farm))
            return;
        // Scroll só troca receita quando o popup mostra a seção de receitas
        // (farms com receitas desbloqueadas). Warehouse e farms sem receitas
        // não devem enviar packet.
        boolean hasRecipes = farm.getRecipeDisplayInfoList().stream()
                .anyMatch(info -> PlayerFarmData.isClientRecipeUnlocked(info.id()));
        if (!hasRecipes)
            return;

        double delta = event.getScrollDeltaY();
        if (delta == 0)
            return;

        PacketDistributor.sendToServer(new CycleRecipePacket(blockHit.getBlockPos(), delta > 0 ? 1 : -1));
        event.setCanceled(true);
    }

    private static int getStoredCount(BaseFarmBlockEntity farm, ItemStack stack) {
        int total = 0;
        for (ItemStack stored : farm.getItemList()) {
            if (!stored.isEmpty() && ItemStack.isSameItem(stored, stack)) {
                total += stored.getCount();
            }
        }
        return total;
    }

    private static int getOwnedCount(ItemStack stack) {
        String itemId = stack.getItemHolder().getRegisteredName();
        int total = 0;
        for (PlayerFarmData.ItemEntry entry : PlayerFarmData.getClientItems()) {
            if (entry.itemId().equals(itemId)) {
                total += entry.amount();
            }
        }
        return total;
    }

    private static int getMouseX(Minecraft mc) {
        return (int) (mc.mouseHandler.xpos() * (double) mc.getWindow().getGuiScaledWidth()
                / (double) mc.getWindow().getScreenWidth());
    }

    private static int getMouseY(Minecraft mc) {
        return (int) (mc.mouseHandler.ypos() * (double) mc.getWindow().getGuiScaledHeight()
                / (double) mc.getWindow().getScreenHeight());
    }
}