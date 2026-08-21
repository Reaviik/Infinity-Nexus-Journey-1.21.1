package com.Infinity.Nexus.Farm.screen.warehouse;

import com.Infinity.Nexus.Core.screen.BaseAbstractContainerMenu;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FluidWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.WarehouseBlockEntity;
import com.Infinity.Nexus.Farm.networking.packet.WarehouseActionPacket;
import com.Infinity.Nexus.Farm.screen.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Menu do popup do warehouse (aberto ao clicar no bloco). Sem slots: a tela é
 * um diálogo com os botões limpar/coletar/armazenar e a lista de recursos da
 * data do player.
 */
public class WarehouseMenu extends BaseAbstractContainerMenu {

    private static final int SLOT_COUNT = 0;

    public final BaseFarmBlockEntity blockEntity;

    public WarehouseMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData));
    }

    private static BaseFarmBlockEntity resolveBlockEntity(Inventory playerInventory, FriendlyByteBuf extraData) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(extraData.readBlockPos());
        if (be instanceof WarehouseBlockEntity
                || be instanceof FluidWarehouseBlockEntity
                || be instanceof EnergyWarehouseBlockEntity) {
            return (BaseFarmBlockEntity) be;
        }
        playerInventory.player.closeContainer();
        return null;
    }

    public WarehouseMenu(int containerId, Inventory playerInventory, BaseFarmBlockEntity blockEntity) {
        super(ModMenuTypes.WAREHOUSE_MENU.get(), containerId, SLOT_COUNT);
        this.blockEntity = blockEntity;
    }

    public boolean isFluidWarehouse() {
        return blockEntity instanceof FluidWarehouseBlockEntity;
    }

    public boolean isEnergyWarehouse() {
        return blockEntity instanceof EnergyWarehouseBlockEntity;
    }

    public boolean isItemWarehouse() {
        return blockEntity instanceof WarehouseBlockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.getLevel() == null) {
            return false;
        }
        return player.distanceToSqr(blockEntity.getBlockPos().getCenter()) < 64.0;
    }

    public void sendAction(WarehouseActionPacket.Action action, String itemId) {
        PacketDistributor.sendToServer(new WarehouseActionPacket(
                blockEntity.getBlockPos(), action, itemId == null ? "" : itemId));
    }
}