package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.networking.PacketValidation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Liga/desliga a autocoleta do manager (tech auto_collect + botão on/off na GUI).
 * Enviado do cliente para o servidor.
 */
public record ManagerAutoCollectPacket(BlockPos managerPos) implements CustomPacketPayload {

    public static final Type<ManagerAutoCollectPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "manager_auto_collect"));
    public static final StreamCodec<ByteBuf, ManagerAutoCollectPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            ManagerAutoCollectPacket::managerPos,
            ManagerAutoCollectPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(ManagerAutoCollectPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level == null) return;

            BlockEntity be = level.getBlockEntity(packet.managerPos());
            if (!(be instanceof FarmManagerBlockEntity manager)) return;
            if (!PacketValidation.canAccessManager(context, manager)) return;
            manager.toggleAutoCollect();
        });
    }
}
