package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.networking.PacketValidation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Ação do player na GUI do manager para liberar uma receita de farm.
 * Enviado do cliente para o servidor.
 */
public record RecipeUnlockActionPacket(BlockPos managerPos, String recipeId) implements CustomPacketPayload {

    public static final Type<RecipeUnlockActionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "recipe_unlock_action"));

    public static final StreamCodec<ByteBuf, RecipeUnlockActionPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            RecipeUnlockActionPacket::managerPos,
            ByteBufCodecs.STRING_UTF8,
            RecipeUnlockActionPacket::recipeId,
            RecipeUnlockActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(RecipeUnlockActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null)
                return;
            var level = player.level();
            if (level == null)
                return;
            BlockEntity be = level.getBlockEntity(packet.managerPos());
            if (be instanceof FarmManagerBlockEntity manager) {
                if (PacketValidation.canAccessManager(context, manager)) {
                    manager.unlockRecipe(player, packet.recipeId());
                }
            }
        });
    }
}
