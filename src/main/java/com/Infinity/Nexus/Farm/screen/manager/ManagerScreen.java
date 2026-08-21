package com.Infinity.Nexus.Farm.screen.manager;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.TurretInfo;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.screen.manager.popup.RecipeConfirmationPopup;
import com.Infinity.Nexus.Farm.screen.manager.popup.TechConfirmationPopup;
import com.Infinity.Nexus.Farm.screen.manager.subviews.EnergyView;
import com.Infinity.Nexus.Farm.screen.manager.subviews.FarmDetailsView;
import com.Infinity.Nexus.Farm.screen.manager.subviews.FarmListView;
import com.Infinity.Nexus.Farm.screen.manager.subviews.ManagerStatusView;
import com.Infinity.Nexus.Farm.screen.manager.subviews.TechnologyView;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

public class ManagerScreen extends AbstractContainerScreen<ManagerMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "textures/gui/farm_manager_gui_2.png");

    // Dimensões e Posições da GUI (512x280)
    protected int Width;
    protected int Height;

    // Componentes e Estado
    private int tickCounter = 0;
    private FarmInfo selectedFarm = null;
    private TurretInfo selectedTurret = null;
    private BlockEntity selectedBlockEntity = null;
    private int selectedEra = -1;

    // Aba ativa dentro da era selecionada: 0 = Tecnologias, 1 = Receitas
    private int selectedTab = 0;

    // Aba da lista de máquinas: 0 = Farms, 1 = Defenses
    private int selectedListTab = 0;

    // Assinatura da última lista de farms reconstruída (rebuild por diff)
    private String lastFarmSignature = "";

    // Subviews e componentes
    private final FarmListView farmListView;
    private final TechnologyView technologyView;
    private final ManagerStatusView managerStatusView;
    private final FarmDetailsView farmDetailsView;
    private final EnergyView energyView;
    private final TechConfirmationPopup popup;
    private final RecipeConfirmationPopup recipePopup;

    public ManagerScreen(ManagerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 512;
        this.imageHeight = 280;
        this.farmListView = new FarmListView(this);
        this.technologyView = new TechnologyView(this);
        this.managerStatusView = new ManagerStatusView(this);
        this.farmDetailsView = new FarmDetailsView(this);
        this.energyView = new EnergyView(this);
        this.popup = new TechConfirmationPopup(this);
        this.recipePopup = new RecipeConfirmationPopup(this);
    }

    // ========== ACESSO PARA AS SUBVIEWS ==========

    public ManagerMenu getManagerMenu() {
        return menu;
    }

    public int getGuiLeft() {
        return Width;
    }

    public int getGuiTop() {
        return Height;
    }

    public Font getFont() {
        return font;
    }

    public int getImageWidth() {
        return imageWidth;
    }

    public int getImageHeight() {
        return imageHeight;
    }

    public net.minecraft.client.gui.components.Button addManagedWidget(net.minecraft.client.gui.components.Button widget) {
        return super.addRenderableWidget(widget);
    }

    public void removeManagedWidget(net.minecraft.client.gui.components.Button widget) {
        super.removeWidget(widget);
    }

    public FarmInfo getSelectedFarm() {
        return selectedFarm;
    }

    public TurretInfo getSelectedTurret() {
        return selectedTurret;
    }

    public int getSelectedListTab() {
        return selectedListTab;
    }

    public void setSelectedListTab(int tab) {
        this.selectedListTab = tab;
    }

    public BlockEntity getSelectedBlockEntity() {
        return selectedBlockEntity;
    }

    public int getSelectedEra() {
        return selectedEra;
    }

    public void setSelectedEra(int era) {
        this.selectedEra = era;
    }

    public int getSelectedTab() {
        return selectedTab;
    }

    public void setSelectedTab(int tab) {
        this.selectedTab = tab;
    }

    // ========== INICIALIZAÇÃO ==========

    @Override
    public void init() {
        super.init();

        // Menu inválido (manager removido/descarregado entre servidor e cliente): fecha.
        if (menu.getBlockEntity() == null) {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.closeContainer();
            }
            this.minecraft.setScreen(null);
            return;
        }

        this.Width = (this.width - this.imageWidth) / 2;
        this.Height = (this.height - this.imageHeight) / 2;

        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;

        energyView.assign();
        syncSelectedFarm();
        syncSelectedTurret();
        lastFarmSignature = farmSignature();
        rebuild();
    }

    public void rebuild() {
        this.clearWidgets();
        technologyView.build();
        farmListView.build();
        popup.refresh();
        recipePopup.refresh();
    }

    public void selectFarm(FarmInfo farm) {
        this.selectedFarm = farm;
        this.selectedTurret = null;
        if (menu.getBlockEntity().getLevel() != null && farm != null) {
            this.selectedBlockEntity = menu.getBlockEntity().getLevel().getBlockEntity(farm.getPosition());
        } else {
            this.selectedBlockEntity = null;
        }
        rebuild();
    }

    public void selectTurret(TurretInfo turret) {
        this.selectedTurret = turret;
        this.selectedFarm = null;
        if (menu.getBlockEntity().getLevel() != null && turret != null) {
            this.selectedBlockEntity = menu.getBlockEntity().getLevel().getBlockEntity(turret.getPosition());
        } else {
            this.selectedBlockEntity = null;
        }
        rebuild();
    }

    private void syncSelectedFarm() {
        List<FarmInfo> farms = menu.getBlockEntity().getFarmInfoList();
        if (farms.isEmpty()) {
            selectedFarm = null;
            selectedBlockEntity = null;
            return;
        }
        if (selectedFarm != null) {
            boolean found = false;
            for (FarmInfo f : farms) {
                if (f.getPosition().equals(selectedFarm.getPosition())) {
                    selectedFarm = f;
                    found = true;
                    break;
                }
            }
            if (!found) {
                selectedFarm = farms.get(0);
            }
        } else {
            selectedFarm = farms.get(0);
        }

        if (selectedFarm != null && menu.getBlockEntity().getLevel() != null) {
            selectedBlockEntity = menu.getBlockEntity().getLevel().getBlockEntity(selectedFarm.getPosition());
        }
    }

    /** Sincroniza a seleção da aba Defenses (turrets) com o estado do manager. */
    private void syncSelectedTurret() {
        List<TurretInfo> turrets = menu.getBlockEntity().getTurretInfoList();
        if (turrets.isEmpty()) {
            selectedTurret = null;
            selectedBlockEntity = null;
            return;
        }
        if (selectedTurret != null) {
            boolean found = false;
            for (TurretInfo t : turrets) {
                if (t.getPosition().equals(selectedTurret.getPosition())) {
                    selectedTurret = t;
                    found = true;
                    break;
                }
            }
            if (!found) {
                selectedTurret = turrets.get(0);
            }
        } else {
            selectedTurret = turrets.get(0);
        }

        if (selectedTurret != null && menu.getBlockEntity().getLevel() != null) {
            selectedBlockEntity = menu.getBlockEntity().getLevel().getBlockEntity(selectedTurret.getPosition());
        }
    }

    /**
     * Assinatura determinística da lista de farms (posição + status + tier),
     * usada para reconstruir a GUI apenas quando algo muda de fato.
     */
    private String farmSignature() {
        if (menu.getBlockEntity() == null)
            return "";
        List<FarmInfo> farms = menu.getBlockEntity().getFarmInfoList();
        StringBuilder sb = new StringBuilder();
        sb.append(menu.isAutoCollectEnabled()).append(';');
        farms.stream()
                .sorted((a, b) -> a.getPosition().compareTo(b.getPosition()))
                .forEach(f -> sb.append(f.getPosition()).append(':')
                        .append(f.getStatus()).append(':')
                        .append(f.getTier()).append(';'));
        List<TurretInfo> turrets = menu.getBlockEntity().getTurretInfoList();
        sb.append("T;");
        turrets.stream()
                .sorted((a, b) -> a.getPosition().compareTo(b.getPosition()))
                .forEach(t -> sb.append(t.getPosition()).append(':')
                        .append(t.isBound()).append(';'));
        return sb.toString();
    }

    // ========== POPUP DE TECNOLOGIA ==========

    public void openTechPopup(Technology tech) {
        popup.open(tech);
    }

    public void openRecipePopup(RecipeUnlock unlock) {
        recipePopup.open(unlock);
    }

    // ========== RENDERIZAÇÃO ==========

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        guiGraphics.blit(TEXTURE, Width, Height, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        energyView.render(guiGraphics);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<FarmInfo> farms = menu.getBlockEntity().getFarmInfoList();

        // Títulos fixos
        guiGraphics.drawString(font, playerInventoryTitle, 174, 186, 0xFFFFFF);
        guiGraphics.drawString(font, Component.translatable("gui.farm.manager_inventory"), 322, 3, 0xFFFFFF);
        if (selectedEra >= 0) {
            guiGraphics.drawString(font, "§6" + EraRegistry.getEraName(selectedEra), 95, 3, 0xFFFFFF);
            guiGraphics.drawString(font, Component.translatable("gui.farm.tech_available_tier"), 95, 18, 0xAAAAAA);
        } else {
            guiGraphics.drawString(font, Component.translatable("gui.farm.status"), 95, 3, 0xFFFFFF);
        }
        guiGraphics.drawString(font, Component.translatable("gui.farm.farm_status"), 349, 137, 0xFFFFFF);
        guiGraphics.drawString(font, Component.translatable("gui.farm.farm_list", farms.size()), 4, 137, 0xFFFFFF);
        guiGraphics.drawString(font, title, 4, 3, 0xFFFFFF);

        // Se a lista estiver vazia
        if (farms.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("gui.farm.no_farm"), 12, 165, 0xAAAAAA);
            guiGraphics.drawString(font, Component.translatable("gui.farm.no_farm_connected"), 12, 177, 0xAAAAAA);
        }

        // Renderizar status do Manager
        managerStatusView.render(guiGraphics);

        // Renderizar detalhes da farm selecionada
        farmDetailsView.render(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (popup.isVisible()) {
            // Modo modal: borra/escurece apenas o mundo (sem imagem de menu atrás) e
            // renderiza SOMENTE o popup. Nada da GUI (texturas, textos, itens, slots,
            // tooltips) é desenhado.
            renderBlurredBackground(partialTick);
            popup.render(guiGraphics, mouseX, mouseY, partialTick);
            ticker();
            return;
        }
        if (recipePopup.isVisible()) {
            renderBlurredBackground(partialTick);
            recipePopup.render(guiGraphics, mouseX, mouseY, partialTick);
            ticker();
            return;
        }

        // super.render já desenha o fundo (renderBackground) e os tooltips
        // (renderTooltip) internamente — chamadas redundantes foram removidas.
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Tooltip da barra de energia (coordenadas absolutas do mouse)
        energyView.renderTooltips(guiGraphics, mouseX, mouseY);

        // Rebuild por diff: só reconstrói a GUI quando a lista de farms/status/tier mudou.
        if (tickCounter % 20 == 0) {
            String signature = farmSignature();
            if (!signature.equals(lastFarmSignature)) {
                lastFarmSignature = signature;
                syncSelectedFarm();
                syncSelectedTurret();
                rebuild();
            }
        }

        ticker();
    }

    public void ticker() {
        super.tick();
        tickCounter++;
    }

    // ========== INTERAÇÃO ==========

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (popup.isVisible()) {
            return popup.handleMouseClicked(mouseX, mouseY, button);
        }
        if (recipePopup.isVisible()) {
            return recipePopup.handleMouseClicked(mouseX, mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (farmListView.handleScroll(scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}