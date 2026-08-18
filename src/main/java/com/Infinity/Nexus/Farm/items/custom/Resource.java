package com.Infinity.Nexus.Farm.items.custom;

import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

public class Resource extends Item {
    public Resource(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null) {
            if (player instanceof ServerPlayer serverplayer) {
                if (serverplayer.isShiftKeyDown()) {
                    ItemStack stack = context.getItemInHand();
                    if (stack.getItem() instanceof Resource) {
                        consumeCoin(serverplayer, stack);
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        return super.useOn(context);
    }

    private void consumeCoin(ServerPlayer player, ItemStack stack) {
        int count = stack.getCount();
        if (count <= 0)
            return;

        String name = stack.getHoverName().getString();

        player.sendSystemMessage(Component.translatable("message.farm.coin_not_accepted", count, name));
    }
}