package com.Infinity.Nexus.Farm.utils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ModUtils {

    public static Item getItemFromId(String id) {
        if (id == null || id.isEmpty()) return null;
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) return null;
        return BuiltInRegistries.ITEM.get(location);
    }


    public boolean isItemInTag(ItemStack stack, String tagId) {
        if (stack.isEmpty() || tagId == null || tagId.isEmpty()) return false;

        ResourceLocation tagLocation = ResourceLocation.tryParse(tagId);
        if (tagLocation == null) return false;

        var tag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.key(),
                tagLocation
        );

        return stack.getItem().builtInRegistryHolder().is(tag);
    }
}
