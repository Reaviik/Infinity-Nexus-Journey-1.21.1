package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.TurretBlockEntity;
import com.Infinity.Nexus.Farm.networking.PacketValidation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ToggleFarmStatusPacket(BlockPos managerPos, BlockPos farmPos) implements CustomPacketPayload {

    public static final Type<ToggleFarmStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "toggle_farm_status"));
    public static final StreamCodec<ByteBuf, ToggleFarmStatusPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            ToggleFarmStatusPacket::managerPos,
            BlockPos.STREAM_CODEC,
            ToggleFarmStatusPacket::farmPos,
            ToggleFarmStatusPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(ToggleFarmStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level == null) return;

            BlockEntity be = level.getBlockEntity(packet.managerPos());
            if (!(be instanceof FarmManagerBlockEntity manager)) return;

            if (!PacketValidation.canAccessManager(context, manager)) return;

            BlockEntity machine = level.getBlockEntity(packet.farmPos());
            if (machine instanceof BaseFarmBlockEntity) {
                if (!manager.isFarmConnected(packet.farmPos())) return;
                manager.toggleFarmStatus(packet.farmPos());
            } else if (machine instanceof TurretBlockEntity) {
                if (!manager.isTurretConnected(packet.farmPos())) return;
                manager.toggleTurretStatus(packet.farmPos());
            }
        });
    }
}
