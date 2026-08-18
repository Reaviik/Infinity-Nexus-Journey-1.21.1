package com.Infinity.Nexus.Farm.screen.manager.components;

import com.Infinity.Nexus.Farm.component.FarmInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class FarmButton extends Button {
    private final FarmInfo farmInfo;
    private final boolean isSelected;

    private final String displayName;
    private final String displayPos;
    private final String displayStatus;

    public FarmButton(int x, int y, int width, int height, FarmInfo farmInfo, boolean isSelected, OnPress onPress) {
        super(x, y, width, height, Component.literal(""), onPress, DEFAULT_NARRATION);
        this.farmInfo = farmInfo;
        this.isSelected = isSelected;

        String name = farmInfo.getFarmType();
        if (name.length() > 14) name = name.substring(0, 12) + "...";
        this.displayName = "§f" + name;

        String pos = farmInfo.getPosition().getX() + ", " + farmInfo.getPosition().getY() + ", " + farmInfo.getPosition().getZ();
        this.displayPos = "§7" + pos;

        this.displayStatus = farmInfo.getStatus()
                ? Component.translatable("gui.farm.active").getString()
                : Component.translatable("gui.farm.inactive").getString();
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isMouseOver(mouseX, mouseY);

        // Sem background opaco (mostra o fundo da GUI). Destaque dinâmico apenas se
        // selecionado ou hovered.
        if (isSelected) {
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
            // Divisória sutil
            guiGraphics.fill(getX() + 2, getY() + getHeight() - 1, getX() + getWidth() - 2, getY() + getHeight(), 0x11FFFFFF);
        }

        // Ícone de status
        String statusIcon = farmInfo.getStatus() ? "●" : "○";
        int iconColor = farmInfo.getStatus() ? 0xFF00FF00 : 0xFFFF0000;
        guiGraphics.drawString(Minecraft.getInstance().font, statusIcon, getX() + 4, getY() + 4, iconColor);

        // Nome
        guiGraphics.drawString(Minecraft.getInstance().font, displayName, getX() + 14, getY() + 4, 0xFFFFFF);
        // Posição
        guiGraphics.drawString(Minecraft.getInstance().font, displayPos, getX() + 14, getY() + 14, 0xAAAAAA);
        // Status
        guiGraphics.drawString(Minecraft.getInstance().font, Component.translatable("gui.farm.button_status", displayStatus), getX() + 14, getY() + 24, 0xAAAAAA);

        // Indicador de seleção/hover
        if (isSelected || hovered) {
            guiGraphics.drawString(Minecraft.getInstance().font, "►", getX() + getWidth() - 10, getY() + 12, isSelected ? 0xFF55FF55 : 0x88FFFFFF);
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= getY() && mouseY <= getY() + getHeight();
    }
}