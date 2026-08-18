package com.Infinity.Nexus.Farm.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Mapeamento unificado tier → pickaxe para o JEI (info de tier e catalisador).
 * tier 1 = madeira, 2 = pedra, 3 = ferro, 4 = ouro, 5 = diamante, 6 = netherita.
 */
public final class TierIcon {

    private TierIcon() {
    }

    public static ItemStack get(int tier) {
        return switch (tier) {
            case 2 -> new ItemStack(Items.STONE_PICKAXE);
            case 3 -> new ItemStack(Items.IRON_PICKAXE);
            case 4 -> new ItemStack(Items.GOLDEN_PICKAXE);
            case 5 -> new ItemStack(Items.DIAMOND_PICKAXE);
            case 6 -> new ItemStack(Items.NETHERITE_PICKAXE);
            default -> new ItemStack(Items.WOODEN_PICKAXE);
        };
    }
}