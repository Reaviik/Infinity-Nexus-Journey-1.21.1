package com.Infinity.Nexus.Farm.screen.manager.utils;

import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class ResourceCounter {

    public int countPlayerItems(ItemStack cost) {
        int found = 0;
        if (Minecraft.getInstance().player == null)
            return 0;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, cost)) {
                found += stack.getCount();
            }
        }
        return found;
    }

    public int countPlayerResources(ItemStack resource) {
        if (resource == null || resource.isEmpty())
            return 0;
        String itemId = resource.getItemHolder().getRegisteredName();
        return PlayerFarmData.getClientItems().stream()
                .filter(e -> e.itemId().equals(itemId))
                .mapToInt(PlayerFarmData.ItemEntry::amount)
                .sum();
    }
}