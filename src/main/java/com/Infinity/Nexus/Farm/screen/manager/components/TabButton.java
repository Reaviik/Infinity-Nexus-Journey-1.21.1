package com.Infinity.Nexus.Farm.screen.manager.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Botão de aba (ex: Tecnologias/Receitas) exibido na linha do título da era.
 * Realça a aba selecionada com borda verde, igual aos botões de era.
 */
public class TabButton extends Button {
    private final boolean selected;

    public TabButton(int x, int y, int width, int height, Component label, boolean selected, OnPress onPress) {
        super(x, y, width, height, label, onPress, DEFAULT_NARRATION);
        this.selected = selected;
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isMouseOver(mouseX, mouseY);

        if (selected) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x3344AA44);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0xFF55FF55);
            guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), 0xFF55FF55);
            guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), 0xFF55FF55);
            guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), 0xFF55FF55);
        } else if (hovered) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22FFFFFF);
        } else {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22000000);
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, 0x33AAAAAA);
        }

        guiGraphics.drawString(Minecraft.getInstance().font, getMessage().getString(), getX() + 4, getY() + 2, 0xFFFFFF);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= getY() && mouseY <= getY() + getHeight();
    }
}