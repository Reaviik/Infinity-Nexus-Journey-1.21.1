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
 * Ação do player na GUI do manager sobre uma tecnologia/era (liberar ou comprar).
 * Enviado do cliente para o servidor.
 */
public record TechnologyActionPacket(BlockPos managerPos, String techId, Action action) implements CustomPacketPayload {

    public enum Action {
        UNLOCK,
        BUY
    }

    public static final Type<TechnologyActionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "technology_action"));
    public static final StreamCodec<ByteBuf, TechnologyActionPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            TechnologyActionPacket::managerPos,
            ByteBufCodecs.STRING_UTF8,
            TechnologyActionPacket::techId,
            ByteBufCodecs.VAR_INT.map(
                    i -> i >= 0 && i < Action.values().length ? Action.values()[i] : Action.UNLOCK,
                    Action::ordinal),
            TechnologyActionPacket::action,
            TechnologyActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(TechnologyActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null)
                return;
            var level = player.level();
            if (level == null)
                return;
            BlockEntity be = level.getBlockEntity(packet.managerPos());
            if (!(be instanceof FarmManagerBlockEntity manager))
                return;
            if (!PacketValidation.canAccessManager(context, manager))
                return;
            switch (packet.action()) {
                case UNLOCK -> manager.unlockTech(player, packet.techId());
                case BUY -> manager.buyTech(player, packet.techId());
            }
        });
    }
}
