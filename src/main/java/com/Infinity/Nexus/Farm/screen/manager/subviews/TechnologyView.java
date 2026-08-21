package com.Infinity.Nexus.Farm.screen.manager.subviews;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.components.EraButton;
import com.Infinity.Nexus.Farm.screen.manager.components.RecipeButton;
import com.Infinity.Nexus.Farm.screen.manager.components.TabButton;
import com.Infinity.Nexus.Farm.screen.manager.components.TechButton;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

public class TechnologyView {

    // Botões de era (quantidade dinâmica conforme as eras do datapack) - posição inicial do botão de teste (3,14)
    private static final int ERA_BUTTON_SIZE = 13;
    private static final int ERA_BUTTON_GAP = 1;
    private static final int ERA_BUTTON_COLS = 1;
    private static final int ERA_START_X = 3;
    private static final int ERA_START_Y = 16;

    // Área de tecnologias em um grid de 4 linhas x 9 colunas (substitui o painel "Farm Manager Status")
    private static final int TECH_BUTTON_SIZE = 22;
    private static final int TECH_BUTTON_GAP = 1;
    private static final int TECH_AREA_X = 95;
    private static final int TECH_AREA_Y = 33;
    private static final int TECH_GRID_COLS = 9;
    private static final int TECH_GRID_ROWS = 4;

    // Abas (Tecnologias/Receitas) na linha do título da era
    private static final int TAB_BUTTON_WIDTH = 40;
    private static final int TAB_BUTTON_HEIGHT = 12;
    private static final int TAB_BUTTON_Y = 3;
    private static final int TAB_BUTTON_GAP = 2;

    private final ManagerScreen screen;
    private final List<Button> eraButtons = new ArrayList<>();
    private final List<TechButton> techButtons = new ArrayList<>();
    private final List<RecipeButton> recipeButtons = new ArrayList<>();
    private final List<Button> tabButtons = new ArrayList<>();
    private Button managerUpgradeButton = null;
    private Button autoCollectButton = null;

    public TechnologyView(ManagerScreen screen) {
        this.screen = screen;
    }

    public void build() {
        eraButtons.clear();
        techButtons.clear();
        recipeButtons.clear();
        tabButtons.clear();

        createEraButtons();
        createTabButtons();
        if (screen.getSelectedTab() == 1) {
            createRecipeButtons();
        } else {
            createTechButtons();
        }

        // O botão de upgrade do manager só aparece na tela de status (nenhuma era selecionada)
        if (screen.getSelectedEra() < 0) {
            createManagerUpgradeButton();
            createAutoCollectButton();
        } else {
            removeManagerUpgradeButton();
            removeAutoCollectButton();
        }
    }

    private void removeAutoCollectButton() {
        if (autoCollectButton != null) {
            screen.removeManagedWidget(autoCollectButton);
            autoCollectButton = null;
        }
    }

    private void createAutoCollectButton() {
        removeAutoCollectButton();

        // Autocoleta: exige a tech auto_collect desbloqueada pelo dono.
        if (!PlayerFarmData.isClientTechUnlocked(FarmManagerBlockEntity.TECH_AUTO_COLLECT)) {
            return;
        }
        boolean enabled = screen.getManagerMenu().isAutoCollectEnabled();
        autoCollectButton = Button.builder(
                Component.translatable("gui.farm.auto_collect", enabled ? "ON" : "OFF"), (btn) -> {
                    screen.getManagerMenu().toggleAutoCollect();
                    screen.rebuild();
                }).bounds(screen.getGuiLeft() + 198, screen.getGuiTop() + 110, 108, 18).build();
        autoCollectButton.setTooltip(Tooltip.create(Component.translatable("gui.farm.tooltip.auto_collect")));
        screen.addManagedWidget(autoCollectButton);
    }

    private void removeManagerUpgradeButton() {
        if (managerUpgradeButton != null) {
            screen.removeManagedWidget(managerUpgradeButton);
            managerUpgradeButton = null;
        }
    }

    private void createManagerUpgradeButton() {
        if (managerUpgradeButton != null) {
            screen.removeManagedWidget(managerUpgradeButton);
            managerUpgradeButton = null;
        }

        var manager = screen.getManagerMenu().getBlockEntity();
        boolean canUpgrade = manager.canUpgradeTier();
        int tier = manager.getTier();

        Component label = canUpgrade
                ? Component.translatable("gui.farm.manager_ready_up")
                : Component.translatable("gui.farm.manager_upgrade", tier);

        managerUpgradeButton = Button.builder(label, (btn) -> {
            if (canUpgrade) {
                screen.getManagerMenu().upgradeManagerTier();
            }
        }).bounds(screen.getGuiLeft() + 198, screen.getGuiTop() + 88, 108, 18).build();
        managerUpgradeButton.active = canUpgrade;
        managerUpgradeButton.setTooltip(Tooltip.create(Component.translatable(canUpgrade
                ? "gui.farm.tooltip.manager_upgrade_available"
                : "gui.farm.tooltip.manager_upgrade_blocked")));
        screen.addManagedWidget(managerUpgradeButton);
    }

    private void createEraButtons() {
        int selectedEra = screen.getSelectedEra();
        int eraCount = EraRegistry.getEraCount();
        int playerEra = PlayerFarmData.getClientEraIndex();
        for (int i = 0; i < eraCount; i++) {
            int col = i % ERA_BUTTON_COLS;
            int row = i / ERA_BUTTON_COLS;
            int x = screen.getGuiLeft() + ERA_START_X + col * (ERA_BUTTON_SIZE + ERA_BUTTON_GAP);
            int y = screen.getGuiTop() + ERA_START_Y + row * (ERA_BUTTON_SIZE + ERA_BUTTON_GAP);
            final int era = i;
            final boolean locked = i > playerEra;

            boolean isSelected = selectedEra == era;
            Button button = new EraButton(x, y, 82, ERA_BUTTON_SIZE, era, isSelected, locked, (btn) -> {
                if (locked) {
                    return;
                }
                // Clica de novo na mesma era para deselecionar e voltar ao status
                screen.setSelectedEra((screen.getSelectedEra() == era) ? -1 : era);
                screen.rebuild();
            });
            button.setTooltip(Tooltip.create(Component.literal(EraRegistry.getEraName(era)
                    + (locked ? "\n" + Component.translatable("gui.farm.tooltip.era_locked").getString() : ""))));
            screen.addManagedWidget(button);
            eraButtons.add(button);
        }
    }

    private void createTabButtons() {
        if (screen.getSelectedEra() < 0)
            return;
        int gridEndX = TECH_AREA_X + TECH_GRID_COLS * (TECH_BUTTON_SIZE + TECH_BUTTON_GAP) - TECH_BUTTON_GAP;
        int tab2X = screen.getGuiLeft() + gridEndX - TAB_BUTTON_WIDTH;
        int tab1X = tab2X - TAB_BUTTON_WIDTH - TAB_BUTTON_GAP;
        int y = screen.getGuiTop() + TAB_BUTTON_Y;

        Button tabTechs = new TabButton(tab1X, y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT,
                Component.translatable("gui.farm.tab.techs"), screen.getSelectedTab() == 0,
                (btn) -> {
                    screen.setSelectedTab(0);
                    screen.rebuild();
                });
        Button tabRecipes = new TabButton(tab2X, y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT,
                Component.translatable("gui.farm.tab.recipes"), screen.getSelectedTab() == 1,
                (btn) -> {
                    screen.setSelectedTab(1);
                    screen.rebuild();
                });
        screen.addManagedWidget(tabTechs);
        screen.addManagedWidget(tabRecipes);
        tabButtons.add(tabTechs);
        tabButtons.add(tabRecipes);
    }

    private void createTechButtons() {
        int selectedEra = screen.getSelectedEra();
        if (selectedEra < 0) return;
        List<Technology> techs = TechnologyRegistry.getByEra(EraRegistry.getEraId(selectedEra));
        int managerTier = screen.getManagerMenu().getBlockEntity().getTier();
        boolean[][] occupied = new boolean[TECH_GRID_ROWS][TECH_GRID_COLS];
        int nextFree = 0;
        for (int i = 0; i < techs.size(); i++) {
            Technology tech = techs.get(i);
            int cell = resolveTechCell(tech, occupied, nextFree);
            nextFree = Math.max(nextFree, cell + 1);
            int col = cell % TECH_GRID_COLS;
            int row = cell / TECH_GRID_COLS;
            int x = screen.getGuiLeft() + TECH_AREA_X + col * (TECH_BUTTON_SIZE + TECH_BUTTON_GAP);
            int y = screen.getGuiTop() + TECH_AREA_Y + row * (TECH_BUTTON_SIZE + TECH_BUTTON_GAP);

            boolean unlocked = PlayerFarmData.isClientTechUnlocked(tech.id());
            boolean bought = PlayerFarmData.isClientTechBought(tech.id());
            boolean tierLocked = managerTier < tech.requiredTier();
            boolean eraLocked = EraRegistry.getEraIndex(tech.era()) > PlayerFarmData.getClientEraIndex();
            boolean requirementsMet = !tierLocked && !eraLocked && TechnologyRegistry.hasRequirementsMet(PlayerFarmData.getClientUnlockedTechs(), tech);

            TechButton button = new TechButton(x, y, tech, unlocked, bought, requirementsMet, (btn) -> screen.openTechPopup(tech));
            Component tooltip;
            if (tierLocked) {
                tooltip = Component.translatable("gui.farm.tooltip.tech_requires_tier", tech.requiredTier());
            } else if (eraLocked) {
                tooltip = Component.translatable("gui.farm.tooltip.era_locked");
            } else if (!unlocked) {
                tooltip = Component.translatable("gui.farm.tooltip.tech_click_unlock");
            } else if (!bought) {
                tooltip = Component.translatable("gui.farm.tooltip.tech_click_buy");
            } else if (tech.canPurchase(PlayerFarmData.getClientTechPurchaseCount(tech.id()))) {
                tooltip = Component.translatable("gui.farm.tooltip.tech_click_buy_again");
            } else {
                tooltip = Component.translatable("gui.farm.tooltip.tech_already_owned");
            }
            // Linha de dependência sempre presente quando a tecnologia tem dependências
            if (!tech.requires().isEmpty()) {
                tooltip = Component.empty()
                        .append(tooltip)
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.farm.tooltip.tech_dependency", TechnologyRegistry.getRequiredNames(tech)));
            }
// Nome da tecnologia sempre em primeiro lugar, seguido da descrição
            MutableComponent base = Component.empty()
                    .append(Component.literal(tech.name()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            if (!tech.description().isBlank()) {
                base = base.append(Component.literal("\n"))
                        .append(Component.literal(tech.description()).withStyle(ChatFormatting.GRAY));
            }
            tooltip = base.append(Component.literal("\n")).append(tooltip);
            button.setTooltip(Tooltip.create(tooltip));
            screen.addManagedWidget(button);
            techButtons.add(button);
        }
    }

    private void createRecipeButtons() {
        int selectedEra = screen.getSelectedEra();
        if (selectedEra < 0) return;
        List<RecipeUnlock> unlocks = RecipeUnlockRegistry.getByEra(EraRegistry.getEraId(selectedEra));
        int managerTier = screen.getManagerMenu().getBlockEntity().getTier();
        boolean[][] occupied = new boolean[TECH_GRID_ROWS][TECH_GRID_COLS];
        int nextFree = 0;
        for (int i = 0; i < unlocks.size(); i++) {
            RecipeUnlock unlock = unlocks.get(i);
            int cell = resolveCell(unlock.gridPosition(), unlock.recipeId().toString(), unlock.position(), occupied, nextFree);
            nextFree = Math.max(nextFree, cell + 1);
            int col = cell % TECH_GRID_COLS;
            int row = cell / TECH_GRID_COLS;
            int x = screen.getGuiLeft() + TECH_AREA_X + col * (TECH_BUTTON_SIZE + TECH_BUTTON_GAP);
            int y = screen.getGuiTop() + TECH_AREA_Y + row * (TECH_BUTTON_SIZE + TECH_BUTTON_GAP);

            boolean unlocked = PlayerFarmData.isClientRecipeUnlocked(unlock.recipeId().toString());
            boolean tierLocked = managerTier < unlock.requiredTier();
            boolean eraLocked = EraRegistry.getEraIndex(unlock.era()) > PlayerFarmData.getClientEraIndex();
            boolean requirementsMet = !tierLocked && !eraLocked && RecipeUnlockRegistry.hasRequirementsMet(
                    PlayerFarmData.getClientUnlockedTechs(), PlayerFarmData.getClientUnlockedRecipes(), unlock);

            RecipeButton button = new RecipeButton(x, y, unlock, unlocked, requirementsMet, (btn) -> screen.openRecipePopup(unlock));
            Component tooltip;
            if (tierLocked) {
                tooltip = Component.translatable("gui.farm.tooltip.recipe_requires_tier", unlock.requiredTier());
            } else if (eraLocked) {
                tooltip = Component.translatable("gui.farm.tooltip.era_locked");
            } else if (!unlocked) {
                tooltip = Component.translatable("gui.farm.tooltip.recipe_click_unlock");
            } else {
                tooltip = Component.translatable("gui.farm.tooltip.recipe_unlocked");
            }
            if (!unlock.requires().isEmpty()) {
                tooltip = Component.empty()
                        .append(tooltip)
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.farm.tooltip.tech_dependency", RecipeUnlockRegistry.getRequiredNames(unlock)));
            }
// Nome da receita sempre em primeiro lugar (output + tier romano), seguido da descrição
            MutableComponent base = Component.empty()
                    .append(button.getDisplayName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
            if (!unlock.description().isBlank()) {
                base = base.append(Component.literal("\n"))
                        .append(Component.literal(unlock.description()).withStyle(ChatFormatting.GRAY));
            }
            tooltip = base.append(Component.literal("\n")).append(tooltip);
            button.setTooltip(Tooltip.create(tooltip));
            screen.addManagedWidget(button);
            recipeButtons.add(button);
        }
    }

    /**
     * Resolve a célula (0-based) no grid 4x9. Usa a {@code position}
     * ("linha:coluna", 1-based) se válida e livre; senão o próximo espaço livre.
     * Posições fora do grid (ex: linha &gt; 4 ou coluna &gt; 9) geram um aviso no
     * console e o item é posicionado automaticamente.
     */
    private int resolveCell(int[] position, String id, String positionRaw, boolean[][] occupied, int nextFree) {
        if (position != null) {
            int row = position[0] - 1;
            int col = position[1] - 1;
            if (col >= 0 && col < TECH_GRID_COLS && row >= 0 && row < TECH_GRID_ROWS && !occupied[row][col]) {
                occupied[row][col] = true;
                return row * TECH_GRID_COLS + col;
            }
            if (col < 0 || col >= TECH_GRID_COLS || row < 0 || row >= TECH_GRID_ROWS) {
                InfinityNexusFarm.LOGGER.warn("[Farm] '{}' com position '{}' fora do grid {}x{}; posicionado automaticamente",
                        id, positionRaw, TECH_GRID_ROWS, TECH_GRID_COLS);
            }
        }
        for (int cell = nextFree; cell < TECH_GRID_COLS * TECH_GRID_ROWS; cell++) {
            int r = cell / TECH_GRID_COLS;
            int c = cell % TECH_GRID_COLS;
            if (!occupied[r][c]) {
                occupied[r][c] = true;
                return cell;
            }
        }
        return nextFree % (TECH_GRID_COLS * TECH_GRID_ROWS);
    }

    private int resolveTechCell(Technology tech, boolean[][] occupied, int nextFree) {
        return resolveCell(tech.gridPosition(), tech.id(), tech.position(), occupied, nextFree);
    }
}
