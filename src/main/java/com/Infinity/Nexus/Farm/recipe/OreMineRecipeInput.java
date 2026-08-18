package com.Infinity.Nexus.Farm.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

public record OreMineRecipeInput(int tierLevel, ItemStack mainInput) implements RecipeInput {

    @Override
    public ItemStack getItem(int index) {
        if (index == 0) {
            return mainInput;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public int size() {
        return 1;
    }

    public int getTierLevel() {
        return tierLevel;
    }
}