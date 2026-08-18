package com.Infinity.Nexus.Farm.utils;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Whitelist de "recursos core" (os recursos comentados no ModItems) via tag de
 * datapack {@code infinity_nexus_farm:core_resources}. Usado para filtrar o que
 * aparece na overlay HUD e o que o botão "Coletar" do warehouse move para a
 * data do player.
 */
public final class FarmCoreResources {

    public static final TagKey<Item> CORE_TAG = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "core_resources"));

    private FarmCoreResources() {
    }

    public static boolean isCoreItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(CORE_TAG);
    }

    public static boolean isCoreItemId(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null) {
            return false;
        }
        return BuiltInRegistries.ITEM.get(id) != null
                && BuiltInRegistries.ITEM.getHolder(id).map(h -> h.is(CORE_TAG)).orElse(false);
    }
}