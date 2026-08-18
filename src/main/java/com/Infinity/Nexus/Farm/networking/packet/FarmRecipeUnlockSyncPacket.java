package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Pacote enviado do servidor para o cliente com as receitas desbloqueáveis do
 * datapack ({@code data/<namespace>/recipe_unlock/<name>.json}). É enviado no
 * login do player e após /reload.
 */
public record FarmRecipeUnlockSyncPacket(List<RecipeUnlock> unlocks) implements CustomPacketPayload {

    public static final Type<FarmRecipeUnlockSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "farm_recipe_unlock_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FarmRecipeUnlockSyncPacket> CODEC = StreamCodec.composite(
            RecipeUnlock.STREAM_CODEC.apply(ByteBufCodecs.list()),
            FarmRecipeUnlockSyncPacket::unlocks,
            FarmRecipeUnlockSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FarmRecipeUnlockSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> RecipeUnlockRegistry.setUnlocks(packet.unlocks(), null));
    }
}