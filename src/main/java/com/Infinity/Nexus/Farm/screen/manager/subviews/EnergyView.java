package com.Infinity.Nexus.Farm.screen.manager.subviews;

import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class EnergyView {

    private static final int LABEL_X = 95;
    private static final int LABEL_Y = 34;
    private static final int BAR_X = 94;
    private static final int BAR_Y = 44;
    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 12;

    private final ManagerScreen screen;

    public EnergyView(ManagerScreen screen) {
        this.screen = screen;
    }

    public void assign() {
    }

    public void render(GuiGraphics guiGraphics) {
        if (screen.getSelectedEra() >= 0) return;

        int stored = screen.getManagerMenu().getEnergyStored();
        int max = Math.max(1, screen.getManagerMenu().getMaxEnergyStored());
        int x = screen.getGuiLeft() + BAR_X;
        int y = screen.getGuiTop() + BAR_Y;

        // Rótulo + % na linha do título
        guiGraphics.drawString(screen.getFont(), Component.translatable("gui.farm.energy"), screen.getGuiLeft() + LABEL_X, screen.getGuiTop() + LABEL_Y, 0xFFFFFF);
        int pct = (int) ((long) stored * 100 / max);
        String pctText = pct + "%";
        guiGraphics.drawString(screen.getFont(), pctText, x + BAR_WIDTH - screen.getFont().width(pctText), screen.getGuiTop() + LABEL_Y, 0xFFFFFF);

        // Fundo da barra
        guiGraphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF333333);
        // Preenchimento
        int fill = (int) ((long) stored * BAR_WIDTH / max);
        if (fill > 0) guiGraphics.fill(x, y, x + fill, y + BAR_HEIGHT, 0xFF00CC44);
        // Borda
        guiGraphics.fill(x, y, x + BAR_WIDTH, y + 1, 0xFF666666);
        guiGraphics.fill(x, y + BAR_HEIGHT - 1, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF666666);
        guiGraphics.fill(x, y, x + 1, y + BAR_HEIGHT, 0xFF666666);
        guiGraphics.fill(x + BAR_WIDTH - 1, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF666666);
    }

    public void renderTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (screen.getSelectedEra() >= 0) return;

        int x = screen.getGuiLeft() + BAR_X;
        int y = screen.getGuiTop() + BAR_Y;
        if (mouseX >= x && mouseX <= x + BAR_WIDTH && mouseY >= y && mouseY <= y + BAR_HEIGHT) {
            guiGraphics.renderTooltip(screen.getFont(), Component.literal(
                    screen.getManagerMenu().getEnergyStored() + " / " + screen.getManagerMenu().getMaxEnergyStored()), mouseX, mouseY);
        }
    }
}