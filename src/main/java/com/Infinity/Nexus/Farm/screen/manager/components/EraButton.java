package com.Infinity.Nexus.Farm.screen.manager.components;

import com.Infinity.Nexus.Farm.technology.EraRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class EraButton extends Button {
    private final int era;
    private final boolean isSelected;
    private final boolean isLocked;

    public EraButton(int x, int y, int width, int height, int era, boolean isSelected, boolean isLocked, OnPress onPress) {
        super(x, y, width, height, Component.literal(""), onPress, DEFAULT_NARRATION);
        this.era = era;
        this.isSelected = isSelected;
        this.isLocked = isLocked;
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isMouseOver(mouseX, mouseY) && !isLocked;

        if (isLocked) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22000000);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0x33444444);
            guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), 0x33444444);
            guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), 0x33444444);
            guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), 0x33444444);
        } else if (isSelected) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x3344AA44);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0xFF55FF55);
            guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), 0xFF55FF55);
            guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), 0xFF55FF55);
            guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), 0xFF55FF55);
        } else if (hovered) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22FFFFFF);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0x66FFFFFF);
            guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), 0x66FFFFFF);
            guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), 0x66FFFFFF);
            guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), 0x66FFFFFF);
        } else {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x11000000);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0x33AAAAAA);
            guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), 0x33555555);
            guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), 0x33AAAAAA);
            guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), 0x33AAAAAA);
        }

        guiGraphics.drawString(Minecraft.getInstance().font, EraRegistry.getEraName(era), getX() + 4, getY() + 2, isLocked ? 0x666666 : 0xFFFFFF);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= getY() && mouseY <= getY() + getHeight();
    }
}
