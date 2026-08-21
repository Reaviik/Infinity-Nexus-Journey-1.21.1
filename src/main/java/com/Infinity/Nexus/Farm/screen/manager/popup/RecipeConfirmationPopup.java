package com.Infinity.Nexus.Farm.screen.manager.popup;

import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.components.RecipeButton;
import com.Infinity.Nexus.Farm.screen.manager.utils.ResourceCounter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Popup de confirmação para liberar uma receita de farm (aba Receitas do manager).
 */
public class RecipeConfirmationPopup {

    private static final int POPUP_WIDTH = 200;
    private static final int POPUP_HEIGHT = 120;

    private final ManagerScreen screen;
    private final ResourceCounter resourceCounter = new ResourceCounter();

    private boolean popupVisible = false;
    private RecipeUnlock pendingUnlock = null;
    private Button popupYesButton = null;
    private Button popupNoButton = null;

    public RecipeConfirmationPopup(ManagerScreen screen) {
        this.screen = screen;
    }

    public boolean isVisible() {
        return popupVisible;
    }

    public void open(RecipeUnlock unlock) {
        if (unlock == null)
            return;
        pendingUnlock = unlock;
        popupVisible = true;
        addButtons();
    }

    public void refresh() {
        if (popupVisible && pendingUnlock != null) {
            addButtons();
        }
    }

    private void addButtons() {
        if (popupYesButton != null) {
            screen.removeManagedWidget(popupYesButton);
            popupYesButton = null;
        }
        if (popupNoButton != null) {
            screen.removeManagedWidget(popupNoButton);
            popupNoButton = null;
        }

        int popupHeight = getPopupHeight();
        int px = screen.getGuiLeft() + (screen.getImageWidth() - POPUP_WIDTH) / 2;
        int py = screen.getGuiTop() + (screen.getImageHeight() - popupHeight) / 2;

        popupYesButton = Button.builder(Component.translatable("gui.farm.unlock"), (btn) -> confirm())
                .bounds(px + 8, py + popupHeight - 24, 60, 18).build();
        popupNoButton = Button.builder(Component.translatable("gui.farm.cancel"), (btn) -> close())
                .bounds(px + POPUP_WIDTH - 68, py + popupHeight - 24, 60, 18).build();
    }

    private int getPopupHeight() {
        if (pendingUnlock == null)
            return POPUP_HEIGHT;
        int lineCount = pendingUnlock.unlockCost().size() + pendingUnlock.unlockResources().size();
        int textLines = (hasSecondaryName() ? 1 : 0) + wrapDescription(pendingUnlock.description()).size();
        return POPUP_HEIGHT + Math.max(0, lineCount - 4) * 16 + textLines * 9 + 4;
    }

    private boolean hasSecondaryName() {
        if (pendingUnlock == null)
            return false;
        String datapackName = pendingUnlock.name();
        return !datapackName.isBlank() && !datapackName.equals(RecipeButton.displayName(pendingUnlock).getString());
    }

    /**
     * Quebra a descrição em linhas que cabem dentro do popup.
     */
    private List<String> wrapDescription(String text) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank())
            return lines;
        Font font = screen.getFont();
        int maxWidth = POPUP_WIDTH - 16;
        for (String paragraph : text.split("\n")) {
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String trial = current.isEmpty() ? word : current + " " + word;
                if (font.width(trial) > maxWidth && !current.isEmpty()) {
                    lines.add(current.toString());
                    current.setLength(0);
                    current.append(word);
                } else {
                    current.setLength(0);
                    current.append(trial);
                }
            }
            if (!current.isEmpty())
                lines.add(current.toString());
        }
        return lines;
    }

    private void confirm() {
        if (pendingUnlock == null)
            return;
        screen.getManagerMenu().sendRecipeAction(pendingUnlock.recipeId().toString());
        close();
    }

    public void close() {
        popupVisible = false;
        pendingUnlock = null;
        if (popupYesButton != null) {
            screen.removeManagedWidget(popupYesButton);
            popupYesButton = null;
        }
        if (popupNoButton != null) {
            screen.removeManagedWidget(popupNoButton);
            popupNoButton = null;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (!popupVisible || pendingUnlock == null)
            return;

        List<ItemStack> costs = pendingUnlock.unlockCost();
        List<ItemStack> resources = pendingUnlock.unlockResources();

        int lineCount = costs.size() + resources.size();
        int popupHeight = getPopupHeight();
        int px = screen.getGuiLeft() + (screen.getImageWidth() - POPUP_WIDTH) / 2;
        int py = screen.getGuiTop() + (screen.getImageHeight() - popupHeight) / 2;

        guiGraphics.fill(px, py, px + POPUP_WIDTH, py + popupHeight, 0xFF1A1A1A);
        guiGraphics.fill(px, py, px + POPUP_WIDTH, py + 1, 0xFFAAAAAA);
        guiGraphics.fill(px, py + popupHeight - 1, px + POPUP_WIDTH, py + popupHeight, 0xFF555555);
        guiGraphics.fill(px, py, px + 1, py + popupHeight, 0xFFAAAAAA);
        guiGraphics.fill(px + POPUP_WIDTH - 1, py, px + POPUP_WIDTH, py + popupHeight, 0xFFAAAAAA);

        // Nome consistente com o botão da receita (ex: "Wood Log I") + descrição.
        Component displayName = RecipeButton.displayName(pendingUnlock);
        guiGraphics.drawString(screen.getFont(),
                Component.translatable("gui.farm.popup.recipe_unlock_title", displayName.getString()), px + 8, py + 6, 0xFFFFFF);

        int lineY = py + 18;

        // Nome do datapack como linha secundária quando difere do nome de exibição
        // (ex: "Greenhouse Tier 1"), para o player saber qual receita está liberando.
        if (hasSecondaryName()) {
            guiGraphics.drawString(screen.getFont(), Component.literal("§7" + pendingUnlock.name()), px + 8, lineY, 0xAAAAAA);
            lineY += 9;
        }

        for (String line : wrapDescription(pendingUnlock.description())) {
            guiGraphics.drawString(screen.getFont(), Component.literal("§7" + line), px + 8, lineY, 0xAAAAAA);
            lineY += 9;
        }

        lineY += 4;

        for (ItemStack cost : costs) {
            int owned = resourceCounter.countPlayerItems(cost);
            guiGraphics.renderItem(cost, px + 8, lineY);
            String name = cost.getHoverName().getString();
            if (name.length() > 16) name = name.substring(0, 14) + "...";
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.popup.item_line", cost.getCount(), name), px + 28, lineY + 4, 0xFFFFFF);
            String ownedColor = owned >= cost.getCount() ? "§a" : "§c";
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.popup.owned", ownedColor + owned), px + POPUP_WIDTH - 66, lineY + 4, 0xFFFFFF);
            lineY += 16;
        }

        for (ItemStack resource : resources) {
            int owned = resourceCounter.countPlayerResources(resource);
            guiGraphics.renderItem(resource, px + 8, lineY);
            String name = resource.getHoverName().getString();
            if (name.length() > 16) name = name.substring(0, 14) + "...";
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.popup.resource_line", resource.getCount(), name), px + 28, lineY + 4, 0xFFFFFF);
            String ownedColor = owned >= resource.getCount() ? "§a" : "§c";
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.popup.data", ownedColor + owned), px + POPUP_WIDTH - 72, lineY + 4, 0xFFFFFF);
            lineY += 16;
        }

        if (popupYesButton != null) {
            popupYesButton.render(guiGraphics, mouseX, mouseY, partialTick);
        }
        if (popupNoButton != null) {
            popupNoButton.render(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    public boolean handleMouseClicked(double mouseX, double mouseY, int button) {
        if (!popupVisible) return false;
        if (popupYesButton != null && popupYesButton.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (popupNoButton != null && popupNoButton.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return true;
    }
}