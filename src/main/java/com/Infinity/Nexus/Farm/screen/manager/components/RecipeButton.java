package com.Infinity.Nexus.Farm.screen.manager.components;

import com.Infinity.Nexus.Farm.recipe.FarmRecipeUtils;
import com.Infinity.Nexus.Farm.recipe.IFarmRecipe;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Botão de receita desbloqueável no grid do manager (aba Receitas).
 * Ícone = icon do {@link RecipeUnlock} ou o primeiro output da receita.
 */
public class RecipeButton extends Button {
    private final RecipeUnlock unlock;
    private final boolean unlocked;
    private final boolean requirementsMet;

    public RecipeButton(int x, int y, RecipeUnlock unlock, boolean unlocked, boolean requirementsMet, OnPress onPress) {
        super(x, y, 22, 22, Component.literal(""), onPress, DEFAULT_NARRATION);
        this.unlock = unlock;
        this.unlocked = unlocked;
        this.requirementsMet = requirementsMet;
    }

    public RecipeUnlock getUnlock() {
        return unlock;
    }

    public ItemStack icon() {
        if (!unlock.icon().isEmpty())
            return unlock.icon();
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var holder = level.getRecipeManager().byKey(unlock.recipeId()).orElse(null);
            if (holder != null && holder.value() instanceof IFarmRecipe fr) {
                if (!fr.outputs().isEmpty()) {
                    return FarmRecipeUtils.getItemFromIngredient(fr.outputs().get(0).ingredient(), fr.outputs().get(0).count());
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Nome exibido no hover e no popup de confirmação: se a receita tem output
     * de item, usa "Nome do Output + Tier em romano" (ex: "Wood Log I"); senão
     * cai para o {@code name} do datapack (ex: "Energy Generator: Blaze Rod").
     * O mesmo método é usado no popup para manter o nome consistente.
     */
    public static Component displayName(RecipeUnlock unlock) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var holder = level.getRecipeManager().byKey(unlock.recipeId()).orElse(null);
            if (holder != null && holder.value() instanceof IFarmRecipe fr) {
                if (!fr.outputs().isEmpty()) {
                    ItemStack out = FarmRecipeUtils.getItemFromIngredient(fr.outputs().get(0).ingredient(), fr.outputs().get(0).count());
                    return out.getHoverName().copy()
                            .append(" ")
                            .append(Component.literal(toRoman(fr.tier())));
                }
            }
        }
        String name = !unlock.name().isBlank() ? unlock.name() : unlock.recipeId().toString();
        return Component.literal(name);
    }

    public Component getDisplayName() {
        return displayName(unlock);
    }

    private static String toRoman(int n) {
        String[] romans = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII"};
        if (n >= 1 && n <= romans.length)
            return romans[n - 1];
        return String.valueOf(n);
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

        int fill = unlocked ? 0x3322AA44 : 0x33000000;
        if (!requirementsMet) {
            fill = 0x22000000;
        }
        guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), fill);

        int border = unlocked ? 0xFF55FF55 : 0xFF555555;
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

        ItemStack icon = icon();
        int itemX = getX() + (getWidth() - 16) / 2;
        int itemY = getY() + (getHeight() - 16) / 2;
        if (icon.isEmpty()) {
            guiGraphics.drawString(Minecraft.getInstance().font, "?", itemX + 5, itemY + 4, 0xFFFFFF);
        } else {
            guiGraphics.renderItem(icon, itemX, itemY);
        }

        if (unlocked) {
            guiGraphics.drawString(Minecraft.getInstance().font, "§a✔", getX() + getWidth() - 9, getY() + 2, 0xFFFFFFFF);
        } else if (!requirementsMet) {
            guiGraphics.drawString(Minecraft.getInstance().font, "§c§l?", getX() + getWidth() - 9, getY() + 2, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + getWidth() && mouseY >= getY() && mouseY <= getY() + getHeight();
    }
}