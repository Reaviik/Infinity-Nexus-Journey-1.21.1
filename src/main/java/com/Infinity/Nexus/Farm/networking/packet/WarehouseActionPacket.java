package com.Infinity.Nexus.Farm.networking.packet;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FluidWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.WarehouseBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Ações do popup do warehouse (menu aberto ao clicar no bloco):
 * limpar (drop/descarta), coletar (itens core → data / fluido → baldes) e
 * armazenar (recurso da data → warehouse).
 * Enviado do cliente para o servidor.
 */
public record WarehouseActionPacket(BlockPos warehousePos, Action action, String itemId) implements CustomPacketPayload {

    public enum Action {
        CLEAR,
        COLLECT,
        STORE,
        LOCK
    }

    public static final Type<WarehouseActionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "warehouse_action"));
    public static final StreamCodec<ByteBuf, WarehouseActionPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            WarehouseActionPacket::warehousePos,
            ByteBufCodecs.VAR_INT.map(
                    i -> i >= 0 && i < WarehouseActionPacket.Action.values().length
                            ? WarehouseActionPacket.Action.values()[i]
                            : WarehouseActionPacket.Action.CLEAR,
                    WarehouseActionPacket.Action::ordinal),
            WarehouseActionPacket::action,
            ByteBufCodecs.STRING_UTF8,
            WarehouseActionPacket::itemId,
            WarehouseActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(WarehouseActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level == null) return;
            if (!(context.player() instanceof ServerPlayer serverPlayer)) return;

            BlockEntity be = level.getBlockEntity(packet.warehousePos());
            if (!(be instanceof BaseFarmBlockEntity warehouse)) return;
            if (warehouse.getOwnerUuid() != null && !warehouse.getOwnerUuid().equals(serverPlayer.getUUID())) {
                return;
            }
            if (warehouse.getBlockPos().distSqr(serverPlayer.blockPosition()) > 64.0 * 64.0) {
                return;
            }

            switch (packet.action()) {
                case CLEAR -> clear(serverPlayer, be, warehouse);
                case COLLECT -> collect(serverPlayer, be, warehouse, packet.itemId());
                case STORE -> store(serverPlayer, be, warehouse, packet.itemId());
                case LOCK -> toggleLock(serverPlayer, warehouse);
            }
        });
    }

    private static void clear(ServerPlayer player, BlockEntity be, BaseFarmBlockEntity warehouse) {
        if (be instanceof WarehouseBlockEntity itemWarehouse) {
            int dropped = itemWarehouse.clearWarehouse();
            if (dropped > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_cleared"));
            }
        } else if (be instanceof FluidWarehouseBlockEntity fluidWarehouse) {
            int cleared = fluidWarehouse.clearFluids();
            if (cleared > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_cleared"));
            }
        } else if (be instanceof EnergyWarehouseBlockEntity energyWarehouse) {
            long cleared = energyWarehouse.clearEnergy();
            if (cleared > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_cleared"));
            }
        }
    }

    private static void collect(ServerPlayer player, BlockEntity be, BaseFarmBlockEntity warehouse, String itemId) {
        if (be instanceof WarehouseBlockEntity itemWarehouse) {
            int collected;
            if (itemId != null && !itemId.isEmpty()) {
                collected = itemWarehouse.collectItemToPlayer(player, itemId);
            } else {
                collected = itemWarehouse.collectCoreItemsToPlayer(player);
            }
            if (collected > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_collected", collected));
            } else {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_collect_empty"));
            }
        } else if (be instanceof FluidWarehouseBlockEntity fluidWarehouse) {
            int collected = fluidWarehouse.collectFluidToBuckets(player);
            if (collected > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_collected", collected + "mB"));
            } else {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_collect_empty"));
            }
        }
    }

    private static void store(ServerPlayer player, BlockEntity be, BaseFarmBlockEntity warehouse, String itemId) {
        if (be instanceof WarehouseBlockEntity itemWarehouse) {
            int stored = itemWarehouse.storeFromPlayerData(player, itemId);
            if (stored > 0) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_stored", stored));
            } else if (itemWarehouse.isLockedItemReserved(itemId)) {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_item_reserved"));
            } else {
                player.sendSystemMessage(Component.translatable("message.farm.warehouse_store_empty"));
            }
        } else {
            player.sendSystemMessage(Component.translatable("message.farm.warehouse_store_fluid_unavailable"));
        }
    }

    private static void toggleLock(ServerPlayer player, BaseFarmBlockEntity warehouse) {
        boolean nowLocked = !warehouse.isLocked();
        warehouse.setLocked(nowLocked);
        player.sendSystemMessage(Component.translatable(nowLocked
                ? "message.farm.warehouse_locked"
                : "message.farm.warehouse_unlocked"));
    }
}