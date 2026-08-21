package com.Infinity.Nexus.Farm.screen.manager;

import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.screen.BaseAbstractContainerMenu;
import com.Infinity.Nexus.Core.slots.InputSlot;
import com.Infinity.Nexus.Farm.block.ModBlocks;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.TurretInfo;
import com.Infinity.Nexus.Farm.networking.packet.FarmActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.ManagerAutoCollectPacket;
import com.Infinity.Nexus.Farm.networking.packet.ManagerUpgradePacket;
import com.Infinity.Nexus.Farm.networking.packet.RecipeUnlockActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.TechnologyActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.ToggleFarmStatusPacket;
import com.Infinity.Nexus.Farm.screen.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.PacketDistributor;

public class ManagerMenu extends BaseAbstractContainerMenu {

    private static final int SLOT_COUNT = 50;
    private static final int DATA_COUNT = 14;

    public final FarmManagerBlockEntity blockEntity;
    private final ContainerData data;

    public ManagerMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, extraData), new SimpleContainerData(DATA_COUNT), new RestrictedItemStackHandler(SLOT_COUNT));
    }

    /**
     * Resolve a BlockEntity do manager a partir da posição recebida no pacote de
     * abertura do menu. Se o bloco sumiu/descarregou entre o servidor e o cliente,
     * fecha o menu graciosamente (evita NPE no cliente).
     */
    private static FarmManagerBlockEntity resolveBlockEntity(Inventory playerInventory, FriendlyByteBuf extraData) {
        BlockEntity be = playerInventory.player.level().getBlockEntity(extraData.readBlockPos());
        if (be instanceof FarmManagerBlockEntity manager) {
            return manager;
        }
        playerInventory.player.closeContainer();
        return null;
    }

    public ManagerMenu(int containerId, Inventory playerInventory, FarmManagerBlockEntity blockEntity, ContainerData data, RestrictedItemStackHandler itemHandler) {
        super(ModMenuTypes.FARM_MANAGER_MENU.get(), containerId, SLOT_COUNT);

        this.blockEntity = blockEntity;
        this.data = data;

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);

        int startX = 326;
        int startY = 21;
        int spacing = 18;

        int slot = 0;

        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 10; col++) {
                addSlot(new InputSlot(itemHandler, slot++, startX + col * spacing, startY + row * spacing));
            }
        }

        addDataSlots(data);
    }
    protected void addPlayerInventory(Inventory playerInventory) {
        for(int i = 0; i < 3; ++i) {
            for(int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 176 + l * 18, 204 + i * 18));
            }
        }

    }

    protected void addPlayerHotbar(Inventory playerInventory) {
        for(int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 176 + i * 18, 258));
        }

    }

    public boolean isCrafting() {
        return data.get(0) > 0;
    }

    public int getScaledProgress() {
        int progress = data.get(0);
        int maxProgress = data.get(1);

        if (maxProgress <= 0) {
            return 0;
        }

        return progress * 62 / maxProgress;
    }

    public FarmManagerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public IEnergyStorage getEnergyStorage() {
        return blockEntity.getEnergyStorage();
    }

    public int getEnergyStored() {
        return data.get(7);
    }

    public int getMaxEnergyStored() {
        return data.get(8);
    }

    public int getProgress() {
        return data.get(0);
    }

    public int getMaxProgress() {
        return data.get(1);
    }

    public int getManagerTier() {
        return data.get(9);
    }

    public int getManagerTotalProcesses() {
        return data.get(10);
    }

    public int[] getDisplayInfo() {
        return new int[]{data.get(5), data.get(8), data.get(9), data.get(4), data.get(7), data.get(10)};
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.getLevel() == null)
            return false;
        return stillValid(ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos()), player, ModBlocks.FARM_MANAGER.get());
    }

    public int getActiveFarms() {
        return data.get(6);
    }

    public boolean isAutoCollectEnabled() {
        return data.get(13) > 0;
    }

    public void toggleFarmStatus(FarmInfo farm) {
        var managerPos = blockEntity.getBlockPos();
        var farmPos = farm.getPosition();
        var packet = new ToggleFarmStatusPacket(managerPos, farmPos);
        PacketDistributor.sendToServer(packet);
    }

    public void toggleTurretStatus(TurretInfo turret) {
        var managerPos = blockEntity.getBlockPos();
        var turretPos = turret.getPosition();
        var packet = new ToggleFarmStatusPacket(managerPos, turretPos);
        PacketDistributor.sendToServer(packet);
    }

    public void collectFarm(FarmInfo farm) {
        var packet = new FarmActionPacket(blockEntity.getBlockPos(), farm.getPosition(), FarmActionPacket.Action.COLLECT);
        PacketDistributor.sendToServer(packet);
    }

    public void upgradeFarmTier(FarmInfo farm) {
        var packet = new FarmActionPacket(blockEntity.getBlockPos(), farm.getPosition(), FarmActionPacket.Action.UPGRADE);
        PacketDistributor.sendToServer(packet);
    }

    public void downgradeFarmTier(FarmInfo farm) {
        var packet = new FarmActionPacket(blockEntity.getBlockPos(), farm.getPosition(), FarmActionPacket.Action.DOWNGRADE);
        PacketDistributor.sendToServer(packet);
    }

    public void toggleAutoCollect() {
        var packet = new ManagerAutoCollectPacket(blockEntity.getBlockPos());
        PacketDistributor.sendToServer(packet);
    }

    public void sendTechAction(String techId, TechnologyActionPacket.Action action) {
        var packet = new TechnologyActionPacket(blockEntity.getBlockPos(), techId, action);
        PacketDistributor.sendToServer(packet);
    }

    public void sendRecipeAction(String recipeId) {
        var packet = new RecipeUnlockActionPacket(blockEntity.getBlockPos(), recipeId);
        PacketDistributor.sendToServer(packet);
    }

    public void upgradeManagerTier() {
        var packet = new ManagerUpgradePacket(blockEntity.getBlockPos());
        PacketDistributor.sendToServer(packet);
    }
}
