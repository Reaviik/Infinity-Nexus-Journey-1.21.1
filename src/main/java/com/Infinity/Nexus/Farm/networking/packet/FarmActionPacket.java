package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.networking.PacketValidation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FarmActionPacket(BlockPos managerPos, BlockPos farmPos, Action action) implements CustomPacketPayload {

    public enum Action {
        COLLECT,
        UPGRADE,
        DOWNGRADE
    }

    public static final Type<FarmActionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "farm_action"));
    public static final StreamCodec<ByteBuf, FarmActionPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            FarmActionPacket::managerPos,
            BlockPos.STREAM_CODEC,
            FarmActionPacket::farmPos,
            ByteBufCodecs.VAR_INT.map(
                    i -> i >= 0 && i < FarmActionPacket.Action.values().length
                            ? FarmActionPacket.Action.values()[i]
                            : FarmActionPacket.Action.COLLECT,
                    FarmActionPacket.Action::ordinal),
            FarmActionPacket::action,
            FarmActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(FarmActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level == null) return;

            BlockEntity managerBe = level.getBlockEntity(packet.managerPos());
            if (!(managerBe instanceof FarmManagerBlockEntity manager)) return;

            if (!PacketValidation.canAccessManager(context, manager)) return;
            if (!manager.isFarmConnected(packet.farmPos())) return;

            BlockEntity farmBe = level.getBlockEntity(packet.farmPos());
            if (!(farmBe instanceof BaseFarmBlockEntity farm)) return;

            switch (packet.action()) {
                case COLLECT -> {
                    if (context.player() instanceof ServerPlayer serverPlayer
                            && PlayerFarmData.isTechUnlocked(serverPlayer, FarmManagerBlockEntity.TECH_COLLECT)) {
                        manager.collectFarm(packet.farmPos(), serverPlayer);
                    }
                }
                case UPGRADE -> manager.upgradeFarmTier(packet.farmPos());
                case DOWNGRADE -> manager.downgradeFarmTier(packet.farmPos());
            }
        });
    }
}
