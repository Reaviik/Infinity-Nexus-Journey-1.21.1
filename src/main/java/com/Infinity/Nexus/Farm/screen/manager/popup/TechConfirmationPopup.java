package com.Infinity.Nexus.Farm.screen.manager.popup;

import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.networking.packet.TechnologyActionPacket;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.utils.ResourceCounter;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class TechConfirmationPopup {

    private static final int POPUP_WIDTH = 200;
    private static final int POPUP_HEIGHT = 120;

    private final ManagerScreen screen;
    private final ResourceCounter resourceCounter = new ResourceCounter();

    private boolean popupVisible = false;
    private Technology pendingTech = null;
    private TechnologyActionPacket.Action pendingAction = null;
    private Button popupYesButton = null;
    private Button popupNoButton = null;

    public TechConfirmationPopup(ManagerScreen screen) {
        this.screen = screen;
    }

    public boolean isVisible() {
        return popupVisible;
    }

    public void open(Technology tech) {
        if (tech == null)
            return;
        if (screen.getManagerMenu().getBlockEntity().getTier() < tech.requiredTier())
            return;
        if (!TechnologyRegistry.hasRequirementsMet(PlayerFarmData.getClientUnlockedTechs(), tech))
            return;
        pendingTech = tech;
        boolean unlocked = PlayerFarmData.isClientTechUnlocked(tech.id());
        boolean bought = PlayerFarmData.isClientTechBought(tech.id());
        if (!unlocked) {
            pendingAction = TechnologyActionPacket.Action.UNLOCK;
            //TODO
        //} else if (!bought || tech.repurchaseAble()) {
        //    pendingAction = TechnologyActionPacket.Action.BUY;
        } else {
            pendingAction = null;
        }
        popupVisible = true;
        addButtons();
    }

    public void refresh() {
        if (popupVisible && pendingTech != null) {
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

        if (pendingAction == null) {
            // Já adquirida: apenas fechar
            popupNoButton = Button.builder(Component.translatable("gui.farm.close"), (btn) -> close())
                    .bounds(px + POPUP_WIDTH - 68, py + popupHeight - 24, 60, 18).build();
        } else {
            Component yesLabel = pendingAction == TechnologyActionPacket.Action.UNLOCK
                    ? Component.translatable("gui.farm.unlock")
                    : Component.translatable("gui.farm.buy");
            popupYesButton = Button.builder(yesLabel, (btn) -> confirm())
                    .bounds(px + 8, py + popupHeight - 24, 60, 18).build();
            popupNoButton = Button.builder(Component.translatable("gui.farm.cancel"), (btn) -> close())
                    .bounds(px + POPUP_WIDTH - 68, py + popupHeight - 24, 60, 18).build();
        }
    }

    private int getPopupHeight() {
        if (pendingTech == null)
            return POPUP_HEIGHT;
        List<ItemStack> costs = pendingAction == null
                ? List.of()
                : (pendingAction == TechnologyActionPacket.Action.BUY ? pendingTech.buyCost() : pendingTech.unlockCost());
        List<ItemStack> resources = pendingAction == null
                ? List.of()
                : (pendingAction == TechnologyActionPacket.Action.BUY ? pendingTech.buyResources() : pendingTech.unlockResources());
        int lineCount = costs.size() + resources.size();
        return POPUP_HEIGHT + Math.max(0, lineCount - 4) * 16;
    }

    private void confirm() {
        if (pendingTech == null || pendingAction == null)
            return;
        screen.getManagerMenu().sendTechAction(pendingTech.id(), pendingAction);
        close();
    }

    public void close() {
        popupVisible = false;
        pendingTech = null;
        pendingAction = null;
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
        if (!popupVisible || pendingTech == null)
            return;

        List<ItemStack> costs = pendingAction == null
                ? List.of()
                : (pendingAction == TechnologyActionPacket.Action.BUY ? pendingTech.buyCost() : pendingTech.unlockCost());
        List<ItemStack> resources = pendingAction == null
                ? List.of()
                : (pendingAction == TechnologyActionPacket.Action.BUY ? pendingTech.buyResources() : pendingTech.unlockResources());

        int lineCount = costs.size() + resources.size();
        int popupHeight = getPopupHeight();
        int px = screen.getGuiLeft() + (screen.getImageWidth() - POPUP_WIDTH) / 2;
        int py = screen.getGuiTop() + (screen.getImageHeight() - popupHeight) / 2;

        // Caixa do popup (totalmente opaca)
        guiGraphics.fill(px, py, px + POPUP_WIDTH, py + popupHeight, 0xFF1A1A1A);
        guiGraphics.fill(px, py, px + POPUP_WIDTH, py + 1, 0xFFAAAAAA);
        guiGraphics.fill(px, py + popupHeight - 1, px + POPUP_WIDTH, py + popupHeight, 0xFF555555);
        guiGraphics.fill(px, py, px + 1, py + popupHeight, 0xFFAAAAAA);
        guiGraphics.fill(px + POPUP_WIDTH - 1, py, px + POPUP_WIDTH, py + popupHeight, 0xFFAAAAAA);

        Component title;
        if (pendingAction == null) {
            title = Component.translatable("gui.farm.popup.already_owned", pendingTech.name());
        } else if (pendingAction == TechnologyActionPacket.Action.UNLOCK) {
            title = Component.translatable("gui.farm.popup.unlock_title");
        } else {
            title = Component.translatable("gui.farm.popup.buy_title");
        }
        guiGraphics.drawString(screen.getFont(), title, px + 8, py + 6, 0xFFFFFF);

        int lineY = py + 22;

        // Custos em itens (inventário físico)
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

        // Custos em RECURSOS (data do player / produção das farms)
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

        // Botões do popup renderizados por cima da caixa (primeiro plano)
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