//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.utils.ModEnergyStorage;
import com.Infinity.Nexus.Farm.client.LevelUpEffect;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.config.Config;
import com.Infinity.Nexus.Farm.config.ManagerConfig;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.screen.manager.ManagerMenu;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FarmManagerBlockEntity extends BlockEntity implements MenuProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(FarmManagerBlockEntity.class);
    private final RestrictedItemStackHandler itemHandler = new RestrictedItemStackHandler(50) {
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            boolean var10000;
            switch (slot) {
                case 1 -> var10000 = true;
                default -> var10000 = super.isItemValid(slot, stack);
            }

            return var10000;
        }
    };
    private final ModEnergyStorage ENERGY_STORAGE = this.createEnergyStorage();
    public final ContainerData data = new ContainerData() {
        public int get(int pIndex) {
            int var10000;
            switch (pIndex) {
                case 0 -> var10000 = FarmManagerBlockEntity.this.progress;
                case 1 -> var10000 = FarmManagerBlockEntity.this.maxProgress;
                case 2 -> var10000 = FarmManagerBlockEntity.this.verify;
                case 3 -> var10000 = FarmManagerBlockEntity.this.maxVerify;
                case 4 -> var10000 = FarmManagerBlockEntity.this.hasRedstoneSignal;
                case 5 -> var10000 = FarmManagerBlockEntity.this.hasEnoughEnergy;
                case 6 -> var10000 = FarmManagerBlockEntity.this.connectedFarms.size();
                case 7 -> var10000 = FarmManagerBlockEntity.this.ENERGY_STORAGE.getEnergyStored();
                case 8 -> var10000 = FarmManagerBlockEntity.this.ENERGY_STORAGE.getMaxEnergyStored();
                case 9 -> var10000 = FarmManagerBlockEntity.this.tier;
                case 10 -> var10000 = FarmManagerBlockEntity.this.totalProcesses;
                case 11 -> var10000 = FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level).mapToInt(BaseFarmBlockEntity::getTotalFluidAmount).sum();
                case 12 -> var10000 = FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level).mapToInt(BaseFarmBlockEntity::getEffectiveFluidCapacity).sum();
                case 13 -> var10000 = FarmManagerBlockEntity.this.autoCollectEnabled ? 1 : 0;
                default -> var10000 = 0;
            }

            return var10000;
        }

        public void set(int pIndex, int pValue) {
            switch (pIndex) {
                case 0 -> FarmManagerBlockEntity.this.progress = pValue;
                case 1 -> FarmManagerBlockEntity.this.maxProgress = pValue;
                case 2 -> FarmManagerBlockEntity.this.verify = pValue;
                case 3 -> FarmManagerBlockEntity.this.maxVerify = pValue;
                case 4 -> FarmManagerBlockEntity.this.hasRedstoneSignal = pValue;
                case 5 -> FarmManagerBlockEntity.this.hasEnoughEnergy = pValue;
            }

        }

        public int getCount() {
            return 14;
        }
    };
    private int progress = 0;
    private int maxProgress = 100;
    private int verify = 0;
    private int maxVerify = 15;
    private int hasRedstoneSignal = 0;
    private int hasEnoughEnergy = 0;
    private final List<BaseFarmBlockEntity> connectedFarms = new ArrayList();
    private final Map<BlockPos, FarmInfo> farmInfoMap = new HashMap();
    private int tickCounter = 0;
    private int tier = 1;
    private int totalProcesses = 0;
    private UUID ownerUuid = null;
    private boolean autoCollectEnabled = false;
    public static final String TECH_COLLECT = "collect";
    public static final String TECH_AUTO_COLLECT = "auto_collect";
    public static final String TECH_FARM_SHARING = "farm_sharing";
    private static final String ITEM_DATA_KEY = "infinity_nexus_farm_manager_data";

    private ModEnergyStorage createEnergyStorage() {
        return new ModEnergyStorage(Config.farm_manager_energy_capacity, Config.farm_manager_energy_transfer) {
            public void onEnergyChanged() {
                FarmManagerBlockEntity.this.setChanged();
                FarmManagerBlockEntity.this.getLevel().sendBlockUpdated(FarmManagerBlockEntity.this.getBlockPos(), FarmManagerBlockEntity.this.getBlockState(), FarmManagerBlockEntity.this.getBlockState(), 4);
            }
        };
    }

    public FarmManagerBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super((BlockEntityType)ModBlockEntities.FARM_MANAGER_BE.get(), pPos, pBlockState);
    }

    public IItemHandler getItemHandler(Direction direction) {
        return this.itemHandler;
    }

    public IEnergyStorage getEnergyStorage(@Nullable Direction direction) {
        return this.ENERGY_STORAGE;
    }

    public IFluidHandler getFluidStorage(@Nullable Direction direction) {
        return new SourceFluidHandler();
    }

    public IFluidHandler getFluidStorage() {
        return new SourceFluidHandler();
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(this.itemHandler.getSlots());

        for(int i = 0; i < this.itemHandler.getSlots(); ++i) {
            inventory.setItem(i, this.itemHandler.getStackInSlot(i));
        }

        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    public Component getDisplayName() {
        return Component.translatable("block.infinity_nexus_farm.farm_manager");
    }

    public @Nullable AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        if (pPlayer instanceof ServerPlayer serverPlayer) {
            TechnologyRegistry.sendSync(serverPlayer);
            PlayerFarmData.sendSync(serverPlayer);
            RecipeUnlockRegistry.sendSync(serverPlayer);
        }

        return new ManagerMenu(pContainerId, pPlayerInventory, this, this.data, this.itemHandler);
    }

    public IEnergyStorage getEnergyStorage() {
        return this.ENERGY_STORAGE;
    }

    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider registries) {
        try {
            pTag.put("inventory", this.itemHandler.serializeNBT(registries));
            pTag.putInt("miner.progress", this.progress);
            pTag.putInt("miner.energy", this.ENERGY_STORAGE.getEnergyStored());
            pTag.putInt("miner.hasRedstoneSignal", this.hasRedstoneSignal);
            pTag.putInt("miner.hasEnoughEnergy", this.hasEnoughEnergy);
            pTag.putInt("manager.tier", this.tier);
            pTag.putInt("manager.totalProcesses", this.totalProcesses);
            if (this.ownerUuid != null) {
                pTag.putUUID("manager.owner", this.ownerUuid);
            }

            pTag.putBoolean("manager.autoCollect", this.autoCollectEnabled);
            this.saveFarmInfoToTag(pTag);
            super.saveAdditional(pTag, registries);
        } catch (Exception e) {
            LOGGER.error("Failed to save FarmManagerBlockEntity data at {}", this.worldPosition, e);
        }

    }

    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider registries) {
        super.loadAdditional(pTag, registries);
        this.itemHandler.deserializeNBT(registries, pTag.getCompound("inventory"));
        this.progress = pTag.getInt("miner.progress");
        this.ENERGY_STORAGE.setEnergy(pTag.getInt("miner.energy"));
        this.hasRedstoneSignal = pTag.getInt("miner.hasRedstoneSignal");
        this.hasEnoughEnergy = pTag.getInt("miner.hasEnoughEnergy");
        this.tier = Math.max(1, pTag.getInt("manager.tier"));
        this.totalProcesses = Math.max(0, pTag.getInt("manager.totalProcesses"));
        this.ownerUuid = pTag.hasUUID("manager.owner") ? pTag.getUUID("manager.owner") : null;
        this.autoCollectEnabled = pTag.getBoolean("manager.autoCollect");
        this.loadFarmInfoFromTag(pTag);
    }

    public void tick(Level pLevel, BlockPos pPos, BlockState pState) {
        if (!pLevel.isClientSide) {
            ++this.tickCounter;
            if (this.isRedstonePowered(pPos)) {
                this.progress = 0;
                setChanged(pLevel, pPos, pState);
            } else {
                if (this.tickCounter % ManagerConfig.scan_interval == 0) {
                    this.scanForFarms(pLevel, pPos);
                    pLevel.sendBlockUpdated(pPos, pState, pState, 3);
                } else if (this.tickCounter % 20 == 0) {
                    this.updateFarmInfo();
                    pLevel.sendBlockUpdated(pPos, pState, pState, 3);
                }

                // VERIFICA SE HÁ FARMS CONECTADAS (NÃO IMPORTA SE TEM ENERGIA)
                boolean hasFarms = !this.connectedFarms.isEmpty();

                // VERIFICA SE HÁ PELO MENOS UM GERADOR DE ENERGIA CONECTADO
                boolean hasEnergyGenerator = this.connectedFarms.stream().anyMatch(f -> f instanceof EnergyGeneratorBlockEntity);

                // Só processa se tiver farms E (tiver energia OU tiver gerador de energia)
                boolean working = hasFarms && (this.ENERGY_STORAGE.getEnergyStored() > 0 || hasEnergyGenerator);

                if (working) {
                    ++this.progress;
                    if (this.progress >= this.maxProgress) {
                        this.progress = 0;
                        this.processFarms();
                        this.autoRouteToWarehouses();
                    }
                } else {
                    this.progress = 0;
                }

                setChanged(pLevel, pPos, pState);
            }
        }
    }

    private void scanForFarms(Level level, BlockPos centerPos) {
        this.connectedFarms.clear();
        this.farmInfoMap.clear();
        int radius = ManagerConfig.scan_radius;

        for(int x = -radius; x <= radius; ++x) {
            for(int z = -radius; z <= radius; ++z) {
                BlockPos checkPos = centerPos.offset(x, 0, z);
                BlockEntity be = level.getBlockEntity(checkPos);
                if (be instanceof BaseFarmBlockEntity farm) {
                    this.connectedFarms.add(farm);
                    if (!farm.isRemoved()) {
                        FarmInfo info = farm.getFarmInfo();
                        this.farmInfoMap.put(farm.getBlockPos(), info);
                    }
                }
            }
        }

        this.data.set(6, this.connectedFarms.size());
    }

    private void updateFarmInfo() {
        Map<BlockPos, FarmInfo> updatedInfo = new HashMap();

        for(BaseFarmBlockEntity farm : this.connectedFarms) {
            if (!farm.isRemoved() && farm.getLevel() == this.level) {
                FarmInfo info = farm.getFarmInfo();
                updatedInfo.put(farm.getBlockPos(), info);
            }
        }

        this.farmInfoMap.putAll(updatedInfo);
    }

    private void processFarms() {
        if (!this.connectedFarms.isEmpty()) {
            List<BaseFarmBlockEntity> toRemove = new ArrayList();
            SourceItemHandler sourceHandler = new SourceItemHandler(this.itemHandler);
            IFluidHandler fluidSource = new SourceFluidHandler();
            Set<String> unlockedRecipes = this.getOwnerUnlockedRecipes();

            for(BaseFarmBlockEntity farm : this.connectedFarms) {
                if (!farm.isRemoved() && farm.getLevel() == this.level) {
                    String selId = farm.getSelectedRecipeId();
                    if ((unlockedRecipes == null || selId == null || RecipeUnlockRegistry.getById(selId) == null || unlockedRecipes.contains(selId)) && !(farm instanceof WarehouseBlockEntity) && !(farm instanceof FluidWarehouseBlockEntity) && farm.canProcess(sourceHandler, this.ENERGY_STORAGE, fluidSource)) {
                        FarmResult result = farm.process(sourceHandler, this.ENERGY_STORAGE, fluidSource);
                        if (result.isSuccess()) {
                            if (this.totalProcesses < Integer.MAX_VALUE) {
                                ++this.totalProcesses;
                            }

                            this.farmInfoMap.put(farm.getBlockPos(), farm.getFarmInfo());
                        }

                        this.totalProcesses += farm.drainCatchUp(sourceHandler, this.ENERGY_STORAGE, fluidSource, ManagerConfig.catch_up_per_cycle);
                        if (this.totalProcesses > Integer.MAX_VALUE) {
                            this.totalProcesses = Integer.MAX_VALUE;
                        }

                        if (this.farmInfoMap.containsKey(farm.getBlockPos())) {
                            this.farmInfoMap.put(farm.getBlockPos(), farm.getFarmInfo());
                        }
                    }
                } else {
                    toRemove.add(farm);
                }
            }

            this.connectedFarms.removeAll(toRemove);
            sourceHandler.purgeEmpty();
        }
    }

    private List<WarehouseBlockEntity> connectedItemWarehouses() {
        return this.connectedFarms.stream().filter((f) -> f instanceof WarehouseBlockEntity && !f.isRemoved() && f.getLevel() == this.level).map((f) -> (WarehouseBlockEntity)f).toList();
    }

    private List<FluidWarehouseBlockEntity> connectedFluidWarehouses() {
        return this.connectedFarms.stream().filter((f) -> f instanceof FluidWarehouseBlockEntity && !f.isRemoved() && f.getLevel() == this.level).map((f) -> (FluidWarehouseBlockEntity)f).toList();
    }

    private boolean ownerHasTech(String techId) {
        if (this.ownerUuid != null && this.level != null && !this.level.isClientSide) {
            Player owner = this.level.getPlayerByUUID(this.ownerUuid);
            return owner != null && PlayerFarmData.isTechUnlocked(owner, techId);
        } else {
            return false;
        }
    }

    public boolean depositFarmToWarehouses(BlockPos farmPos) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            if (!(farm instanceof WarehouseBlockEntity) && !(farm instanceof FluidWarehouseBlockEntity)) {
                boolean moved = false;

                for(WarehouseBlockEntity warehouse : this.connectedItemWarehouses()) {
                    if (warehouse.depositFrom(farm)) {
                        warehouse.setChanged();
                        farm.setChanged();
                        this.level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                        moved = true;
                    }
                }

                for(FluidWarehouseBlockEntity warehouse : this.connectedFluidWarehouses()) {
                    if (warehouse.depositFluidFrom(farm)) {
                        warehouse.setChanged();
                        farm.setChanged();
                        this.level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                        moved = true;
                    }
                }

                return moved;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    /**
     * Deposita os recursos virtuais que sobraram na farm (após os warehouses)
     * no inventário real do manager. Fluidos só são movidos se houver balde
     * vazio disponível. Se não houver espaço, os itens permanecem na farm —
     * nada é perdido.
     *
     * @return true se pelo menos um recurso foi movido para o inventário do manager
     */
    public boolean depositFarmToManagerInventory(BlockPos farmPos) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity) {
                return false;
            }
            boolean moved = farm.exportVirtualResources(this.itemHandler);
            if (moved) {
                this.setChanged();
                this.level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
            }
            return moved;
        }
        return false;
    }

    private void autoRouteToWarehouses() {
        if (this.autoCollectEnabled && this.ownerHasTech("auto_collect")) {
            List<WarehouseBlockEntity> warehouses = this.connectedItemWarehouses();
            List<FluidWarehouseBlockEntity> fluidWarehouses = this.connectedFluidWarehouses();
            if (!warehouses.isEmpty() || !fluidWarehouses.isEmpty()) {
                for(BaseFarmBlockEntity farm : this.connectedFarms) {
                    if (!farm.isRemoved() && farm.getLevel() == this.level && !(farm instanceof FluidWarehouseBlockEntity) && !(farm instanceof WarehouseBlockEntity)) {
                        for(WarehouseBlockEntity warehouse : warehouses) {
                            if (warehouse.depositFrom(farm)) {
                                warehouse.setChanged();
                                farm.setChanged();
                                this.level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                            }
                        }

                        for(FluidWarehouseBlockEntity warehouse : fluidWarehouses) {
                            if (warehouse.depositFluidFrom(farm)) {
                                warehouse.setChanged();
                                farm.setChanged();
                                this.level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                            }
                        }
                    }
                }

            }
        }
    }

    public boolean isAutoCollectEnabled() {
        return this.autoCollectEnabled;
    }

    public void setAutoCollectEnabled(boolean enabled) {
        this.autoCollectEnabled = enabled;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }

    }

    public void toggleAutoCollect() {
        this.setAutoCollectEnabled(!this.autoCollectEnabled);
    }

    public int collectFarm(BlockPos farmPos, ServerPlayer player) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            if (!(farm instanceof WarehouseBlockEntity) && !(farm instanceof FluidWarehouseBlockEntity)) {
                int before = farm.getTotalItemCount() + farm.getTotalFluidAmount();
                this.depositFarmToWarehouses(farmPos);
                if (player != null) {
                    farm.collectItemsAsPlayer(player);
                }

                this.level.sendBlockUpdated(farmPos, farm.getBlockState(), farm.getBlockState(), 3);
                return before - farm.getTotalItemCount() - farm.getTotalFluidAmount();
            } else {
                return 0;
            }
        } else {
            return 0;
        }
    }

    public void upgradeFarmTier(BlockPos farmPos) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            if (farm.upgradeTier()) {
                Level var5 = this.level;
                if (var5 instanceof ServerLevel) {
                    ServerLevel serverLevel = (ServerLevel)var5;
                    LevelUpEffect.spawn(serverLevel, farmPos);
                }
            }

            farm.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }

    }

    public void downgradeFarmTier(BlockPos farmPos) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            farm.downgradeTier();
            farm.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }

    }

    public void toggleFarmStatus(BlockPos farmPos) {
        BlockEntity be = this.level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            farm.toggleWork();
            farm.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }

    }

    public int getMachineLevel() {
        return 0;
    }

    /**
     * Duração do ciclo de processo do manager em ticks (padrão 100 ≈ 5s).
     * As farms conectadas só processam UMA vez quando este ciclo completa.
     */
    public int getProcessCycleTicks() {
        return Math.max(1, this.maxProgress);
    }

    public void setOwner(UUID uuid) {
        this.ownerUuid = uuid;
        this.setChanged();
    }

    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    private Set<String> getOwnerUnlockedRecipes() {
        if (this.ownerUuid != null && this.level != null && !this.level.isClientSide) {
            Player owner = this.level.getPlayerByUUID(this.ownerUuid);
            return owner == null ? Set.of() : PlayerFarmData.getUnlockedRecipes(owner);
        } else {
            return null;
        }
    }

    public int getTier() {
        return this.tier;
    }

    public int getTotalProcesses() {
        return this.totalProcesses;
    }

    public void setTier(int tier) {
        this.tier = Math.max(1, tier);
        this.setChanged();
    }

    public void setTotalProcesses(int totalProcesses) {
        this.totalProcesses = Math.max(0, totalProcesses);
        this.setChanged();
    }

    public void setEnergy(int energy) {
        this.ENERGY_STORAGE.setEnergy(energy);
        this.setChanged();
    }

    public void writeManagerDataToItem(ItemStack stack) {
        CompoundTag root = ((CustomData)stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
        CompoundTag data = root.contains("infinity_nexus_farm_manager_data", 10) ? root.getCompound("infinity_nexus_farm_manager_data") : new CompoundTag();
        data.putInt("tier", this.tier);
        data.putInt("totalProcesses", this.totalProcesses);
        data.putInt("energy", this.ENERGY_STORAGE.getEnergyStored());
        root.put("infinity_nexus_farm_manager_data", data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public void readManagerDataFromItem(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            CompoundTag root = ((CustomData)stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag();
            if (root.contains("infinity_nexus_farm_manager_data", 10)) {
                CompoundTag data = root.getCompound("infinity_nexus_farm_manager_data");
                this.tier = Math.max(1, data.getInt("tier"));
                this.totalProcesses = Math.max(0, data.getInt("totalProcesses"));
                this.ENERGY_STORAGE.setEnergy(Math.max(0, data.getInt("energy")));
                this.setChanged();
            }
        }
    }

    public int getTierThreshold(int tier) {
        return ManagerConfig.getThresholdForTier(tier);
    }

    public boolean canUpgradeTier() {
        return this.totalProcesses >= this.getTierThreshold(this.tier + 1);
    }

    public boolean upgradeTier() {
        if (this.canUpgradeTier()) {
            ++this.tier;
            this.setChanged();
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
                Level var2 = this.level;
                if (var2 instanceof ServerLevel) {
                    ServerLevel serverLevel = (ServerLevel)var2;
                    LevelUpEffect.spawn(serverLevel, this.worldPosition);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public boolean unlockTech(Player player, String techId) {
        if (PlayerFarmData.isTechUnlocked(player, techId)) {
            player.sendSystemMessage(Component.translatable("message.farm.already_unlocked"));
            return false;
        } else {
            Technology tech = TechnologyRegistry.getById(techId);
            if (tech == null) {
                player.sendSystemMessage(Component.translatable("message.farm.tech_not_found", new Object[]{techId}));
                return false;
            } else if (this.tier < tech.requiredTier()) {
                player.sendSystemMessage(Component.translatable("message.farm.requires_tier", new Object[]{tech.requiredTier()}));
                return false;
            } else {
                int techEra = EraRegistry.getEraIndex(tech.era());
                if (techEra > PlayerFarmData.getEraIndex(player)) {
                    player.sendSystemMessage(Component.translatable("message.farm.era_locked", new Object[]{EraRegistry.getEraName(techEra)}));
                    return false;
                } else {
                    for(String reqId : tech.requires()) {
                        if (!PlayerFarmData.isTechUnlocked(player, reqId)) {
                            Technology req = TechnologyRegistry.getById(reqId);
                            player.sendSystemMessage(Component.translatable("message.farm.requires_first", new Object[]{req != null ? req.name() : reqId}));
                            return false;
                        }
                    }

                    if (!this.hasResources(player, tech.unlockCost(), tech.unlockResources())) {
                        player.sendSystemMessage(Component.translatable("message.farm.unlock_insufficient"));
                        return false;
                    } else {
                        this.consumeResources(player, tech.unlockCost(), tech.unlockResources());
                        PlayerFarmData.unlockTech(player, techId);
                        player.sendSystemMessage(Component.translatable("message.farm.tech_unlocked", new Object[]{tech.name()}));
                        return true;
                    }
                }
            }
        }
    }

    public boolean buyTech(Player player, String techId) {
        if (!PlayerFarmData.isTechUnlocked(player, techId)) {
            player.sendSystemMessage(Component.translatable("message.farm.unlock_before_buy"));
            return false;
        } else {
            Technology tech = TechnologyRegistry.getById(techId);
            if (tech == null) {
                player.sendSystemMessage(Component.translatable("message.farm.tech_not_found", new Object[]{techId}));
                return false;
            } else if (!this.hasResources(player, tech.buyCost(), tech.buyResources())) {
                player.sendSystemMessage(Component.translatable("message.farm.buy_insufficient"));
                return false;
            } else {
                this.consumeResources(player, tech.buyCost(), tech.buyResources());
                PlayerFarmData.buyTech(player, techId);
                ItemStack machine = tech.icon().copy();
                if (!player.addItem(machine)) {
                    player.drop(machine, false);
                }

                player.sendSystemMessage(Component.translatable("message.farm.machine_bought"));
                return true;
            }
        }
    }

    public boolean unlockRecipe(Player player, String recipeId) {
        if (PlayerFarmData.isRecipeUnlocked(player, recipeId)) {
            player.sendSystemMessage(Component.translatable("message.farm.recipe_already_unlocked"));
            return false;
        } else {
            RecipeUnlock unlock = RecipeUnlockRegistry.getById(recipeId);
            if (unlock == null) {
                player.sendSystemMessage(Component.translatable("message.farm.recipe_not_found", new Object[]{recipeId}));
                return false;
            } else if (this.tier < unlock.requiredTier()) {
                player.sendSystemMessage(Component.translatable("message.farm.requires_tier", new Object[]{unlock.requiredTier()}));
                return false;
            } else {
                int unlockEra = EraRegistry.getEraIndex(unlock.era());
                if (unlockEra > PlayerFarmData.getEraIndex(player)) {
                    player.sendSystemMessage(Component.translatable("message.farm.era_locked", new Object[]{EraRegistry.getEraName(unlockEra)}));
                    return false;
                } else {
                    for(String reqId : unlock.requires()) {
                        boolean isTechReq = TechnologyRegistry.getById(reqId) != null;
                        if (isTechReq ? !PlayerFarmData.isTechUnlocked(player, reqId) : !PlayerFarmData.isRecipeUnlocked(player, reqId)) {
                            String reqName;
                            if (isTechReq) {
                                Technology req = TechnologyRegistry.getById(reqId);
                                reqName = req != null ? req.name() : reqId;
                            } else {
                                RecipeUnlock req = RecipeUnlockRegistry.getById(reqId);
                                reqName = req != null ? req.name() : reqId;
                            }
                            player.sendSystemMessage(Component.translatable("message.farm.requires_first", new Object[]{reqName}));
                            return false;
                        }
                    }

                    if (!this.hasResources(player, unlock.unlockCost(), unlock.unlockResources())) {
                        player.sendSystemMessage(Component.translatable("message.farm.unlock_insufficient"));
                        return false;
                    } else {
                        this.consumeResources(player, unlock.unlockCost(), unlock.unlockResources());
                        PlayerFarmData.unlockRecipe(player, recipeId);
                        player.sendSystemMessage(Component.translatable("message.farm.recipe_unlocked", new Object[]{recipeId}));
                        return true;
                    }
                }
            }
        }
    }

    private boolean hasResources(Player player, List<ItemStack> costs, List<ItemStack> resources) {
        List<ItemStack> all = new ArrayList();
        if (costs != null) {
            all.addAll(costs);
        }

        if (resources != null) {
            all.addAll(resources);
        }

        for(ItemStack cost : all) {
            if (cost != null && !cost.isEmpty()) {
                String itemId = cost.getItemHolder().getRegisteredName();
                int owned = this.getWarehouseAmount(itemId) + getPlayerDataAmount(player, itemId) + getInventoryAmount(player, itemId);
                if (owned < cost.getCount()) {
                    return false;
                }
            }
        }

        return true;
    }

    private void consumeResources(Player player, List<ItemStack> costs, List<ItemStack> resources) {
        List<ItemStack> all = new ArrayList();
        if (costs != null) {
            all.addAll(costs);
        }

        if (resources != null) {
            all.addAll(resources);
        }

        for(ItemStack cost : all) {
            if (cost != null && !cost.isEmpty()) {
                String itemId = cost.getItemHolder().getRegisteredName();
                int remaining = cost.getCount();
                remaining = this.consumeFromWarehouses(itemId, remaining);
                if (remaining > 0) {
                    remaining = consumeFromPlayerData(player, itemId, remaining);
                }

                if (remaining > 0) {
                    consumeFromInventory(player, itemId, remaining);
                }
            }
        }

    }

    private int getWarehouseAmount(String itemId) {
        int total = 0;

        for(BaseFarmBlockEntity farm : this.connectedFarms) {
            if (farm instanceof WarehouseBlockEntity) {
                for(ItemStack stack : farm.getItemList()) {
                    if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                        total += stack.getCount();
                    }
                }
            }
        }

        return total;
    }

    private int consumeFromWarehouses(String itemId, int amount) {
        int remaining = amount;

        for(BaseFarmBlockEntity farm : this.connectedFarms) {
            if (remaining <= 0) {
                break;
            }

            if (farm instanceof WarehouseBlockEntity) {
                for(int i = farm.getItemList().size() - 1; i >= 0 && remaining > 0; --i) {
                    ItemStack stack = (ItemStack)farm.getItemList().get(i);
                    if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                        int toRemove = Math.min(remaining, stack.getCount());
                        stack.shrink(toRemove);
                        remaining -= toRemove;
                        if (stack.isEmpty()) {
                            farm.getItemList().remove(i);
                        }
                    }
                }

                farm.setChanged();
            }
        }

        return remaining;
    }

    private static int getPlayerDataAmount(Player player, String itemId) {
        return PlayerFarmData.getItems(player).stream().filter((e) -> e.itemId().equals(itemId)).mapToInt(PlayerFarmData.ItemEntry::amount).sum();
    }

    private static int consumeFromPlayerData(Player player, String itemId, int amount) {
        int owned = getPlayerDataAmount(player, itemId);
        int toConsume = Math.min(amount, owned);
        if (toConsume > 0) {
            PlayerFarmData.consumeItems(player, itemId, toConsume);
        }

        return amount - toConsume;
    }

    private static int getInventoryAmount(Player player, String itemId) {
        int total = 0;
        Inventory inv = player.getInventory();

        for(int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                total += stack.getCount();
            }
        }

        return total;
    }

    private static void consumeFromInventory(Player player, String itemId, int amount) {
        int remaining = amount;
        Inventory inv = player.getInventory();

        for(int i = 0; i < inv.getContainerSize() && remaining > 0; ++i) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
            }
        }

    }

    private boolean isRedstonePowered(BlockPos pPos) {
        return this.level.hasNeighborSignal(pPos);
    }

    public List<FarmInfo> getFarmInfoList() {
        List<FarmInfo> arrayList = new ArrayList(this.farmInfoMap.values());
        return arrayList;
    }

    public boolean isFarmConnected(BlockPos pos) {
        return this.farmInfoMap.containsKey(pos);
    }

    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
        super.onDataPacket(net, pkt, lookupProvider);
        this.loadFarmInfoFromTag(pkt.getTag());
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        this.saveFarmInfoToTag(tag);
        return tag;
    }

    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        this.loadFarmInfoFromTag(tag);
    }

    private void saveFarmInfoToTag(CompoundTag tag) {
        CompoundTag farmInfoTag = new CompoundTag();
        int index = 0;

        for(Map.Entry<BlockPos, FarmInfo> entry : this.farmInfoMap.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            CompoundTag posTag = new CompoundTag();
            posTag.putInt("x", ((BlockPos)entry.getKey()).getX());
            posTag.putInt("y", ((BlockPos)entry.getKey()).getY());
            posTag.putInt("z", ((BlockPos)entry.getKey()).getZ());
            entryTag.put("pos", posTag);
            entryTag.putString("name", ((FarmInfo)entry.getValue()).getFarmType());
            entryTag.putDouble("amount", ((FarmInfo)entry.getValue()).getProductionRate());
            entryTag.putBoolean("status", ((FarmInfo)entry.getValue()).getStatus());
            entryTag.putInt("energy", ((FarmInfo)entry.getValue()).getEnergyPerOperation());
            entryTag.putInt("tier", ((FarmInfo)entry.getValue()).getTier());
            entryTag.putInt("totalProcesses", ((FarmInfo)entry.getValue()).getTotalProcesses());
            int itemCount = 0;
            if (((FarmInfo)entry.getValue()).getItemsResources() != null) {
                itemCount = ((FarmInfo)entry.getValue()).getItemsResources().stream().filter((s) -> s != null && !s.isEmpty()).mapToInt(ItemStack::getCount).sum();
            }

            entryTag.putInt("itemCount", itemCount);
            entryTag.putInt("resourceItemCapacity", ((FarmInfo)entry.getValue()).getItemsResourcesCapacity());
            ListTag resourcesTag = new ListTag();
            if (((FarmInfo)entry.getValue()).getItemsResources() != null) {
                for(ItemStack stack : ((FarmInfo)entry.getValue()).getItemsResources()) {
                    if (stack != null && !stack.isEmpty()) {
                        CompoundTag stackTag = new CompoundTag();
                        stack.getItemHolder().unwrapKey().ifPresent((k) -> stackTag.putString("id", k.location().toString()));
                        stackTag.putInt("count", stack.getCount());
                        resourcesTag.add(stackTag);
                    }
                }
            }

            entryTag.put("resources", resourcesTag);
            int fluidCount = 0;
            if (((FarmInfo)entry.getValue()).getFluidsResources() != null) {
                fluidCount = ((FarmInfo)entry.getValue()).getFluidsResources().size();
            }

            entryTag.putInt("fluidCount", fluidCount);
            entryTag.putInt("resourceFluidCapacity", ((FarmInfo)entry.getValue()).getItemsFluidCapacity());
            CompoundTag lastGenTag = new CompoundTag();
            ItemStack lastGen = ((FarmInfo)entry.getValue()).getLastGen();
            if (lastGen != null && !lastGen.isEmpty()) {
                lastGen.getItemHolder().unwrapKey().ifPresent((k) -> lastGenTag.putString("id", k.location().toString()));
                lastGenTag.putInt("count", lastGen.getCount());
            }

            entryTag.put("lastGen", lastGenTag);
            farmInfoTag.put("farm_" + index, entryTag);
            ++index;
        }

        tag.put("farmInfoMap", farmInfoTag);
        tag.putInt("farmCount", index);
        tag.putInt("managerTier", this.tier);
        tag.putInt("managerProcesses", this.totalProcesses);
    }

    private void loadFarmInfoFromTag(CompoundTag tag) {
        if (tag != null) {
            this.tier = Math.max(1, tag.getInt("managerTier"));
            this.totalProcesses = Math.max(0, tag.getInt("managerProcesses"));
            CompoundTag farmInfoTag = tag.getCompound("farmInfoMap");
            int count = tag.getInt("farmCount");
            this.farmInfoMap.clear();

            for(int i = 0; i < count; ++i) {
                CompoundTag entryTag = farmInfoTag.getCompound("farm_" + i);
                if (!entryTag.isEmpty()) {
                    CompoundTag posTag = entryTag.getCompound("pos");
                    BlockPos pos = new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z"));
                    int itemCount = entryTag.getInt("itemCount");
                    int resourceItemCapacity = entryTag.getInt("resourceItemCapacity");
                    int fluidCount = entryTag.getInt("fluidCount");
                    int resourceFluidCapacity = entryTag.getInt("resourceFluidCapacity");
                    List<ItemStack> resources = new ArrayList();
                    if (entryTag.contains("resources", 9)) {
                        ListTag resourcesTag = entryTag.getList("resources", 10);

                        for(int j = 0; j < resourcesTag.size(); ++j) {
                            CompoundTag stackTag = resourcesTag.getCompound(j);
                            String itemId = stackTag.getString("id");
                            int stackCount = stackTag.getInt("count");
                            if (!itemId.isEmpty() && stackCount > 0) {
                                ResourceLocation loc = ResourceLocation.tryParse(itemId);
                                if (loc != null) {
                                    BuiltInRegistries.ITEM.getOptional(loc).ifPresent((item) -> resources.add(new ItemStack(item, stackCount)));
                                }
                            }
                        }
                    }

                    List<FluidStack> fluids = new ArrayList();

                    for(int f = 0; f < fluidCount; ++f) {
                        fluids.add(FluidStack.EMPTY);
                    }

                    int tier = entryTag.getInt("tier");
                    int totalProcesses = entryTag.getInt("totalProcesses");
                    ItemStack lastGen = ItemStack.EMPTY;
                    if (entryTag.contains("lastGen", 10)) {
                        CompoundTag lastGenTag = entryTag.getCompound("lastGen");
                        String itemId = lastGenTag.getString("id");
                        int count_ = lastGenTag.getInt("count");
                        if (!itemId.isEmpty() && count_ > 0) {
                            ResourceLocation loc = ResourceLocation.tryParse(itemId);
                            if (loc != null) {
                                Optional<Item> optionalItem = BuiltInRegistries.ITEM.getOptional(loc);
                                if (optionalItem.isPresent()) {
                                    lastGen = new ItemStack((ItemLike)optionalItem.get(), count_);
                                }
                            }
                        }
                    }

                    FarmInfo info = new FarmInfo(entryTag.getString("name"), entryTag.getDouble("amount"), entryTag.getBoolean("status"), entryTag.getInt("energy"), pos, resources, resourceItemCapacity, fluids, resourceFluidCapacity, tier > 0 ? tier : 1, totalProcesses, lastGen);
                    this.farmInfoMap.put(pos, info);
                }
            }

        }
    }

    private class SourceItemHandler implements IItemHandler {
        private final IItemHandler real;
        private final boolean includeFarms = FarmManagerBlockEntity.this.ownerHasTech(TECH_FARM_SHARING);

        private SourceItemHandler(IItemHandler real) {
            this.real = real;
        }

        private List<WarehouseBlockEntity> warehouses() {
            return FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> f instanceof WarehouseBlockEntity && !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level).map((f) -> (WarehouseBlockEntity)f).toList();
        }

        private List<BaseFarmBlockEntity> otherFarms() {
            return FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> f instanceof BaseFarmBlockEntity && !(f instanceof WarehouseBlockEntity) && !(f instanceof FluidWarehouseBlockEntity) && !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level && f.getTotalItemCount() > 0).toList();
        }

        private List<ItemStack> flat() {
            List<ItemStack> out = new ArrayList();

            for(WarehouseBlockEntity wh : this.warehouses()) {
                for(ItemStack stack : wh.getItemList()) {
                    if (!stack.isEmpty()) {
                        out.add(stack);
                    }
                }
            }

            if (this.includeFarms) {
                for(BaseFarmBlockEntity farm : this.otherFarms()) {
                    for(ItemStack stack : farm.getItemList()) {
                        if (!stack.isEmpty()) {
                            out.add(stack);
                        }
                    }
                }
            }

            return out;
        }

        /**
         * Remove entradas vazias do storage virtual de todas as farms/warehouses
         * conectados. O {@code consumeItem} encolhe as stacks mas não as remove da
         * lista, e stacks vazias acumuladas fariam o {@code itemList.size()}
         * crescer até travar o {@code maxStorageTypes}.
         */
        private void purgeEmpty() {
            for(BaseFarmBlockEntity farm : FarmManagerBlockEntity.this.connectedFarms) {
                if (farm.isRemoved() || farm.getLevel() != FarmManagerBlockEntity.this.level) {
                    continue;
                }
                farm.getItemList().removeIf(ItemStack::isEmpty);
            }
        }

        public int getSlots() {
            return this.real.getSlots() + this.flat().size();
        }

        public ItemStack getStackInSlot(int slot) {
            if (slot < this.real.getSlots()) {
                return this.real.getStackInSlot(slot);
            }
            List<ItemStack> flat = this.flat();
            int idx = slot - this.real.getSlots();
            return idx < flat.size() ? (ItemStack)flat.get(idx) : ItemStack.EMPTY;
        }

        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < this.real.getSlots()) {
                return this.real.insertItem(slot, stack, simulate);
            }
            return stack;
        }

        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < this.real.getSlots()) {
                return this.real.extractItem(slot, amount, simulate);
            }
            List<ItemStack> flat = this.flat();
            int idx = slot - this.real.getSlots();
            if (idx >= flat.size()) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = (ItemStack)flat.get(idx);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int toExtract = Math.min(amount, stack.getCount());
            ItemStack out = stack.copy();
            out.setCount(toExtract);
            if (!simulate) {
                stack.shrink(toExtract);
            }
            return out;
        }

        public int getSlotLimit(int slot) {
            if (slot < this.real.getSlots()) {
                return this.real.getSlotLimit(slot);
            }
            return Integer.MAX_VALUE;
        }

        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < this.real.getSlots()) {
                return this.real.isItemValid(slot, stack);
            }
            return false;
        }
    }

    private class SourceFluidHandler implements IFluidHandler {
        private final boolean includeFarms = FarmManagerBlockEntity.this.ownerHasTech(TECH_FARM_SHARING);

        private List<FluidWarehouseBlockEntity> warehouses() {
            return FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> f instanceof FluidWarehouseBlockEntity && !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level).map((f) -> (FluidWarehouseBlockEntity)f).toList();
        }

        private List<BaseFarmBlockEntity> fluidFarms() {
            if (!this.includeFarms) {
                return List.of();
            }
            return FarmManagerBlockEntity.this.connectedFarms.stream().filter((f) -> f instanceof BaseFarmBlockEntity && !(f instanceof WarehouseBlockEntity) && !(f instanceof FluidWarehouseBlockEntity) && !f.isRemoved() && f.getLevel() == FarmManagerBlockEntity.this.level && f.getEffectiveFluidCapacity() > 0).toList();
        }

        private int tankIndexOf(List<?> tanks, int tank) {
            return tank;
        }

        public int getTanks() {
            return this.warehouses().size() + this.fluidFarms().size();
        }

        public FluidStack getFluidInTank(int tank) {
            List<FluidWarehouseBlockEntity> warehouses = this.warehouses();
            if (tank < warehouses.size()) {
                return ((FluidWarehouseBlockEntity)warehouses.get(tank)).getFluidInTank(0);
            } else {
                List<BaseFarmBlockEntity> farms = this.fluidFarms();
                int idx = tank - warehouses.size();
                if (idx >= 0 && idx < farms.size()) {
                    for(FluidStack stack : ((BaseFarmBlockEntity)farms.get(idx)).getFluidList()) {
                        if (!stack.isEmpty()) {
                            return stack;
                        }
                    }
                }

                return FluidStack.EMPTY;
            }
        }

        public int getTankCapacity(int tank) {
            List<FluidWarehouseBlockEntity> warehouses = this.warehouses();
            if (tank < warehouses.size()) {
                return ((FluidWarehouseBlockEntity)warehouses.get(tank)).getTankCapacity(0);
            } else {
                List<BaseFarmBlockEntity> farms = this.fluidFarms();
                int idx = tank - warehouses.size();
                return idx >= 0 && idx < farms.size() ? ((BaseFarmBlockEntity)farms.get(idx)).getEffectiveFluidCapacity() : 0;
            }
        }

        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack != null && !stack.isEmpty();
        }

        public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
            if (resource != null && !resource.isEmpty()) {
                int filled = 0;
                int remaining = resource.getAmount();

                for(FluidWarehouseBlockEntity warehouse : this.warehouses()) {
                    if (remaining <= 0) {
                        break;
                    }

                    int accepted = warehouse.fill(resource.copyWithAmount(remaining), action);
                    filled += accepted;
                    remaining -= accepted;
                }

                for(BaseFarmBlockEntity farm : this.fluidFarms()) {
                    if (remaining <= 0) {
                        break;
                    }

                    int accepted = farm.fillVirtualFluid(resource.copyWithAmount(remaining), action);
                    filled += accepted;
                    remaining -= accepted;
                }

                return filled;
            } else {
                return 0;
            }
        }

        public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
            if (resource != null && !resource.isEmpty()) {
                for(FluidWarehouseBlockEntity warehouse : this.warehouses()) {
                    FluidStack drained = warehouse.drain(resource, action);
                    if (!drained.isEmpty()) {
                        return drained;
                    }
                }

                for(BaseFarmBlockEntity farm : this.fluidFarms()) {
                    FluidStack drained = farm.drainVirtualFluid(resource, action);
                    if (!drained.isEmpty()) {
                        return drained;
                    }
                }

                return FluidStack.EMPTY;
            } else {
                return FluidStack.EMPTY;
            }
        }

        public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            } else {
                for(FluidWarehouseBlockEntity warehouse : this.warehouses()) {
                    FluidStack drained = warehouse.drain(maxDrain, action);
                    if (!drained.isEmpty()) {
                        return drained;
                    }
                }

                for(BaseFarmBlockEntity farm : this.fluidFarms()) {
                    FluidStack drained = farm.drainVirtualFluid(maxDrain, action);
                    if (!drained.isEmpty()) {
                        return drained;
                    }
                }

                return FluidStack.EMPTY;
            }
        }
    }
}
