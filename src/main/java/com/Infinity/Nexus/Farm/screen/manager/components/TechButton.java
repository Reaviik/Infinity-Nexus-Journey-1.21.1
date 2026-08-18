package com.Infinity.Nexus.Farm.screen.manager.components;

import com.Infinity.Nexus.Farm.technology.Technology;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class TechButton extends Button {
    private final Technology technology;
    private final boolean unlocked;
    private final boolean bought;
    private final boolean requirementsMet;

    public TechButton(int x, int y, Technology technology, boolean unlocked, boolean bought, boolean requirementsMet, OnPress onPress) {
        super(x, y, 22, 22, Component.literal(""), onPress, DEFAULT_NARRATION);
        this.technology = technology;
        this.unlocked = unlocked;
        this.bought = bought;
        this.requirementsMet = requirementsMet;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (requirementsMet) {
            super.onClick(mouseX, mouseY);
        }
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isMouseOver(mouseX, mouseY);

        int fill = bought ? 0x3322AA44 : (unlocked ? 0x33AA8800 : 0x33000000);
        if (!requirementsMet) {
            fill = 0x22000000;
        }
        guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), fill);

        int border = bought ? 0xFF55FF55 : (unlocked ? 0xFFAA8800 : 0xFF555555);
        if (!requirementsMet) {
            border = 0xFF884444;
        }
        guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + 1, border);
        guiGraphics.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), border);
        guiGraphics.fill(getX(), getY(), getX() + 1, getY() + getHeight(), border);
        guiGraphics.fill(getX() + getWidth() - 1, getY(), getX() + getWidth(), getY() + getHeight(), border);

        if (hovered) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x22FFFFFF);
        }

        // Ícone do item centralizado, sem texto
        ItemStack icon = technology.icon();
        int itemX = getX() + (getWidth() - 16) / 2;
        int itemY = getY() + (getHeight() - 16) / 2;
        guiGraphics.renderItem(icon, itemX, itemY);

        // Estado
        if (bought) {
            guiGraphics.drawString(Minecraft.getInstance().font, "§a✔", getX() + getWidth() - 9, getY() + 2, 0xFFFFFFFF);
        } else if (!requirementsMet) {
            guiGraphics.drawString(Minecraft.getInstance().font, "§c§l?", getX() + getWidth() - 9, getY() + 2, 0xFFFFFFFF);
        } else if (!unlocked) {
            guiGraphics.drawString(Minecraft.getInstance().font, "§7§l?", getX() + getWidth() - 9, getY() + 2, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= getY() && mouseY <= getY() + getHeight();
    }
}