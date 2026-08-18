package com.Infinity.Nexus.Farm.screen.manager.subviews;

import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.manager.utils.NumberFormatting;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class ManagerStatusView {

    private static final int PROGRESS_BAR_X = 204;
    private static final int PROGRESS_BAR_Y = 44;
    private static final int PROGRESS_BAR_WIDTH = 100;
    private static final int PROGRESS_BAR_HEIGHT = 12;

    private final ManagerScreen screen;

    public ManagerStatusView(ManagerScreen screen) {
        this.screen = screen;
    }

    public void render(GuiGraphics guiGraphics) {
        int energyStored = screen.getManagerMenu().getEnergyStored();

        // Lado Esquerdo do painel: quando uma era está selecionada vira a área de tecnologias
        if (screen.getSelectedEra() >= 0) {
            if (TechnologyRegistry.getByEra(EraRegistry.getEraId(screen.getSelectedEra())).isEmpty()) {
                guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.no_tech"), 95, 40, 0xAAAAAA);
                guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.no_tech_era"), 95, 52, 0xAAAAAA);
            }
        } else {
            int activeFarms = screen.getManagerMenu().getActiveFarms();
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.farms", activeFarms), 95, 22, 0xAAAAAA);

            String managerStatus = (energyStored > 0)
                    ? Component.translatable("gui.farm.active").getString()
                    : Component.translatable("gui.farm.no_energy").getString();
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.status_label", managerStatus), 95, 58, 0xAAAAAA);

            // Progresso da era atual (meta de conclusão)
            int playerEra = com.Infinity.Nexus.Farm.client.PlayerFarmData.getClientEraIndex();
            String eraName = EraRegistry.getEraName(playerEra);
            String goalItem = EraRegistry.getEraGoalItem(playerEra);
            int goalCount = EraRegistry.getEraGoalCount(playerEra);
            if (goalItem.isEmpty() || goalCount <= 0) {
                guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.era_no_goal", eraName), 95, 70, 0xAAAAAA);
            } else {
                int current = com.Infinity.Nexus.Farm.client.PlayerFarmData.getClientEraResourceAmount(goalItem);
                boolean completed = current >= goalCount;
                int textColor = completed ? 0x55FF55 : 0xAAAAAA;
                String label = Component.translatable("gui.farm.era_goal_label", eraName).getString();
                guiGraphics.drawString(screen.getFont(), label, 95, 70, textColor);
                int iconX = 95;
                ItemStack goalStack = ItemStack.EMPTY;
                try {
                    var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(goalItem)).orElse(null);
                    if (item != null) {
                        goalStack = new ItemStack(item, 1);
                    }
                } catch (Exception ignored) {
                }
                if (!goalStack.isEmpty()) {
                    guiGraphics.renderItem(goalStack, iconX, 78);
                    guiGraphics.drawString(screen.getFont(), current + "/" + goalCount, iconX + 18, 82, textColor);
                } else {
                    guiGraphics.drawString(screen.getFont(), current + "/" + goalCount, iconX, 82, textColor);
                }
            }

            // Processo em forma de barra (progress / maxProgress)
            int managerTier = screen.getManagerMenu().getManagerTier();
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.manager_tier", managerTier), 205, 22, 0xAAAAAA);

            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.process_label"), 205, 34, 0xAAAAAA);
            drawProgressBar(guiGraphics);

            int managerProcesses = screen.getManagerMenu().getManagerTotalProcesses();
            guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.manager_processes", NumberFormatting.compact(managerProcesses)), 205, 58, 0xAAAAAA);
        }
    }

    private void drawProgressBar(GuiGraphics guiGraphics) {
        int progress = screen.getManagerMenu().getProgress();
        int maxProgress = Math.max(1, screen.getManagerMenu().getMaxProgress());
        int x = PROGRESS_BAR_X;
        int y = PROGRESS_BAR_Y;

        // % do processo alinhado à direita da barra, na linha de título acima dela (igual à energia)
        int pct = (int) ((long) progress * 100 / maxProgress);
        String pctText = pct + "%";
        guiGraphics.drawString(screen.getFont(), pctText, x + PROGRESS_BAR_WIDTH - screen.getFont().width(pctText), y - 10, 0xFFFFFF);

        // Fundo
        guiGraphics.fill(x, y, x + PROGRESS_BAR_WIDTH, y + PROGRESS_BAR_HEIGHT, 0xFF333333);
        // Preenchimento
        int fill = (int) ((long) progress * PROGRESS_BAR_WIDTH / maxProgress);
        if (fill > 0) guiGraphics.fill(x, y, x + fill, y + PROGRESS_BAR_HEIGHT, 0xFF22AAFF);
        // Borda
        guiGraphics.fill(x, y, x + PROGRESS_BAR_WIDTH, y + 1, 0xFF666666);
        guiGraphics.fill(x, y + PROGRESS_BAR_HEIGHT - 1, x + PROGRESS_BAR_WIDTH, y + PROGRESS_BAR_HEIGHT, 0xFF666666);
        guiGraphics.fill(x, y, x + 1, y + PROGRESS_BAR_HEIGHT, 0xFF666666);
        guiGraphics.fill(x + PROGRESS_BAR_WIDTH - 1, y, x + PROGRESS_BAR_WIDTH, y + PROGRESS_BAR_HEIGHT, 0xFF666666);
    }
}