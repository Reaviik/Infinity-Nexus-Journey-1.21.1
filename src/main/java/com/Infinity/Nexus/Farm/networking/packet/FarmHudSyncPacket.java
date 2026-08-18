package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.client.PlayerFarmData.ItemEntry;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pacote enviado do servidor para o cliente com a lista de itens (id + quantidade)
 * que devem ser renderizados na overlay do HUD, além do progresso das tecnologias
 * (liberadas/compradas) do player.
 */
public record FarmHudSyncPacket(List<ItemEntry> items, Set<String> unlockedTechs, Set<String> boughtTechs, Set<String> unlockedRecipes,
                                int eraIndex, List<ItemEntry> eraResources) implements CustomPacketPayload {

    public static final Type<FarmHudSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "farm_hud_sync"));

    private static final StreamCodec<ByteBuf, ItemEntry> ENTRY_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            ItemEntry::itemId,
            ByteBufCodecs.VAR_INT,
            ItemEntry::amount,
            ItemEntry::new
    );

    public static final StreamCodec<ByteBuf, FarmHudSyncPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ENTRY_CODEC),
            FarmHudSyncPacket::items,
            ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8),
            FarmHudSyncPacket::unlockedTechs,
            ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8),
            FarmHudSyncPacket::boughtTechs,
            ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8),
            FarmHudSyncPacket::unlockedRecipes,
            ByteBufCodecs.VAR_INT,
            FarmHudSyncPacket::eraIndex,
            ByteBufCodecs.collection(ArrayList::new, ENTRY_CODEC),
            FarmHudSyncPacket::eraResources,
            FarmHudSyncPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FarmHudSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            boolean techsChanged = !PlayerFarmData.getClientUnlockedTechs().equals(packet.unlockedTechs());
            boolean boughtChanged = !PlayerFarmData.getClientBoughtTechs().equals(packet.boughtTechs());
            boolean recipesChanged = !PlayerFarmData.getClientUnlockedRecipes().equals(packet.unlockedRecipes());

            PlayerFarmData.setClientItems(packet.items());
            PlayerFarmData.setClientUnlockedTechs(packet.unlockedTechs());
            PlayerFarmData.setClientBoughtTechs(packet.boughtTechs());
            PlayerFarmData.setClientUnlockedRecipes(packet.unlockedRecipes());
            PlayerFarmData.setClientEraIndex(packet.eraIndex());
            PlayerFarmData.setClientEraResources(packet.eraResources());

            // Desbloqueio/compra de tech ou receita: reconstrói a GUI do manager na
            // hora para refletir as cores/ícones, sem precisar reabrir a GUI.
            if ((techsChanged || boughtChanged || recipesChanged)
                    && Minecraft.getInstance().screen instanceof ManagerScreen managerScreen) {
                managerScreen.rebuild();
            }
        });
    }
}