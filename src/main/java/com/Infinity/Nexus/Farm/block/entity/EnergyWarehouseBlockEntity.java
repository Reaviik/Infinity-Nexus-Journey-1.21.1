package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Energy Warehouse (Bateria) - o banco de ENERGIA da base.
 * <p>
 * Armazena energia (FE) no seu storage virtual ({@link #storedEnergy}).
 * O manager encaminha energia excedente para cá e as farms consomem deste
 * banco primeiro (via SourceEnergyHandler), depois da energia do manager.
 * <p>
 * Semelhante ao FluidWarehouse mas para energia.
 */
public class EnergyWarehouseBlockEntity extends BaseFarmBlockEntity implements IEnergyStorage {

    protected long storedEnergy = 0;

    public EnergyWarehouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_WAREHOUSE_BE.get(), pos, state);
        this.farmType = "Energy Warehouse";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.ENERGY_WAREHOUSE_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceItemCapacity = definition.itemCapacity();
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        return new ArrayList<>();
    }

    @Override
    public int getEnergyPerOperation() {
        return 0;
    }

    @Override
    public double getProductionRate() {
        return 0.0;
    }

    @Override
    public boolean canProcess(net.neoforged.neoforge.items.IItemHandler managerInventory,
                              net.neoforged.neoforge.energy.IEnergyStorage managerEnergy,
                              net.neoforged.neoforge.fluids.capability.IFluidHandler managerFluids) {
        return false;
    }

    @Override
    public FarmInfo getFarmInfo() {
        return new FarmInfo(
                this.farmType,
                this.getProductionRate(),
                this.status,
                this.getEnergyPerOperation(),
                this.worldPosition,
                this.itemList,
                this.resourceItemCapacity,
                this.fluidList,
                this.resourceFluidCapacity,
                this.tier,
                this.totalProcesses,
                this.lastGen
        );
    }

    // ==================== IEnergyStorage (STORAGE VIRTUAL) ====================

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        long space = getEffectiveEnergyCapacity() - storedEnergy;
        if (space <= 0) {
            return 0;
        }
        int toReceive = (int) Math.min(maxReceive, space);
        if (!simulate && toReceive > 0) {
            storedEnergy += toReceive;
            markDirtyAndSync();
        }
        return toReceive;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || storedEnergy <= 0) {
            return 0;
        }
        int toExtract = (int) Math.min(maxExtract, storedEnergy);
        if (!simulate && toExtract > 0) {
            storedEnergy -= toExtract;
            markDirtyAndSync();
        }
        return toExtract;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(storedEnergy, Integer.MAX_VALUE);
    }

    @Override
    public int getMaxEnergyStored() {
        return getEffectiveEnergyCapacity();
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    /**
     * Capacidade efetiva de energia baseada no tier e config.
     * A capacidade base vem do farm_type (energyCapacity) e escala com o tier.
     */
    public int getEffectiveEnergyCapacity() {
        // Base capacity from farm_type definition
        int base = resourceItemCapacity > 0 ? resourceItemCapacity : resourceFluidCapacity;
        // For energy warehouse, we use itemCapacity as energy capacity in farm_type
        if (base == 0) {
            base = 100000; // fallback
        }
        // Scale with tier: tier 1 = base, tier 2 = 2x, tier 3 = 5x, etc.
        return base * tier;
    }

    /**
     * Obtém a energia atualmente armazenada.
     */
    public long getStoredEnergy() {
        return storedEnergy;
    }

    /**
     * Define a energia armazenada (usado para save/load).
     */
    public void setStoredEnergy(long energy) {
        this.storedEnergy = Math.max(0, Math.min(energy, getEffectiveEnergyCapacity()));
    }

    /**
     * Deposita energia do storage virtual de uma farm produtora (ex.: Energy Generator)
     * para este Energy Warehouse.
     *
     * @return true se pelo menos alguma energia foi depositada
     */
    public boolean depositEnergyFrom(BaseFarmBlockEntity source) {
        if (source == null) {
            return false;
        }
        // Energy generators don't have virtual energy storage - they output directly to manager
        // This method is for future compatibility if other energy-producing farms are added
        return false;
    }

    /**
     * Limpa o armazém de energia (zera tudo).
     *
     * @return quantidade de FE descartada
     */
    public long clearEnergy() {
        long cleared = storedEnergy;
        if (cleared > 0) {
            storedEnergy = 0;
            markDirtyAndSync();
        }
        return cleared;
    }

    @Override
    public void saveAdditional(net.minecraft.nbt.CompoundTag pTag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(pTag, registries);
        pTag.putLong("energy_warehouse.stored", storedEnergy);
    }

    @Override
    public void loadAdditional(net.minecraft.nbt.CompoundTag pTag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(pTag, registries);
        if (pTag.contains("energy_warehouse.stored")) {
            storedEnergy = pTag.getLong("energy_warehouse.stored");
        }
    }

    private void markDirtyAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}