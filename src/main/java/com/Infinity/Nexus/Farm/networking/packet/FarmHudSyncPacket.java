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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pacote enviado do servidor para o cliente com a lista de itens (id + quantidade)
 * que devem ser renderizados na overlay do HUD, além do progresso das tecnologias
 * (liberadas/compradas e contador de compras) do player.
 */
public record FarmHudSyncPacket(List<ItemEntry> items, Set<String> unlockedTechs, Set<String> boughtTechs,
                                Map<String, Integer> boughtCounts, Set<String> unlockedRecipes,
                                int eraIndex, List<ItemEntry> eraResources) implements CustomPacketPayload {

    public static final Type<FarmHudSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "farm_hud_sync"));

    private static final StreamCodec<ByteBuf, ItemEntry> ENTRY_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            ItemEntry::itemId,
            ByteBufCodecs.VAR_INT,
            ItemEntry::amount,
            ItemEntry::new
    );

    public static final StreamCodec<ByteBuf, FarmHudSyncPacket> CODEC =
            new StreamCodec<>() {
                @Override
                public FarmHudSyncPacket decode(ByteBuf buf) {
                    List<ItemEntry> items = readItemEntries(buf);
                    Set<String> unlockedTechs = readStringSet(buf);
                    Set<String> boughtTechs = readStringSet(buf);
                    Map<String, Integer> boughtCounts = readCounts(buf);
                    Set<String> unlockedRecipes = readStringSet(buf);
                    int eraIndex = ByteBufCodecs.VAR_INT.decode(buf);
                    List<ItemEntry> eraResources = readItemEntries(buf);
                    return new FarmHudSyncPacket(items, unlockedTechs, boughtTechs, boughtCounts, unlockedRecipes, eraIndex, eraResources);
                }

                @Override
                public void encode(ByteBuf buf, FarmHudSyncPacket packet) {
                    writeItemEntries(buf, packet.items());
                    writeStringSet(buf, packet.unlockedTechs());
                    writeStringSet(buf, packet.boughtTechs());
                    writeCounts(buf, packet.boughtCounts());
                    writeStringSet(buf, packet.unlockedRecipes());
                    ByteBufCodecs.VAR_INT.encode(buf, packet.eraIndex());
                    writeItemEntries(buf, packet.eraResources());
                }
            };

    private static List<ItemEntry> readItemEntries(ByteBuf buf) {
        int size = buf.readInt();
        List<ItemEntry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(ENTRY_CODEC.decode(buf));
        }
        return list;
    }

    private static void writeItemEntries(ByteBuf buf, List<ItemEntry> entries) {
        buf.writeInt(entries.size());
        for (ItemEntry entry : entries) {
            ENTRY_CODEC.encode(buf, entry);
        }
    }

    private static Set<String> readStringSet(ByteBuf buf) {
        int size = buf.readInt();
        Set<String> set = new HashSet<>(size);
        for (int i = 0; i < size; i++) {
            set.add(ByteBufCodecs.STRING_UTF8.decode(buf));
        }
        return set;
    }

    private static void writeStringSet(ByteBuf buf, Set<String> set) {
        buf.writeInt(set.size());
        for (String value : set) {
            ByteBufCodecs.STRING_UTF8.encode(buf, value);
        }
    }

    private static Map<String, Integer> readCounts(ByteBuf buf) {
        int size = buf.readInt();
        Map<String, Integer> counts = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            counts.put(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf));
        }
        return counts;
    }

    private static void writeCounts(ByteBuf buf, Map<String, Integer> counts) {
        buf.writeInt(counts.size());
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            ByteBufCodecs.STRING_UTF8.encode(buf, entry.getKey());
            ByteBufCodecs.VAR_INT.encode(buf, entry.getValue());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(FarmHudSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            boolean techsChanged = !PlayerFarmData.getClientUnlockedTechs().equals(packet.unlockedTechs());
            boolean boughtChanged = !PlayerFarmData.getClientBoughtTechs().equals(packet.boughtTechs())
                    || !PlayerFarmData.getClientBoughtCounts().equals(packet.boughtCounts());
            boolean recipesChanged = !PlayerFarmData.getClientUnlockedRecipes().equals(packet.unlockedRecipes());

            PlayerFarmData.setClientItems(packet.items());
            PlayerFarmData.setClientUnlockedTechs(packet.unlockedTechs());
            PlayerFarmData.setClientBoughtTechs(packet.boughtTechs());
            PlayerFarmData.setClientBoughtCounts(packet.boughtCounts());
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