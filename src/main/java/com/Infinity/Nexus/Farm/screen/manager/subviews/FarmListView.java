package com.Infinity.Nexus.Farm.screen.manager.subviews;

import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.TurretInfo;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.components.FarmButton;
import com.Infinity.Nexus.Farm.screen.manager.components.TabButton;
import com.Infinity.Nexus.Farm.screen.manager.components.TurretButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class FarmListView {

    private static final int FARM_LIST_X = 6;
    private static final int FARM_LIST_Y = 164;
    private static final int FARM_LIST_WIDTH = 154;
    private static final int FARM_BUTTON_HEIGHT = 34;
    private static final int FARM_BUTTON_SPACING = 2;
    private static final int MAX_VISIBLE_FARMS = 3;

    private final ManagerScreen screen;
    private final List<FarmButton> farmButtons = new ArrayList<>();
    private int scrollOffset = 0;

    private Button openFarmButton = null;
    private Button collectFarmButton = null;
    private Button upgradeFarmButton = null;
    private Button downgradeFarmButton = null;

    public FarmListView(ManagerScreen screen) {
        this.screen = screen;
    }

    public void build() {
        farmButtons.clear();
        buildTabs();

        boolean defenses = screen.getSelectedListTab() == 1;
        if (defenses) {
            buildTurretList();
        } else {
            buildFarmList();
        }
        updateOpenFarmButton();
    }

    private void buildTabs() {
        int tabX = screen.getGuiLeft() + FARM_LIST_X;
        int tabY = screen.getGuiTop() + 150;
        int tabW = (FARM_LIST_WIDTH - 2) / 2;
        int tabH = 12;

        TabButton farmsTab = new TabButton(tabX, tabY, tabW, tabH,
                Component.translatable("gui.farm.tab.farms"), screen.getSelectedListTab() == 0,
                (btn) -> {
                    screen.setSelectedListTab(0);
                    screen.rebuild();
                });
        screen.addManagedWidget(farmsTab);

        TabButton defensesTab = new TabButton(tabX + tabW + 2, tabY, tabW, tabH,
                Component.translatable("gui.farm.tab.defenses"), screen.getSelectedListTab() == 1,
                (btn) -> {
                    screen.setSelectedListTab(1);
                    screen.rebuild();
                });
        screen.addManagedWidget(defensesTab);
    }

    private void buildFarmList() {
        List<FarmInfo> farms = screen.getManagerMenu().getBlockEntity().getFarmInfoList();
        if (farms.isEmpty()) {
            return;
        }

        int maxScroll = Math.max(0, farms.size() - MAX_VISIBLE_FARMS);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }

        int startIndex = scrollOffset;
        int endIndex = Math.min(startIndex + MAX_VISIBLE_FARMS, farms.size());

        int buttonStartX = screen.getGuiLeft() + FARM_LIST_X;
        int buttonStartY = screen.getGuiTop() + FARM_LIST_Y;
        int buttonWidth = FARM_LIST_WIDTH;

        for (int i = startIndex; i < endIndex; i++) {
            FarmInfo farm = farms.get(i);
            int buttonY = buttonStartY + ((i - startIndex) * (FARM_BUTTON_HEIGHT + FARM_BUTTON_SPACING));
            boolean isSelected = screen.getSelectedFarm() != null && screen.getSelectedFarm().getPosition().equals(farm.getPosition());

            FarmButton button = new FarmButton(buttonStartX, buttonY, buttonWidth, FARM_BUTTON_HEIGHT, farm, isSelected, (btn) -> screen.selectFarm(farm));
            screen.addManagedWidget(button);
            farmButtons.add(button);
        }

        addScrollButtons(buttonStartX, screen.getGuiTop() + FARM_LIST_Y + (MAX_VISIBLE_FARMS * (FARM_BUTTON_HEIGHT + FARM_BUTTON_SPACING)), buttonWidth, farms.size());
    }

    private void buildTurretList() {
        List<TurretInfo> turrets = screen.getManagerMenu().getBlockEntity().getTurretInfoList();
        if (turrets.isEmpty()) {
            return;
        }

        int maxScroll = Math.max(0, turrets.size() - MAX_VISIBLE_FARMS);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }

        int startIndex = scrollOffset;
        int endIndex = Math.min(startIndex + MAX_VISIBLE_FARMS, turrets.size());

        int buttonStartX = screen.getGuiLeft() + FARM_LIST_X;
        int buttonStartY = screen.getGuiTop() + FARM_LIST_Y;
        int buttonWidth = FARM_LIST_WIDTH;

        for (int i = startIndex; i < endIndex; i++) {
            TurretInfo turret = turrets.get(i);
            int buttonY = buttonStartY + ((i - startIndex) * (FARM_BUTTON_HEIGHT + FARM_BUTTON_SPACING));
            boolean isSelected = screen.getSelectedTurret() != null && screen.getSelectedTurret().getPosition().equals(turret.getPosition());

            TurretButton button = new TurretButton(buttonStartX, buttonY, buttonWidth, FARM_BUTTON_HEIGHT, turret, isSelected, (btn) -> screen.selectTurret(turret));
            screen.addManagedWidget(button);
        }

        addScrollButtons(buttonStartX, screen.getGuiTop() + FARM_LIST_Y + (MAX_VISIBLE_FARMS * (FARM_BUTTON_HEIGHT + FARM_BUTTON_SPACING)), buttonWidth, turrets.size());
    }

    private void addScrollButtons(int startX, int startY, int width, int totalMachines) {
        if (totalMachines <= MAX_VISIBLE_FARMS) return;

        // Botão para cima ▲
        if (scrollOffset > 0) {
            Button upButton = Button.builder(Component.literal("▲"), (btn) -> {
                scrollOffset = Math.max(0, scrollOffset - 1);
                screen.rebuild();
            }).bounds(startX, startY, 18, 12).build();
            upButton.setTooltip(Tooltip.create(Component.translatable("gui.farm.tooltip.scroll_up")));
            screen.addManagedWidget(upButton);
        }

        // Indicador de página
        int maxPage = totalMachines - MAX_VISIBLE_FARMS + 1;
        String pageText = (scrollOffset + 1) + "/" + maxPage;
        Button pageInfo = Button.builder(Component.literal(pageText), (btn) -> {
        }).bounds(startX + (width / 2) - 18, startY, 36, 12).build();
        pageInfo.active = false;
        screen.addManagedWidget(pageInfo);

        // Botão para baixo ▼
        if (scrollOffset + MAX_VISIBLE_FARMS < totalMachines) {
            Button downButton = Button.builder(Component.literal("▼"), (btn) -> {
                scrollOffset = Math.min(scrollOffset + 1, totalMachines - MAX_VISIBLE_FARMS);
                screen.rebuild();
            }).bounds(startX + width - 18, startY, 18, 12).build();
            downButton.setTooltip(Tooltip.create(Component.translatable("gui.farm.tooltip.scroll_down")));
            screen.addManagedWidget(downButton);
        }
    }

    public void updateOpenFarmButton() {
        if (openFarmButton != null) {
            screen.removeManagedWidget(openFarmButton);
            openFarmButton = null;
        }

        if (screen.getSelectedFarm() == null && screen.getSelectedTurret() == null) return;

        int btnX = screen.getGuiLeft() + 178;
        int btnY = screen.getGuiTop() + 158;
        int btnWidth = 154;
        int btnHeight = 18;

        // Farm: ativar/desativar (bind/unbind). Turret: idem.
        boolean isActive;
        if (screen.getSelectedFarm() != null) {
            isActive = screen.getSelectedFarm().getStatus();
        } else {
            isActive = screen.getSelectedTurret().isBound();
        }

        openFarmButton = Button.builder(isActive
                        ? Component.translatable("gui.farm.deactivate")
                        : Component.translatable("gui.farm.activate"), (btn) -> {
                if (screen.getSelectedFarm() != null) {
                    screen.getManagerMenu().toggleFarmStatus(screen.getSelectedFarm());
                } else if (screen.getSelectedTurret() != null) {
                    screen.getManagerMenu().toggleTurretStatus(screen.getSelectedTurret());
                }
            }).bounds(btnX, btnY, btnWidth, btnHeight).build();
        screen.addManagedWidget(openFarmButton);

        // Botões de ação (coletar/upgrade) só fazem sentido para farms.
        if (screen.getSelectedFarm() != null) {
            updateCollectButton();
        } else {
            removeActionButtons();
        }
    }

    private void removeActionButtons() {
        if (collectFarmButton != null) {
            screen.removeManagedWidget(collectFarmButton);
            collectFarmButton = null;
        }
        if (upgradeFarmButton != null) {
            screen.removeManagedWidget(upgradeFarmButton);
            upgradeFarmButton = null;
        }
        if (downgradeFarmButton != null) {
            screen.removeManagedWidget(downgradeFarmButton);
            downgradeFarmButton = null;
        }
    }

    public void updateCollectButton() {
        removeActionButtons();

        if (screen.getSelectedFarm() == null) return;

        int btnX = screen.getGuiLeft() + 178;
        int btnY = screen.getGuiTop() + 138;
        int btnWidth = 50;
        int btnHeight = 18;

        // Condições para habilitar cada ação (feedback visual: botão "apagado" quando indisponível)
        boolean canCollect = false;
        boolean canUpgrade = false;
        boolean canDowngrade = false;
        if (screen.getSelectedBlockEntity() instanceof BaseFarmBlockEntity baseFarm) {
            canCollect = baseFarm.getTotalItemCount() > 0 || baseFarm.getTotalFluidAmount() > 0;
            canUpgrade = baseFarm.canUpgradeTier();
            canDowngrade = baseFarm.getTier() > 1;
        }
        // O botão coletar exige a tech "collect" desbloqueada pelo jogador.
        boolean collectTech = PlayerFarmData.isClientTechUnlocked(FarmManagerBlockEntity.TECH_COLLECT);

        FarmInfo selectedFarm = screen.getSelectedFarm();
        collectFarmButton = Button.builder(Component.translatable("gui.farm.collect"), (btn) -> {
            if (screen.getSelectedFarm() != null) {
                screen.getManagerMenu().collectFarm(screen.getSelectedFarm());
            }
        }).bounds(btnX, btnY, btnWidth, btnHeight).build();
        collectFarmButton.active = collectTech && canCollect;
        collectFarmButton.setTooltip(Tooltip.create(Component.translatable(!collectTech
                ? "gui.farm.tooltip.collect_requires_tech"
                : (canCollect
                ? "gui.farm.tooltip.collect_available"
                : "gui.farm.tooltip.collect_empty"))));
        screen.addManagedWidget(collectFarmButton);

        upgradeFarmButton = Button.builder(Component.translatable("gui.farm.tier_up"), (btn) -> {
            if (screen.getSelectedFarm() != null) {
                screen.getManagerMenu().upgradeFarmTier(screen.getSelectedFarm());
            }
        }).bounds(btnX + btnWidth + 2, btnY, btnWidth, btnHeight).build();
        upgradeFarmButton.active = canUpgrade;
        upgradeFarmButton.setTooltip(Tooltip.create(Component.translatable(canUpgrade
                ? "gui.farm.tooltip.upgrade_available"
                : "gui.farm.tooltip.upgrade_blocked")));
        screen.addManagedWidget(upgradeFarmButton);

        downgradeFarmButton = Button.builder(Component.translatable("gui.farm.tier_down"), (btn) -> {
            if (screen.getSelectedFarm() != null) {
                screen.getManagerMenu().downgradeFarmTier(screen.getSelectedFarm());
            }
        }).bounds(btnX + (btnWidth + 2) * 2, btnY, btnWidth, btnHeight).build();
        downgradeFarmButton.active = canDowngrade;
        downgradeFarmButton.setTooltip(Tooltip.create(Component.translatable(canDowngrade
                ? "gui.farm.tooltip.downgrade_available"
                : "gui.farm.tooltip.downgrade_blocked")));
        screen.addManagedWidget(downgradeFarmButton);
    }

    public boolean handleScroll(double scrollX, double scrollY) {
        boolean defenses = screen.getSelectedListTab() == 1;
        int total;
        if (defenses) {
            total = screen.getManagerMenu().getBlockEntity().getTurretInfoList().size();
        } else {
            total = screen.getManagerMenu().getBlockEntity().getFarmInfoList().size();
        }
        if (total == 0) return false;

        int maxScroll = Math.max(0, total - MAX_VISIBLE_FARMS);
        if (scrollY > 0) {
            scrollOffset = Math.max(0, scrollOffset - 1);
        } else if (scrollY < 0) {
            scrollOffset = Math.min(maxScroll, scrollOffset + 1);
        } else {
            return false;
        }

        screen.rebuild();
        return true;
    }
}