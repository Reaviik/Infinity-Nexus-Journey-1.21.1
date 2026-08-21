package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Fluid Warehouse - o banco de LÍQUIDOS da base (storage especializado).
 * <p>
 * Ao contrário do item Warehouse (itens), este armazém guarda FLUIDOS no seu
 * storage virtual ({@link #fluidList}). O manager encaminha a produção de
 * fluidos das farms (ex.: lava do Lava Generator) para cá e as farms com input
 * de fluido (ex.: Copper Golem Press) consomem deste banco primeiro, depois do
 * tanque do manager.
 * <p>
 * Variantes futuras seguem o mesmo padrão: Vapor Warehouse, Mana Warehouse
 * (quando houver geração de mana).
 */
public class FluidWarehouseBlockEntity extends BaseFarmBlockEntity implements IFluidHandler {

    /**
     * Fluido "preso" pelo lock ({@code setLocked(true)}). Guarda APENAS o tipo
     * (amount 0): enquanto travado, só este fluido entra/sai — mesmo depois que
     * o armazém esvaziar, a GUI continua exibindo-o com quantidade 0.
     */
    protected FluidStack lockedFluid = FluidStack.EMPTY;

    public FluidWarehouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_WAREHOUSE_BE.get(), pos, state);
        this.farmType = "Fluid Warehouse";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.FLUID_WAREHOUSE_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    public FluidStack getLockedFluid() {
        return lockedFluid;
    }

    /**
     * Lista de fluidos para exibição na GUI: os fluidos armazenados + o fluido
     * travado com quantidade 0 quando o armazém estiver vazio e travado.
     */
    public List<FluidStack> getDisplayFluids() {
        List<FluidStack> result = new ArrayList<>();
        for (FluidStack stack : fluidList) {
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }
        if (result.isEmpty() && locked && !lockedFluid.isEmpty()) {
            result.add(lockedFluid.copyWithAmount(0));
        }
        return result;
    }

    @Override
    public void setLocked(boolean locked) {
        super.setLocked(locked);
        if (locked) {
            if (lockedFluid.isEmpty()) {
                for (FluidStack stack : fluidList) {
                    if (!stack.isEmpty()) {
                        lockedFluid = stack.copyWithAmount(0);
                        break;
                    }
                }
            }
        } else {
            lockedFluid = FluidStack.EMPTY;
        }
    }

    /**
     * Travado: só aceita o fluido preso ({@link #lockedFluid}), mesmo com o
     * armazém vazio. Sem fluido preso, cai no comportamento da base (só o tipo
     * já armazenado).
     */
    @Override
    protected boolean acceptsLockedFluid(FluidStack resource) {
        if (resource == null || resource.isEmpty()) {
            return false;
        }
        if (!lockedFluid.isEmpty()) {
            return resource.getFluid() == lockedFluid.getFluid();
        }
        return super.acceptsLockedFluid(resource);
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
    public boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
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

    // ==================== IFluidHandler (STORAGE VIRTUAL) ====================

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        for (FluidStack stack : fluidList) {
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return getEffectiveFluidCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack != null && !stack.isEmpty();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        int total = getTotalFluidAmount();
        int space = getEffectiveFluidCapacity() - total;
        if (space <= 0) {
            return 0;
        }
        if (locked && !acceptsLockedFluid(resource)) {
            return 0;
        }

        FluidStack existing = null;
        for (FluidStack stack : fluidList) {
            if (stack.getFluid() == resource.getFluid()) {
                existing = stack;
                break;
            }
        }
        if (existing == null && fluidList.size() >= maxStorageTypes) {
            return 0;
        }

        int toFill = Math.min(space, resource.getAmount());
        if (action.execute() && toFill > 0) {
            if (existing != null) {
                existing.setAmount(existing.getAmount() + toFill);
            } else {
                fluidList.add(resource.copyWithAmount(toFill));
            }
            markDirtyAndSync();
        }
        return toFill;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < fluidList.size(); i++) {
            FluidStack stack = fluidList.get(i);
            if (stack.getFluid() != resource.getFluid()) {
                continue;
            }
            int toDrain = Math.min(resource.getAmount(), stack.getAmount());
            FluidStack out = stack.copyWithAmount(toDrain);
            if (action.execute() && toDrain > 0) {
                stack.setAmount(stack.getAmount() - toDrain);
                if (stack.getAmount() <= 0) {
                    fluidList.remove(i);
                }
                markDirtyAndSync();
            }
            return out;
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < fluidList.size(); i++) {
            FluidStack stack = fluidList.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            int toDrain = Math.min(maxDrain, stack.getAmount());
            FluidStack out = stack.copyWithAmount(toDrain);
            if (action.execute() && toDrain > 0) {
                stack.setAmount(stack.getAmount() - toDrain);
                if (stack.getAmount() <= 0) {
                    fluidList.remove(i);
                }
                markDirtyAndSync();
            }
            return out;
        }
        return FluidStack.EMPTY;
    }

    /**
     * Move fluidos do storage virtual de {@code source} (uma farm produtora de
     * fluidos) para este armazém, respeitando capacidade e limite de tipos.
     * Só aceita depósito enquanto o armazém estiver ativo ({@link #getStatus()}).
     *
     * @return true se pelo menos um fluido foi depositado
     */
    public boolean depositFluidFrom(BaseFarmBlockEntity source) {
        if (source == null || !status) {
            return false;
        }
        boolean moved = false;
        List<FluidStack> fluids = source.getFluidList();
        for (int i = fluids.size() - 1; i >= 0; i--) {
            FluidStack stack = fluids.get(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (fill(stack, FluidAction.EXECUTE) == stack.getAmount()) {
                fluids.remove(i);
                moved = true;
            }
        }
        if (moved) {
            source.setChanged();
        }
        return moved;
    }

    /**
     * Limpa o armazém de fluidos (descarta tudo).
     *
     * @return quantidade de mB descartada
     */
    public int clearFluids() {
        int cleared = getTotalFluidAmount();
        if (cleared > 0) {
            fluidList.clear();
            markDirtyAndSync();
        }
        return cleared;
    }

    /**
     * Converte o fluido armazenado em baldes para o inventário do player.
     * Requer baldes vazios no inventário (e fluido baleável).
     *
     * @return quantidade de mB coletada
     */
    public int collectFluidToBuckets(ServerPlayer player) {
        if (player == null || fluidList.isEmpty()) {
            return 0;
        }
        FluidStack stored = getFluidInTank(0);
        if (stored.isEmpty()) {
            return 0;
        }
        Item bucketItem = stored.getFluid().getBucket();
        if (bucketItem == null || bucketItem == Items.AIR) {
            return 0;
        }
        ItemStack filledBucket = new ItemStack(bucketItem, 1);
        int collected = 0;
        while (stored.getAmount() >= 1000) {
            int slot = findEmptyBucketSlot(player);
            if (slot < 0) {
                break;
            }
            if (drain(new FluidStack(stored.getFluid(), 1000), FluidAction.EXECUTE).getAmount() != 1000) {
                break;
            }
            player.getInventory().removeItem(slot, 1);
            player.getInventory().setItem(slot, filledBucket.copy());
            collected += 1000;
        }
        if (collected > 0) {
            player.getInventory().setChanged();
        }
        return collected;
    }

    private int findEmptyBucketSlot(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            if (inventory.items.get(i).is(Items.BUCKET)) {
                return i;
            }
        }
        if (inventory.offhand.get(0).is(Items.BUCKET)) {
            return 40;
        }
        return -1;
    }

    private void markDirtyAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!lockedFluid.isEmpty()) {
            tag.put("lockedFluid", lockedFluid.save(registries, new CompoundTag()));
        } else {
            tag.remove("lockedFluid");
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lockedFluid = FluidStack.EMPTY;
        if (tag.contains("lockedFluid")) {
            lockedFluid = FluidStack.parseOptional(registries, tag.getCompound("lockedFluid"));
        }
    }
}