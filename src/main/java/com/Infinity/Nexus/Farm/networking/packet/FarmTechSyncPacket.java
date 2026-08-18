package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.technology.Era;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Pacote enviado do servidor para o cliente com as tecnologias e eras do
 * datapack ({@code data/<namespace>/technology/<id>.json} e
 * {@code data/<namespace>/era/<id>.json}). O cliente usa para renderizar as
 * eras e tecnologias na GUI do manager. É enviado no login do player e após
 * /reload.
 */
public record FarmTechSyncPacket(List<Technology> technologies, List<Era> eras) implements CustomPacketPayload {

    public static final Type<FarmTechSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "farm_tech_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FarmTechSyncPacket> CODEC = StreamCodec.composite(
            Technology.STREAM_CODEC.apply(ByteBufCodecs.list()),
            FarmTechSyncPacket::technologies,
            Era.STREAM_CODEC.apply(ByteBufCodecs.list()),
            FarmTechSyncPacket::eras,
            FarmTechSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FarmTechSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            TechnologyRegistry.setTechnologies(packet.technologies());
            EraRegistry.setEras(packet.eras());
        });
    }
}