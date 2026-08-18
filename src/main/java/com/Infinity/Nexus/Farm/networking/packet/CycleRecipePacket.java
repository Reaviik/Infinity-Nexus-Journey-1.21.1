package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.networking.PacketValidation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CycleRecipePacket(BlockPos farmPos, int direction) implements CustomPacketPayload {

    public static final Type<CycleRecipePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "cycle_recipe"));
    public static final StreamCodec<ByteBuf, CycleRecipePacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            CycleRecipePacket::farmPos,
            ByteBufCodecs.INT,
            CycleRecipePacket::direction,
            CycleRecipePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(CycleRecipePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level == null) return;

            BlockEntity be = level.getBlockEntity(packet.farmPos());
            if (be instanceof BaseFarmBlockEntity farm) {
                if (!PacketValidation.canAccessFarm(context, farm)) return;
                int direction = Math.max(-1, Math.min(1, packet.direction()));
                farm.cycleRecipe(direction, context.player());
            }
        });
    }
}