package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.utils.ModEnergyStorage;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.block.common.FarmBase;
import com.Infinity.Nexus.Farm.client.LevelUpEffect;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.component.TurretInfo;
import com.Infinity.Nexus.Farm.config.Config;
import com.Infinity.Nexus.Farm.config.ManagerConfig;
import com.Infinity.Nexus.Farm.networking.packet.FarmItemTransferPacket;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlock;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.raid.RaidManager;
import com.Infinity.Nexus.Farm.raid.turret.TurretDefinition;
import com.Infinity.Nexus.Farm.raid.turret.TurretRegistry;
import com.Infinity.Nexus.Farm.screen.manager.ManagerMenu;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public class FarmManagerBlockEntity extends BlockEntity implements MenuProvider, com.Infinity.Nexus.Farm.raid.AttackableByRaid {

    private static final Logger LOGGER = LoggerFactory.getLogger(FarmManagerBlockEntity.class);
    public static final String TECH_COLLECT = "collect";
    public static final String TECH_AUTO_COLLECT = "auto_collect";
    public static final String TECH_FARM_SHARING = "farm_sharing";
    private static final String ITEM_DATA_KEY = "infinity_nexus_farm_manager_data";

    // --- Handlers e Storage ---
    private final RestrictedItemStackHandler itemHandler = new RestrictedItemStackHandler(50) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot == 1) {
                return true;
            }
            return super.isItemValid(slot, stack);
        }
    };

    private final ModEnergyStorage ENERGY_STORAGE = createEnergyStorage();

    /** Tosses acumulados durante o scan ({@link #processFarms}); enviados num packet só no fim. */
    private List<FarmItemTransferPacket.TossEntry> pendingTosses = null;

    // --- Container Data ---
    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int pIndex) {
            return switch (pIndex) {
                case 0 -> progress;
                case 1 -> maxProgress;
                case 2 -> verify;
                case 3 -> maxVerify;
                case 4 -> hasRedstoneSignal;
                case 5 -> hasEnoughEnergy;
                case 6 -> connectedFarms.size();
                case 7 -> (int) Math.min((long) ENERGY_STORAGE.getEnergyStored() +
                                connectedEnergyWarehouses().stream().mapToLong(EnergyWarehouseBlockEntity::getStoredEnergy).sum(),
                        Integer.MAX_VALUE);
                case 8 -> (int) Math.min((long) ENERGY_STORAGE.getMaxEnergyStored() +
                                connectedEnergyWarehouses().stream().mapToLong(EnergyWarehouseBlockEntity::getEffectiveEnergyCapacity).sum(),
                        Integer.MAX_VALUE);
                case 9 -> tier;
                case 10 -> totalProcesses;
                case 11 -> connectedFarms.stream()
                        .filter(f -> !f.isRemoved() && f.getLevel() == level)
                        .mapToInt(BaseFarmBlockEntity::getTotalFluidAmount)
                        .sum();
                case 12 -> connectedFarms.stream()
                        .filter(f -> !f.isRemoved() && f.getLevel() == level)
                        .mapToInt(BaseFarmBlockEntity::getEffectiveFluidCapacity)
                        .sum();
                case 13 -> autoCollectEnabled ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int pIndex, int pValue) {
            switch (pIndex) {
                case 0 -> progress = pValue;
                case 1 -> maxProgress = pValue;
                case 2 -> verify = pValue;
                case 3 -> maxVerify = pValue;
                case 4 -> hasRedstoneSignal = pValue;
                case 5 -> hasEnoughEnergy = pValue;
            }
        }

        @Override
        public int getCount() {
            return 14;
        }
    };

    // --- Variáveis de Estado ---
    private int progress = 0;
    private int maxProgress = 100;
    private int verify = 0;
    private int maxVerify = 15;
    private int hasRedstoneSignal = 0;
    private int hasEnoughEnergy = 0;

    private final List<BaseFarmBlockEntity> connectedFarms = new ArrayList<>();
    private final Map<BlockPos, FarmInfo> farmInfoMap = new HashMap<>();

    /** Turrets (defesas) bindadas a este manager e prontas para atirar. */
    private final List<TurretBlockEntity> connectedTurrets = new ArrayList<>();
    private final Map<BlockPos, TurretInfo> turretInfoMap = new HashMap<>();

    private int tickCounter = 0;
    private int tier = 1;
    private int totalProcesses = 0;
    private UUID ownerUuid = null;
    private boolean autoCollectEnabled = false;

    // --- Construtor ---
    public FarmManagerBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.FARM_MANAGER_BE.get(), pPos, pBlockState);
    }

    // --- Criação de Storage ---
    private ModEnergyStorage createEnergyStorage() {
        return new ModEnergyStorage(Config.farm_manager_energy_capacity, Config.farm_manager_energy_transfer) {
            @Override
            public void onEnergyChanged() {
                setChanged();
                if (level != null) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 4);
                }
            }
        };
    }

    // --- Getters para Handlers ---
    public IItemHandler getItemHandler(Direction direction) {
        return itemHandler;
    }

    public IEnergyStorage getEnergyStorage(@Nullable Direction direction) {
        return ENERGY_STORAGE;
    }

    public IEnergyStorage getEnergyStorage() {
        return ENERGY_STORAGE;
    }

    public IFluidHandler getFluidStorage(@Nullable Direction direction) {
        return new SourceFluidHandler();
    }

    public IFluidHandler getFluidStorage() {
        return new SourceFluidHandler();
    }

    // --- Métodos Públicos ---
    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.infinity_nexus_farm.farm_manager");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        if (pPlayer instanceof ServerPlayer serverPlayer) {
            TechnologyRegistry.sendSync(serverPlayer);
            PlayerFarmData.sendSync(serverPlayer);
            RecipeUnlockRegistry.sendSync(serverPlayer);
        }
        return new ManagerMenu(pContainerId, pPlayerInventory, this, data, itemHandler);
    }

    // --- NBT ---
    @Override
    protected void saveAdditional(CompoundTag pTag, HolderLookup.Provider registries) {
        try {
            pTag.put("inventory", itemHandler.serializeNBT(registries));
            pTag.putInt("miner.progress", progress);
            pTag.putInt("miner.energy", ENERGY_STORAGE.getEnergyStored());
            pTag.putInt("miner.hasRedstoneSignal", hasRedstoneSignal);
            pTag.putInt("miner.hasEnoughEnergy", hasEnoughEnergy);
            pTag.putInt("manager.tier", tier);
            pTag.putInt("manager.totalProcesses", totalProcesses);
            if (ownerUuid != null) {
                pTag.putUUID("manager.owner", ownerUuid);
            }
            pTag.putBoolean("manager.autoCollect", autoCollectEnabled);
            saveFarmInfoToTag(pTag);
            super.saveAdditional(pTag, registries);
        } catch (Exception e) {
            LOGGER.error("Failed to save FarmManagerBlockEntity data at {}", worldPosition, e);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag pTag, HolderLookup.Provider registries) {
        super.loadAdditional(pTag, registries);
        itemHandler.deserializeNBT(registries, pTag.getCompound("inventory"));
        progress = pTag.getInt("miner.progress");
        ENERGY_STORAGE.setEnergy(pTag.getInt("miner.energy"));
        hasRedstoneSignal = pTag.getInt("miner.hasRedstoneSignal");
        hasEnoughEnergy = pTag.getInt("miner.hasEnoughEnergy");
        tier = Math.max(1, pTag.getInt("manager.tier"));
        totalProcesses = Math.max(0, pTag.getInt("manager.totalProcesses"));
        ownerUuid = pTag.hasUUID("manager.owner") ? pTag.getUUID("manager.owner") : null;
        autoCollectEnabled = pTag.getBoolean("manager.autoCollect");
        loadFarmInfoFromTag(pTag);
    }

    // --- Tick Principal ---
    public void tick(Level pLevel, BlockPos pPos, BlockState pState) {
        if (pLevel.isClientSide) return;

        // Manager destruído por raid: não processa nada até ser restaurado.
        if (isDestroyed()) {
            progress = 0;
            return;
        }

        tickCounter++;

        if (isRedstonePowered(pPos)) {
            progress = 0;
            setChanged(pLevel, pPos, pState);
            return;
        }

        // Scan periódico
        if (tickCounter % ManagerConfig.scan_interval == 0) {
            scanForFarms(pLevel, pPos);
            pLevel.sendBlockUpdated(pPos, pState, pState, 3);
        } else if (tickCounter % 20 == 0) {
            updateFarmInfo();
            pLevel.sendBlockUpdated(pPos, pState, pState, 3);
        }

        // Verifica condições de trabalho
        boolean hasFarms = !connectedFarms.isEmpty();
        boolean hasEnergyGenerator = connectedFarms.stream().anyMatch(f -> f instanceof EnergyGeneratorBlockEntity);
        boolean hasEnergy = ENERGY_STORAGE.getEnergyStored() > 0 ||
                connectedEnergyWarehouses().stream().anyMatch(w -> w.getStatus() && w.getStoredEnergy() > 0);

        boolean working = hasFarms && (hasEnergy || hasEnergyGenerator);

        if (working) {
            progress++;
            if (progress >= maxProgress) {
                progress = 0;
                processFarms();
                autoRouteToWarehouses();
            }
        } else {
            progress = 0;
        }

        setChanged(pLevel, pPos, pState);
    }

    // ==================== ESTADO DESTRUÍDO (RAID) ====================

    /** Manager destruído por raid: bloco permanece no mundo mas desativado. */
    public boolean isDestroyed() {
        if (level == null) {
            return false;
        }
        BlockState state = level.getBlockState(worldPosition);
        return state.getBlock() instanceof FarmBase && state.getValue(FarmBase.DESTROYED);
    }

    @Override
    public boolean isRaidDestroyed() {
        return isDestroyed();
    }

    /**
     * Marca o manager como destruído por raid (state {@code destroyed=true}) sem
     * remover o bloco — nenhum onRemove/drop/evento de quebra. Só desativa.
     */
    public void destroyByRaid() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof FarmBase && !state.getValue(FarmBase.DESTROYED)) {
            level.setBlock(worldPosition, state.setValue(FarmBase.DESTROYED, true), 3);
        }
        progress = 0;
        setChanged();
        level.sendBlockUpdated(worldPosition, state, level.getBlockState(worldPosition), 3);
    }

    // --- Scan e Update de Farms ---
    private void scanForFarms(Level level, BlockPos centerPos) {
        connectedFarms.clear();
        farmInfoMap.clear();
        connectedTurrets.clear();
        turretInfoMap.clear();

        // Máximo de farms de cada tipo que este manager gerencia (definido no
        // datapack farm_type/<id>.json; -1 = ilimitado). Só conta farms BINDADAS.
        Map<ResourceLocation, Integer> remainingPerType = new HashMap<>();
        // Idem para defesas (turret/<id>.json).
        Map<String, Integer> remainingTurretsPerType = new HashMap<>();

        int radius = ManagerConfig.scan_radius;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos checkPos = centerPos.offset(x, 0, z);
                BlockEntity be = level.getBlockEntity(checkPos);
                if (be instanceof BaseFarmBlockEntity farm) {
                    // Farm bindada a OUTRO manager: nem aparece na lista.
                    if (farm.getBoundManagerPos() != null && !farm.isBoundTo(centerPos)) {
                        continue;
                    }
                    FarmType farmType = FarmTypeRegistry.getByBlock(farm.getBlockState().getBlock());
                    if (farmType == null) {
                        continue;
                    }
                    boolean boundToThis = farm.isBoundTo(centerPos);
                    if (boundToThis) {
                        FarmDefinition definition = FarmDefinitionReloadListener.getOrDefault(farmType.id(), farmType.definition());
                        int maxPerManager = definition.maxPerManager();
                        int remaining = remainingPerType.getOrDefault(farmType.id(), maxPerManager);
                        if (maxPerManager >= 0 && remaining <= 0) {
                            continue;
                        }
                        if (maxPerManager >= 0) {
                            remainingPerType.put(farmType.id(), remaining - 1);
                        }
                        connectedFarms.add(farm);
                        // Bindada: exibe o status real (ativo após o bind).
                        if (!farm.isRemoved()) {
                            farmInfoMap.put(farm.getBlockPos(), farm.getFarmInfo());
                        }
                    } else if (!farm.isRemoved()) {
                        // Unbound: aparece na lista para ser ativada, mas não processa.
                        farmInfoMap.put(farm.getBlockPos(), forceStatus(farm.getFarmInfo(), false));
                    }
                } else if (be instanceof TurretBlockEntity turret) {
                    // Defesa bindada a OUTRO manager: nem aparece na lista.
                    if (turret.getBoundManagerPos() != null && !turret.isBoundTo(centerPos)) {
                        continue;
                    }
                    String turretId = turret.getTurretId();
                    if (turretId == null) {
                        continue;
                    }
                    boolean boundToThis = turret.isBoundTo(centerPos);
                    if (boundToThis) {
                        TurretDefinition definition = TurretRegistry.getById(turretId);
                        int maxPerManager = definition != null ? definition.maxPerManager() : -1;
                        int remaining = remainingTurretsPerType.getOrDefault(turretId, maxPerManager);
                        if (maxPerManager >= 0 && remaining <= 0) {
                            continue;
                        }
                        if (maxPerManager >= 0) {
                            remainingTurretsPerType.put(turretId, remaining - 1);
                        }
                        connectedTurrets.add(turret);
                    }
                    // Unbound: aparece na lista para ser ativada, mas não atira.
                    if (!turret.isRaidDestroyed()) {
                        turretInfoMap.put(turret.getBlockPos(), buildTurretInfo(turret));
                    }
                }
            }
        }

        data.set(6, connectedFarms.size());
    }

    /** Monta o {@link TurretInfo} de uma torre para a GUI do manager. */
    private TurretInfo buildTurretInfo(TurretBlockEntity turret) {
        String turretId = turret.getTurretId();
        String name = turretId != null ? turretId : "";
        int range = 16;
        float damage = 5.0F;
        int cooldown = 40;
        if (turretId != null) {
            TurretDefinition def = TurretRegistry.getById(turretId);
            if (def != null) {
                name = def.name();
                range = def.range();
                damage = def.damage();
                cooldown = def.cooldownTicks();
            }
        }
        return new TurretInfo(turretId, name, turret.isBoundTo(worldPosition), turret.getBlockPos(),
                range, damage, cooldown);
    }

    private void updateFarmInfo() {
        Map<BlockPos, FarmInfo> updatedInfo = new HashMap<>();
        for (BaseFarmBlockEntity farm : connectedFarms) {
            if (!farm.isRemoved() && farm.getLevel() == level) {
                updatedInfo.put(farm.getBlockPos(), farm.getFarmInfo());
            }
        }
        farmInfoMap.putAll(updatedInfo);
    }

    /** Retorna uma cópia do {@link FarmInfo} com o status forçado (farm unbound = inativa na GUI). */
    private FarmInfo forceStatus(FarmInfo info, boolean status) {
        return new FarmInfo(
                info.getFarmType(),
                info.getProductionRate(),
                status,
                info.getEnergyPerOperation(),
                info.getPosition(),
                info.getItems(),
                info.getItemsResourcesCapacity(),
                info.getFluids(),
                info.getItemsFluidCapacity(),
                info.getTier(),
                info.getTotalProcesses(),
                info.getLastGen());
    }

    // --- Processamento ---
    private void processFarms() {
        if (connectedFarms.isEmpty()) return;

        // Acumula os tosses de todo o ciclo para enviar UM packet no fim do scan.
        pendingTosses = new ArrayList<>();

        List<BaseFarmBlockEntity> toRemove = new ArrayList<>();
        SourceItemHandler sourceHandler = new SourceItemHandler(itemHandler);
        IFluidHandler fluidSource = new SourceFluidHandler();
        IEnergyStorage energySource = new SourceEnergyHandler(ENERGY_STORAGE);
        Set<String> unlockedRecipes = getOwnerUnlockedRecipes();

        for (BaseFarmBlockEntity farm : connectedFarms) {
            if (farm.isRemoved() || farm.getLevel() != level) {
                toRemove.add(farm);
                continue;
            }
            if (farm.isDestroyed()) {
                continue;
            }

            String selId = farm.getSelectedRecipeId();
            boolean recipeUnlocked = (unlockedRecipes == null || selId == null ||
                    RecipeUnlockRegistry.getById(selId) == null ||
                    unlockedRecipes.contains(selId));

            boolean isWarehouse = farm instanceof WarehouseBlockEntity ||
                    farm instanceof FluidWarehouseBlockEntity ||
                    farm instanceof EnergyWarehouseBlockEntity;

            if (recipeUnlocked && !isWarehouse && farm.canProcess(sourceHandler, energySource, fluidSource)) {
                FarmResult result = farm.process(sourceHandler, energySource, fluidSource);
                if (result.isSuccess()) {
                    if (totalProcesses < Integer.MAX_VALUE) {
                        totalProcesses++;
                    }
                    farmInfoMap.put(farm.getBlockPos(), farm.getFarmInfo());
                }

                totalProcesses += farm.drainCatchUp(sourceHandler, energySource, fluidSource, ManagerConfig.catch_up_per_cycle);
                if (totalProcesses > Integer.MAX_VALUE) {
                    totalProcesses = Integer.MAX_VALUE;
                }

                if (farmInfoMap.containsKey(farm.getBlockPos())) {
                    farmInfoMap.put(farm.getBlockPos(), farm.getFarmInfo());
                }
            }
        }

        connectedFarms.removeAll(toRemove);
        sourceHandler.purgeEmpty();
        flushPendingTosses();
    }

    // --- Conexão com Warehouses ---
    public List<WarehouseBlockEntity> connectedItemWarehouses() {
        return connectedFarms.stream()
                .filter(f -> f instanceof WarehouseBlockEntity && !f.isRemoved() && f.getLevel() == level)
                .map(f -> (WarehouseBlockEntity) f)
                .toList();
    }

    public List<FluidWarehouseBlockEntity> connectedFluidWarehouses() {
        return connectedFarms.stream()
                .filter(f -> f instanceof FluidWarehouseBlockEntity && !f.isRemoved() && f.getLevel() == level)
                .map(f -> (FluidWarehouseBlockEntity) f)
                .toList();
    }

    public List<EnergyWarehouseBlockEntity> connectedEnergyWarehouses() {
        return connectedFarms.stream()
                .filter(f -> f instanceof EnergyWarehouseBlockEntity && !f.isRemoved() && f.getLevel() == level)
                .map(f -> (EnergyWarehouseBlockEntity) f)
                .toList();
    }

    // --- Owner e Tech ---
    private boolean ownerHasTech(String techId) {
        if (ownerUuid == null || level == null || level.isClientSide) {
            return false;
        }
        Player owner = level.getPlayerByUUID(ownerUuid);
        return owner != null && PlayerFarmData.isTechUnlocked(owner, techId);
    }

    public void setOwner(UUID uuid) {
        this.ownerUuid = uuid;
        setChanged();
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    private Set<String> getOwnerUnlockedRecipes() {
        if (ownerUuid == null || level == null || level.isClientSide) {
            return null;
        }
        Player owner = level.getPlayerByUUID(ownerUuid);
        return owner == null ? Set.of() : PlayerFarmData.getUnlockedRecipes(owner);
    }

    // --- Depósito em Warehouses ---
    public boolean depositFarmToWarehouses(BlockPos farmPos) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (!(be instanceof BaseFarmBlockEntity farm)) return false;

        if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity ||
                farm instanceof EnergyWarehouseBlockEntity) {
            return false;
        }

        List<ItemStack> displayItems = pickDisplayItems(farm);
        boolean moved = false;

        for (WarehouseBlockEntity warehouse : connectedItemWarehouses()) {
            if (warehouse.depositFrom(farm)) {
                notifyTransferToWarehouse(farmPos, warehouse.getBlockPos(), displayItems);
                warehouse.setChanged();
                farm.setChanged();
                level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                moved = true;
            }
        }

        for (FluidWarehouseBlockEntity warehouse : connectedFluidWarehouses()) {
            if (warehouse.depositFluidFrom(farm)) {
                notifyTransferToWarehouse(farmPos, warehouse.getBlockPos(), displayItems);
                warehouse.setChanged();
                farm.setChanged();
                level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                moved = true;
            }
        }

        return moved;
    }

    public boolean depositFarmToManagerInventory(BlockPos farmPos) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (!(be instanceof BaseFarmBlockEntity farm)) return false;

        if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity ||
                farm instanceof EnergyWarehouseBlockEntity) {
            return false;
        }

        List<ItemStack> displayItems = pickDisplayItems(farm);
        boolean moved = farm.exportVirtualResources(itemHandler);
        if (moved) {
            notifyTransferToManager(farm, farmPos, displayItems);
            setChanged();
            level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
        }
        return moved;
    }

    // --- Munição de Defesas ---

    /**
     * Consome UMA unidade do item informado da pool do manager (munição de
     * defesas). Ordem de consumo: inventário real do manager → warehouses de
     * itens conectados → storage virtual das farms conectadas. Retorna true se
     * conseguiu obter a munição.
     */
    public boolean consumeAmmo(ItemStack ammo) {
        if (level == null || level.isClientSide) {
            return false;
        }
        if (ammo == null || ammo.isEmpty()) {
            return true;
        }

        // 1. Inventário real do manager
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, ammo)) {
                ItemStack extracted = itemHandler.extractItem(i, 1, false);
                if (!extracted.isEmpty()) {
                    setChanged();
                    return true;
                }
            }
        }

        // 2. Warehouses de itens conectados
        for (WarehouseBlockEntity wh : connectedItemWarehouses()) {
            for (int i = wh.getItemList().size() - 1; i >= 0; i--) {
                ItemStack stack = wh.getItemList().get(i);
                if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, ammo)) {
                    stack.shrink(1);
                    wh.getItemList().removeIf(ItemStack::isEmpty);
                    wh.setChanged();
                    return true;
                }
            }
        }

        // 3. Storage virtual das farms conectadas (não-warehouse)
        for (BaseFarmBlockEntity farm : connectedFarms) {
            if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity ||
                    farm instanceof EnergyWarehouseBlockEntity) {
                continue;
            }
            for (int i = farm.getItemList().size() - 1; i >= 0; i--) {
                ItemStack stack = farm.getItemList().get(i);
                if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, ammo)) {
                    stack.shrink(1);
                    farm.getItemList().removeIf(ItemStack::isEmpty);
                    farm.setChanged();
                    return true;
                }
            }
        }

        return false;
    }

    // --- Auto Route ---
    private void autoRouteToWarehouses() {
        if (!autoCollectEnabled || !ownerHasTech(TECH_AUTO_COLLECT)) return;

        List<WarehouseBlockEntity> warehouses = connectedItemWarehouses();
        List<FluidWarehouseBlockEntity> fluidWarehouses = connectedFluidWarehouses();
        List<EnergyWarehouseBlockEntity> energyWarehouses = connectedEnergyWarehouses();

        // Itens e Fluidos
        if (!warehouses.isEmpty() || !fluidWarehouses.isEmpty()) {
            for (BaseFarmBlockEntity farm : connectedFarms) {
                if (farm.isRemoved() || farm.getLevel() != level) continue;
                if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity ||
                        farm instanceof EnergyWarehouseBlockEntity) continue;

                List<ItemStack> displayItems = pickDisplayItems(farm);

                for (WarehouseBlockEntity warehouse : warehouses) {
                    if (warehouse.depositFrom(farm)) {
                        notifyTransferToWarehouse(farm.getBlockPos(), warehouse.getBlockPos(), displayItems);
                        warehouse.setChanged();
                        farm.setChanged();
                        level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                    }
                }

                for (FluidWarehouseBlockEntity warehouse : fluidWarehouses) {
                    if (warehouse.depositFluidFrom(farm)) {
                        notifyTransferToWarehouse(farm.getBlockPos(), warehouse.getBlockPos(), displayItems);
                        warehouse.setChanged();
                        farm.setChanged();
                        level.sendBlockUpdated(farm.getBlockPos(), farm.getBlockState(), farm.getBlockState(), 3);
                    }
                }
            }
        }

        // Energia
        if (!energyWarehouses.isEmpty() && ENERGY_STORAGE.getEnergyStored() > 0) {
            for (EnergyWarehouseBlockEntity warehouse : energyWarehouses) {
                if (ENERGY_STORAGE.getEnergyStored() <= 0) break;
                int available = ENERGY_STORAGE.getEnergyStored();
                int accepted = warehouse.receiveEnergy(available, false);
                if (accepted > 0) {
                    ENERGY_STORAGE.extractEnergy(accepted, false);
                }
            }
        }
    }

    // --- Auto Collect ---
    public boolean isAutoCollectEnabled() {
        return autoCollectEnabled;
    }

    public void setAutoCollectEnabled(boolean enabled) {
        this.autoCollectEnabled = enabled;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void toggleAutoCollect() {
        setAutoCollectEnabled(!autoCollectEnabled);
    }

    public int collectFarm(BlockPos farmPos, ServerPlayer player) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (!(be instanceof BaseFarmBlockEntity farm)) return 0;
        if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity ||
                farm instanceof EnergyWarehouseBlockEntity) return 0;

        int before = farm.getTotalItemCount() + farm.getTotalFluidAmount();
        List<ItemStack> displayItems = pickDisplayItems(farm);
        depositFarmToWarehouses(farmPos);

        if (player != null) {
            farm.collectItemsAsPlayer(player);
        }

        notifyTransferToManager(farm, farmPos, displayItems);

        level.sendBlockUpdated(farmPos, farm.getBlockState(), farm.getBlockState(), 3);
        return before - farm.getTotalItemCount() - farm.getTotalFluidAmount();
    }

    /**
     * Itens representativos para a animação de transferência: TODOS os tipos do
     * storage virtual (o último gerado quando a farm está vazia, ex.: energia),
     * capturados antes do storage ser esvaziado.
     */
    private static List<ItemStack> pickDisplayItems(BaseFarmBlockEntity farm) {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : farm.getItemList()) {
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        if (items.isEmpty()) {
            ItemStack lastGen = farm.getLastGen();
            if (!lastGen.isEmpty()) {
                items.add(lastGen);
            }
        }
        return items;
    }

    /**
     * Dispara a animação visual (cliente) dos itens saindo da farm em direção
     * ao manager quando a produção é depositada/coletada.
     */
    private void notifyTransferToManager(BaseFarmBlockEntity farm, BlockPos farmPos, List<ItemStack> displayItems) {
        if (level instanceof ServerLevel serverLevel && !displayItems.isEmpty()) {
            FarmItemTransferPacket.sendToNearby(serverLevel, farmPos, worldPosition, displayItems);
        }
    }

    /**
     * Dispara a animação visual (cliente) dos itens saindo da farm em direção a
     * um warehouse (depósito manual ou autocoleta).
     */
    private void notifyTransferToWarehouse(BlockPos farmPos, BlockPos warehousePos, List<ItemStack> displayItems) {
        if (level instanceof ServerLevel serverLevel && !displayItems.isEmpty()) {
            FarmItemTransferPacket.sendToNearby(serverLevel, farmPos, warehousePos, displayItems);
        }
    }

    /**
     * Localiza de onde um input consumido realmente veio: inventário real do
     * manager, warehouse ou outra farm (com a tech farm_sharing). Usado para a
     * animação de consumo sair da origem correta, não só do manager.
     */
    public BlockPos locateInputSource(ItemStack stack) {
        SourceItemHandler handler = new SourceItemHandler(itemHandler);
        return handler.locateSourceFor(stack);
    }

    /**
     * Registra um toss visual. Durante o scan ({@link #processFarms}) o toss é
     * acumulado em {@link #pendingTosses} e enviado em UM packet no fim; fora do
     * scan (depósito/coleta por ação do jogador) envia imediatamente.
     */
    public void addToss(BlockPos from, BlockPos to, ItemStack item) {
        if (from == null || to == null || item == null || item.isEmpty() || level == null) {
            return;
        }
        FarmItemTransferPacket.TossEntry entry = new FarmItemTransferPacket.TossEntry(
                from,
                to,
                BuiltInRegistries.ITEM.getKey(item.getItem()),
                Math.min(item.getCount(), 8)
        );
        if (pendingTosses != null) {
            pendingTosses.add(entry);
        } else if (level instanceof ServerLevel serverLevel) {
            FarmItemTransferPacket.sendBatch(serverLevel, List.of(entry));
        }
    }

    /**
     * Envia o lote acumulado no scan em UM packet (se houver).
     */
    private void flushPendingTosses() {
        if (pendingTosses == null || pendingTosses.isEmpty()) {
            pendingTosses = null;
            return;
        }
        if (level instanceof ServerLevel serverLevel) {
            FarmItemTransferPacket.sendBatch(serverLevel, pendingTosses);
        }
        pendingTosses = null;
    }

    // --- Upgrade/Downgrade de Farms ---
    public void upgradeFarmTier(BlockPos farmPos) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            if (farm.upgradeTier() && level instanceof ServerLevel serverLevel) {
                LevelUpEffect.spawn(serverLevel, farmPos);
            }
            farm.setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void downgradeFarmTier(BlockPos farmPos) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (be instanceof BaseFarmBlockEntity farm) {
            farm.downgradeTier();
            farm.setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void toggleFarmStatus(BlockPos farmPos) {
        BlockEntity be = level.getBlockEntity(farmPos);
        if (!(be instanceof BaseFarmBlockEntity farm)) return;

        if (farm.isBoundTo(worldPosition)) {
            // Desativar = unbind: a farm deixa de pertencer a este manager.
            farm.setBoundManagerPos(null);
            farm.setStatus(false);
            farm.setChanged();
        } else if (farm.getBoundManagerPos() == null) {
            // Ativar = bind. Verifica dono e limite de tipo antes de vincular.
            if (!canBindMachine(farm.getOwnerUuid())) {
                if (level.getPlayerByUUID(ownerUuid) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("message.farm.bind_owner_mismatch"));
                }
                return;
            }
            FarmType farmType = FarmTypeRegistry.getByBlock(farm.getBlockState().getBlock());
            if (farmType != null) {
                FarmDefinition definition = FarmDefinitionReloadListener.getOrDefault(farmType.id(), farmType.definition());
                int max = definition.maxPerManager();
                long boundOfType = connectedFarms.stream()
                        .filter(f -> f.getBlockState().getBlock() == farm.getBlockState().getBlock())
                        .count();
                if (max >= 0 && boundOfType >= max) {
                    if (level.getPlayerByUUID(ownerUuid) instanceof ServerPlayer p) {
                        p.sendSystemMessage(Component.translatable("message.farm.bind_limit_reached"));
                    }
                    return;
                }
            }
            farm.setBoundManagerPos(worldPosition);
            farm.setStatus(true);
            farm.setChanged();
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Liga/desliga uma defesa (turret): bind/unbind como nas farms. */
    public void toggleTurretStatus(BlockPos turretPos) {
        BlockEntity be = level.getBlockEntity(turretPos);
        if (!(be instanceof TurretBlockEntity turret)) return;

        if (turret.isBoundTo(worldPosition)) {
            turret.setBoundManagerPos(null);
            turret.setChanged();
        } else if (turret.getBoundManagerPos() == null) {
            if (!canBindMachine(turret.getOwnerUuid())) {
                if (level.getPlayerByUUID(ownerUuid) instanceof ServerPlayer p) {
                    p.sendSystemMessage(Component.translatable("message.farm.bind_owner_mismatch"));
                }
                return;
            }
            String turretId = turret.getTurretId();
            if (turretId != null) {
                TurretDefinition def = TurretRegistry.getById(turretId);
                int max = def != null ? def.maxPerManager() : -1;
                long boundOfType = connectedTurrets.stream()
                        .filter(t -> turretId.equals(t.getTurretId()))
                        .count();
                if (max >= 0 && boundOfType >= max) {
                    if (level.getPlayerByUUID(ownerUuid) instanceof ServerPlayer p) {
                        p.sendSystemMessage(Component.translatable("message.farm.bind_limit_reached"));
                    }
                    return;
                }
            }
            turret.setBoundManagerPos(worldPosition);
            turret.setChanged();
        }
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /**
     * Verifica se uma máquina (farm/turret) pode ser bindada a este manager:
     * o dono que colocou a máquina deve ser o mesmo dono do manager.
     */
    private boolean canBindMachine(UUID machineOwner) {
        if (ownerUuid == null) {
            return true;
        }
        return machineOwner == null || ownerUuid.equals(machineOwner);
    }

    // --- Gerenciamento do Manager ---
    public int getMachineLevel() {
        return 0;
    }

    public int getProcessCycleTicks() {
        return Math.max(1, maxProgress);
    }

    public int getTier() {
        return tier;
    }

    public int getTotalProcesses() {
        return totalProcesses;
    }

    public void setTier(int tier) {
        this.tier = Math.max(1, tier);
        setChanged();
    }

    public void setTotalProcesses(int totalProcesses) {
        this.totalProcesses = Math.max(0, totalProcesses);
        setChanged();
    }

    public void setEnergy(int energy) {
        ENERGY_STORAGE.setEnergy(energy);
        setChanged();
    }

    // --- Upgrade do Manager ---
    public int getTierThreshold(int tier) {
        return ManagerConfig.getThresholdForTier(tier);
    }

    public boolean canUpgradeTier() {
        return totalProcesses >= getTierThreshold(tier + 1);
    }

    public boolean upgradeTier() {
        if (!canUpgradeTier()) return false;

        tier++;
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            if (level instanceof ServerLevel serverLevel) {
                LevelUpEffect.spawn(serverLevel, worldPosition);
            }
        }

        return true;
    }

    // --- Leitura/Escrita em Item ---
    public void writeManagerDataToItem(ItemStack stack) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = root.contains(ITEM_DATA_KEY, 10) ? root.getCompound(ITEM_DATA_KEY) : new CompoundTag();

        data.putInt("tier", tier);
        data.putInt("totalProcesses", totalProcesses);
        data.putInt("energy", ENERGY_STORAGE.getEnergyStored());

        root.put(ITEM_DATA_KEY, data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public void readManagerDataFromItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (root.contains(ITEM_DATA_KEY, 10)) {
            CompoundTag data = root.getCompound(ITEM_DATA_KEY);
            tier = Math.max(1, data.getInt("tier"));
            totalProcesses = Math.max(0, data.getInt("totalProcesses"));
            ENERGY_STORAGE.setEnergy(Math.max(0, data.getInt("energy")));
            setChanged();
        }
    }

    // --- Tecnologias e Receitas ---
    public boolean unlockTech(Player player, String techId) {
        if (PlayerFarmData.isTechUnlocked(player, techId)) {
            player.sendSystemMessage(Component.translatable("message.farm.already_unlocked"));
            return false;
        }

        Technology tech = TechnologyRegistry.getById(techId);
        if (tech == null) {
            player.sendSystemMessage(Component.translatable("message.farm.tech_not_found", techId));
            return false;
        }

        if (tier < tech.requiredTier()) {
            player.sendSystemMessage(Component.translatable("message.farm.requires_tier", tech.requiredTier()));
            return false;
        }

        int techEra = EraRegistry.getEraIndex(tech.era());
        if (techEra > PlayerFarmData.getEraIndex(player)) {
            player.sendSystemMessage(Component.translatable("message.farm.era_locked", EraRegistry.getEraName(techEra)));
            return false;
        }

        for (String reqId : tech.requires()) {
            if (!PlayerFarmData.isTechUnlocked(player, reqId)) {
                Technology req = TechnologyRegistry.getById(reqId);
                player.sendSystemMessage(Component.translatable("message.farm.requires_first",
                        req != null ? req.name() : reqId));
                return false;
            }
        }

        if (!hasResources(player, tech.unlockCost(), tech.unlockResources())) {
            player.sendSystemMessage(Component.translatable("message.farm.unlock_insufficient"));
            return false;
        }

        consumeResources(player, tech.unlockCost(), tech.unlockResources());
        PlayerFarmData.unlockTech(player, techId);
        player.sendSystemMessage(Component.translatable("message.farm.tech_unlocked", tech.name()));
        this.maybeTriggerRaid(player, tech.raidChance(), tech.raidId());
        return true;
    }

    public boolean buyTech(Player player, String techId) {
        if (!PlayerFarmData.isTechUnlocked(player, techId)) {
            player.sendSystemMessage(Component.translatable("message.farm.unlock_before_buy"));
            return false;
        }

        Technology tech = TechnologyRegistry.getById(techId);
        if (tech == null) {
            player.sendSystemMessage(Component.translatable("message.farm.tech_not_found", techId));
            return false;
        }

        // Tecnologias com repurchaseAble > 0 (ou -1/true = ilimitado) permitem
        // recomprar a máquina/incursão; o limite é controlado por canPurchase.
        int purchases = PlayerFarmData.getTechPurchaseCount(player, techId);
        if (purchases > 0 && !tech.canPurchase(purchases)) {
            player.sendSystemMessage(Component.translatable("message.farm.tech_already_bought"));
            return false;
        }

        if (!hasResources(player, tech.buyCost(), tech.buyResources())) {
            player.sendSystemMessage(Component.translatable("message.farm.buy_insufficient"));
            return false;
        }

        consumeResources(player, tech.buyCost(), tech.buyResources());
        PlayerFarmData.buyTech(player, techId);

        for (ItemStack reward : tech.getEffectiveRewards()) {
            ItemStack stack = reward.copy();
            if (!stack.isEmpty()) {
                if (!player.addItem(stack)) {
                    player.drop(stack, false);
                }
            }
        }

        player.sendSystemMessage(Component.translatable("message.farm.machine_bought"));
        return true;
    }

    public boolean unlockRecipe(Player player, String recipeId) {
        if (PlayerFarmData.isRecipeUnlocked(player, recipeId)) {
            player.sendSystemMessage(Component.translatable("message.farm.recipe_already_unlocked"));
            return false;
        }

        RecipeUnlock unlock = RecipeUnlockRegistry.getById(recipeId);
        if (unlock == null) {
            player.sendSystemMessage(Component.translatable("message.farm.recipe_not_found", recipeId));
            return false;
        }

        if (tier < unlock.requiredTier()) {
            player.sendSystemMessage(Component.translatable("message.farm.requires_tier", unlock.requiredTier()));
            return false;
        }

        int unlockEra = EraRegistry.getEraIndex(unlock.era());
        if (unlockEra > PlayerFarmData.getEraIndex(player)) {
            player.sendSystemMessage(Component.translatable("message.farm.era_locked", EraRegistry.getEraName(unlockEra)));
            return false;
        }

        for (String reqId : unlock.requires()) {
            boolean isTechReq = TechnologyRegistry.getById(reqId) != null;
            boolean hasReq = isTechReq ? PlayerFarmData.isTechUnlocked(player, reqId) :
                    PlayerFarmData.isRecipeUnlocked(player, reqId);

            if (!hasReq) {
                String reqName;
                if (isTechReq) {
                    Technology req = TechnologyRegistry.getById(reqId);
                    reqName = req != null ? req.name() : reqId;
                } else {
                    RecipeUnlock req = RecipeUnlockRegistry.getById(reqId);
                    reqName = req != null ? req.name() : reqId;
                }
                player.sendSystemMessage(Component.translatable("message.farm.requires_first", reqName));
                return false;
            }
        }

        if (!hasResources(player, unlock.unlockCost(), unlock.unlockResources())) {
            player.sendSystemMessage(Component.translatable("message.farm.unlock_insufficient"));
            return false;
        }

        consumeResources(player, unlock.unlockCost(), unlock.unlockResources());
        PlayerFarmData.unlockRecipe(player, recipeId);
        player.sendSystemMessage(Component.translatable("message.farm.recipe_unlocked", recipeId));
        this.maybeTriggerRaid(player, unlock.raidChance(), unlock.raidId());
        return true;
    }

    /**
     * Rola a chance configurada ({@code raidChance} 0..1) de desencadear uma
     * raid no manager ao desbloquear uma tecnologia/receita. A raid é centrada
     * NESTE manager (uma por manager; várias raids podem ocorrer ao mesmo tempo
     * em managers diferentes).
     */
    private void maybeTriggerRaid(Player player, double chance, String raidId) {
        if (chance <= 0.0) {
            return;
        }
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean triggered = RaidManager.tryTriggerOnUnlock(serverLevel, this.worldPosition, player.getUUID(), chance, raidId);
        if (triggered) {
            player.sendSystemMessage(Component.translatable("message.farm.raid_triggered"));
        }
    }

    // --- Recursos (Warehouse/Player/Inventory) ---
    private boolean hasResources(Player player, List<ItemStack> costs, List<ItemStack> resources) {
        List<ItemStack> all = new ArrayList<>();
        if (costs != null) all.addAll(costs);
        if (resources != null) all.addAll(resources);

        for (ItemStack cost : all) {
            if (cost == null || cost.isEmpty()) continue;
            String itemId = cost.getItemHolder().getRegisteredName();
            int owned = getWarehouseAmount(itemId) + getPlayerDataAmount(player, itemId) + getInventoryAmount(player, itemId);
            if (owned < cost.getCount()) {
                return false;
            }
        }
        return true;
    }

    private void consumeResources(Player player, List<ItemStack> costs, List<ItemStack> resources) {
        List<ItemStack> all = new ArrayList<>();
        if (costs != null) all.addAll(costs);
        if (resources != null) all.addAll(resources);

        for (ItemStack cost : all) {
            if (cost == null || cost.isEmpty()) continue;
            String itemId = cost.getItemHolder().getRegisteredName();
            int remaining = cost.getCount();

            remaining = consumeFromWarehouses(itemId, remaining);
            if (remaining > 0) {
                remaining = consumeFromPlayerData(player, itemId, remaining);
            }
            if (remaining > 0) {
                consumeFromInventory(player, itemId, remaining);
            }
        }
    }

    private int getWarehouseAmount(String itemId) {
        int total = 0;
        for (BaseFarmBlockEntity farm : connectedFarms) {
            if (farm instanceof WarehouseBlockEntity warehouse) {
                for (ItemStack stack : warehouse.getItemList()) {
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

        for (BaseFarmBlockEntity farm : connectedFarms) {
            if (remaining <= 0) break;

            if (farm instanceof WarehouseBlockEntity warehouse) {
                List<ItemStack> items = warehouse.getItemList();
                for (int i = items.size() - 1; i >= 0 && remaining > 0; i--) {
                    ItemStack stack = items.get(i);
                    if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                        int toRemove = Math.min(remaining, stack.getCount());
                        stack.shrink(toRemove);
                        remaining -= toRemove;
                        if (stack.isEmpty()) {
                            items.remove(i);
                        }
                    }
                }
                warehouse.setChanged();
            }
        }

        return remaining;
    }

    private static int getPlayerDataAmount(Player player, String itemId) {
        return PlayerFarmData.getItems(player).stream()
                .filter(e -> e.itemId().equals(itemId))
                .mapToInt(PlayerFarmData.ItemEntry::amount)
                .sum();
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
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeFromInventory(Player player, String itemId, int amount) {
        int remaining = amount;
        Inventory inv = player.getInventory();

        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItemHolder().getRegisteredName().equals(itemId)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
            }
        }
    }

    // --- Redstone ---
    private boolean isRedstonePowered(BlockPos pPos) {
        return level.hasNeighborSignal(pPos);
    }

    // --- Farm Info ---
    public List<FarmInfo> getFarmInfoList() {
        return new ArrayList<>(farmInfoMap.values());
    }

    public boolean isFarmConnected(BlockPos pos) {
        return farmInfoMap.containsKey(pos);
    }

    /** Defesas na área de scan (bindadas ou disponíveis para ativação). */
    public List<TurretInfo> getTurretInfoList() {
        return new ArrayList<>(turretInfoMap.values());
    }

    public boolean isTurretConnected(BlockPos pos) {
        return turretInfoMap.containsKey(pos);
    }

    /** Indica se a farm na posição está bindada a este manager. */
    public boolean isFarmBound(BlockPos pos) {
        BlockEntity be = level != null ? level.getBlockEntity(pos) : null;
        return be instanceof BaseFarmBlockEntity farm && farm.isBoundTo(worldPosition);
    }

    // --- Network ---
    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
        super.onDataPacket(net, pkt, lookupProvider);
        loadFarmInfoFromTag(pkt.getTag());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveFarmInfoToTag(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        loadFarmInfoFromTag(tag);
    }

    // --- NBT de Farm Info ---
    private void saveFarmInfoToTag(CompoundTag tag) {
        CompoundTag farmInfoTag = new CompoundTag();
        int index = 0;

        for (Map.Entry<BlockPos, FarmInfo> entry : farmInfoMap.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            BlockPos pos = entry.getKey();
            FarmInfo info = entry.getValue();

            // Posição
            CompoundTag posTag = new CompoundTag();
            posTag.putInt("x", pos.getX());
            posTag.putInt("y", pos.getY());
            posTag.putInt("z", pos.getZ());
            entryTag.put("pos", posTag);

            // Dados básicos
            entryTag.putString("name", info.getFarmType());
            entryTag.putDouble("amount", info.getProductionRate());
            entryTag.putBoolean("status", info.getStatus());
            entryTag.putInt("energy", info.getEnergyPerOperation());
            entryTag.putInt("tier", info.getTier());
            entryTag.putInt("totalProcesses", info.getTotalProcesses());

            // Itens
            int itemCount = info.getItemsResources() != null ?
                    info.getItemsResources().stream().filter(s -> s != null && !s.isEmpty()).mapToInt(ItemStack::getCount).sum() : 0;
            entryTag.putInt("itemCount", itemCount);
            entryTag.putInt("resourceItemCapacity", info.getItemsResourcesCapacity());

            ListTag resourcesTag = new ListTag();
            if (info.getItemsResources() != null) {
                for (ItemStack stack : info.getItemsResources()) {
                    if (stack != null && !stack.isEmpty()) {
                        CompoundTag stackTag = new CompoundTag();
                        stack.getItemHolder().unwrapKey().ifPresent(k -> stackTag.putString("id", k.location().toString()));
                        stackTag.putInt("count", stack.getCount());
                        resourcesTag.add(stackTag);
                    }
                }
            }
            entryTag.put("resources", resourcesTag);

            // Fluidos
            int fluidCount = info.getFluidsResources() != null ? info.getFluidsResources().size() : 0;
            entryTag.putInt("fluidCount", fluidCount);
            entryTag.putInt("resourceFluidCapacity", info.getItemsFluidCapacity());

            // Última geração
            CompoundTag lastGenTag = new CompoundTag();
            ItemStack lastGen = info.getLastGen();
            if (lastGen != null && !lastGen.isEmpty()) {
                lastGen.getItemHolder().unwrapKey().ifPresent(k -> lastGenTag.putString("id", k.location().toString()));
                lastGenTag.putInt("count", lastGen.getCount());
            }
            entryTag.put("lastGen", lastGenTag);

            farmInfoTag.put("farm_" + index, entryTag);
            index++;
        }

        tag.put("farmInfoMap", farmInfoTag);
        tag.putInt("farmCount", index);
        tag.putInt("managerTier", tier);
        tag.putInt("managerProcesses", totalProcesses);

        // Defesas (turrets) — para a GUI exibir a aba Defenses.
        CompoundTag turretInfoTag = new CompoundTag();
        int tIndex = 0;
        for (Map.Entry<BlockPos, TurretInfo> entry : turretInfoMap.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            CompoundTag posTag = new CompoundTag();
            posTag.putInt("x", entry.getKey().getX());
            posTag.putInt("y", entry.getKey().getY());
            posTag.putInt("z", entry.getKey().getZ());
            entryTag.put("pos", posTag);
            entryTag.putString("turretId", entry.getValue().getTurretId());
            entryTag.putString("name", entry.getValue().getName());
            entryTag.putBoolean("bound", entry.getValue().isBound());
            entryTag.putInt("range", entry.getValue().getRange());
            entryTag.putFloat("damage", entry.getValue().getDamage());
            entryTag.putInt("cooldown", entry.getValue().getCooldownTicks());
            turretInfoTag.put("turret_" + tIndex, entryTag);
            tIndex++;
        }
        tag.put("turretInfoMap", turretInfoTag);
        tag.putInt("turretCount", tIndex);
    }

    private void loadFarmInfoFromTag(CompoundTag tag) {
        if (tag == null) return;

        tier = Math.max(1, tag.getInt("managerTier"));
        totalProcesses = Math.max(0, tag.getInt("managerProcesses"));

        CompoundTag farmInfoTag = tag.getCompound("farmInfoMap");
        int count = tag.getInt("farmCount");
        farmInfoMap.clear();

        for (int i = 0; i < count; i++) {
            CompoundTag entryTag = farmInfoTag.getCompound("farm_" + i);
            if (entryTag.isEmpty()) continue;

            // Posição
            CompoundTag posTag = entryTag.getCompound("pos");
            BlockPos pos = new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z"));

            // Itens
            List<ItemStack> resources = new ArrayList<>();
            if (entryTag.contains("resources", 9)) {
                ListTag resourcesTag = entryTag.getList("resources", 10);
                for (int j = 0; j < resourcesTag.size(); j++) {
                    CompoundTag stackTag = resourcesTag.getCompound(j);
                    String itemId = stackTag.getString("id");
                    int stackCount = stackTag.getInt("count");
                    if (!itemId.isEmpty() && stackCount > 0) {
                        ResourceLocation loc = ResourceLocation.tryParse(itemId);
                        if (loc != null) {
                            BuiltInRegistries.ITEM.getOptional(loc).ifPresent(item ->
                                    resources.add(new ItemStack(item, stackCount)));
                        }
                    }
                }
            }

            // Fluidos
            int fluidCount = entryTag.getInt("fluidCount");
            List<FluidStack> fluids = new ArrayList<>();
            for (int f = 0; f < fluidCount; f++) {
                fluids.add(FluidStack.EMPTY);
            }

            // Última geração
            AtomicReference<ItemStack> lastGen = new AtomicReference<>(ItemStack.EMPTY);
            if (entryTag.contains("lastGen", 10)) {
                CompoundTag lastGenTag = entryTag.getCompound("lastGen");
                String itemId = lastGenTag.getString("id");
                int count_ = lastGenTag.getInt("count");
                if (!itemId.isEmpty() && count_ > 0) {
                    ResourceLocation loc = ResourceLocation.tryParse(itemId);
                    if (loc != null) {
                        BuiltInRegistries.ITEM.getOptional(loc).ifPresent(item ->
                                lastGen.set(new ItemStack(item, count_)));
                    }
                }
            }

            FarmInfo info = new FarmInfo(
                    entryTag.getString("name"),
                    entryTag.getDouble("amount"),
                    entryTag.getBoolean("status"),
                    entryTag.getInt("energy"),
                    pos,
                    resources,
                    entryTag.getInt("resourceItemCapacity"),
                    fluids,
                    entryTag.getInt("resourceFluidCapacity"),
                    Math.max(1, entryTag.getInt("tier")),
                    entryTag.getInt("totalProcesses"),
                    lastGen.get()
            );

            farmInfoMap.put(pos, info);
        }

        // Defesas (turrets)
        turretInfoMap.clear();
        CompoundTag turretInfoTag = tag.getCompound("turretInfoMap");
        int tCount = tag.getInt("turretCount");
        for (int i = 0; i < tCount; i++) {
            CompoundTag entryTag = turretInfoTag.getCompound("turret_" + i);
            if (entryTag.isEmpty()) continue;
            CompoundTag posTag = entryTag.getCompound("pos");
            BlockPos pos = new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z"));
            turretInfoMap.put(pos, new TurretInfo(
                    entryTag.getString("turretId"),
                    entryTag.getString("name"),
                    entryTag.getBoolean("bound"),
                    pos,
                    entryTag.getInt("range"),
                    entryTag.getFloat("damage"),
                    entryTag.getInt("cooldown")));
        }
    }

    // --- Inner Classes ---

    /**
     * SourceItemHandler - Combina o inventário real do manager com o conteúdo virtual
     * dos warehouses e farms conectados (se tech farm_sharing estiver desbloqueada).
     */
    private class SourceItemHandler implements IItemHandler {
        private final IItemHandler real;
        private final boolean includeFarms = FarmManagerBlockEntity.this.ownerHasTech(TECH_FARM_SHARING);

        private SourceItemHandler(IItemHandler real) {
            this.real = real;
        }

        private List<WarehouseBlockEntity> warehouses() {
            return connectedFarms.stream()
                    .filter(f -> f instanceof WarehouseBlockEntity && !f.isRemoved() && f.getLevel() == level)
                    .map(f -> (WarehouseBlockEntity) f)
                    .toList();
        }

        private List<BaseFarmBlockEntity> otherFarms() {
            return connectedFarms.stream()
                    .filter(f -> f instanceof BaseFarmBlockEntity &&
                            !(f instanceof WarehouseBlockEntity) &&
                            !(f instanceof FluidWarehouseBlockEntity) &&
                            !f.isRemoved() &&
                            f.getLevel() == level &&
                            f.getTotalItemCount() > 0)
                    .toList();
        }

        private List<ItemStack> flat() {
            List<ItemStack> out = new ArrayList<>();

            for (WarehouseBlockEntity wh : warehouses()) {
                for (ItemStack stack : wh.getItemList()) {
                    if (!stack.isEmpty()) out.add(stack);
                }
            }

            if (includeFarms) {
                for (BaseFarmBlockEntity farm : otherFarms()) {
                    for (ItemStack stack : farm.getItemList()) {
                        if (!stack.isEmpty()) out.add(stack);
                    }
                }
            }

            return out;
        }

        private void purgeEmpty() {
            for (BaseFarmBlockEntity farm : connectedFarms) {
                if (farm.isRemoved() || farm.getLevel() != level) continue;
                farm.getItemList().removeIf(ItemStack::isEmpty);
            }
        }

        @Override
        public int getSlots() {
            return real.getSlots() + flat().size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < real.getSlots()) {
                return real.getStackInSlot(slot);
            }
            List<ItemStack> flat = flat();
            int idx = slot - real.getSlots();
            return idx < flat.size() ? flat.get(idx) : ItemStack.EMPTY;
        }

        @Override
        public @Nonnull ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            if (slot < real.getSlots()) {
                return real.insertItem(slot, stack, simulate);
            }
            return stack;
        }

        @Override
        public @Nonnull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < real.getSlots()) {
                return real.extractItem(slot, amount, simulate);
            }
            List<ItemStack> flat = flat();
            int idx = slot - real.getSlots();
            if (idx >= flat.size()) return ItemStack.EMPTY;

            ItemStack stack = flat.get(idx);
            if (stack.isEmpty()) return ItemStack.EMPTY;

            int toExtract = Math.min(amount, stack.getCount());
            ItemStack out = stack.copy();
            out.setCount(toExtract);

            if (!simulate) {
                stack.shrink(toExtract);
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot < real.getSlots()) {
                return real.getSlotLimit(slot);
            }
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot < real.getSlots()) {
                return real.isItemValid(slot, stack);
            }
            return false;
        }

        /**
         * Primeira origem (na ordem de consumo: inventário real do manager,
         * warehouses, farms compartilhadas) que contém o item. Fallback para o
         * próprio manager quando não encontrado (ex.: consumido de combinação).
         */
        BlockPos locateSourceFor(ItemStack stack) {
            if (stack == null || stack.isEmpty()) {
                return worldPosition;
            }
            for (int i = 0; i < real.getSlots(); i++) {
                ItemStack s = real.getStackInSlot(i);
                if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) {
                    return worldPosition;
                }
            }
            for (WarehouseBlockEntity wh : warehouses()) {
                for (ItemStack s : wh.getItemList()) {
                    if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) {
                        return wh.getBlockPos();
                    }
                }
            }
            if (includeFarms) {
                for (BaseFarmBlockEntity farm : otherFarms()) {
                    for (ItemStack s : farm.getItemList()) {
                        if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) {
                            return farm.getBlockPos();
                        }
                    }
                }
            }
            return worldPosition;
        }
    }

    /**
     * SourceFluidHandler - Gerencia fluidos do manager e warehouses conectados.
     */
    private class SourceFluidHandler implements IFluidHandler {
        private final boolean includeFarms = FarmManagerBlockEntity.this.ownerHasTech(TECH_FARM_SHARING);

        private List<FluidWarehouseBlockEntity> warehouses() {
            return connectedFarms.stream()
                    .filter(f -> f instanceof FluidWarehouseBlockEntity && !f.isRemoved() && f.getLevel() == level)
                    .map(f -> (FluidWarehouseBlockEntity) f)
                    .toList();
        }

        private List<BaseFarmBlockEntity> fluidFarms() {
            if (!includeFarms) return List.of();
            return connectedFarms.stream()
                    .filter(f -> f instanceof BaseFarmBlockEntity &&
                            !(f instanceof WarehouseBlockEntity) &&
                            !(f instanceof FluidWarehouseBlockEntity) &&
                            !f.isRemoved() &&
                            f.getLevel() == level &&
                            f.getEffectiveFluidCapacity() > 0)
                    .toList();
        }

        @Override
        public int getTanks() {
            return warehouses().size() + fluidFarms().size();
        }

        @Override
        public @Nonnull FluidStack getFluidInTank(int tank) {
            List<FluidWarehouseBlockEntity> warehouses = warehouses();
            if (tank < warehouses.size()) {
                return warehouses.get(tank).getFluidInTank(0);
            }

            List<BaseFarmBlockEntity> farms = fluidFarms();
            int idx = tank - warehouses.size();
            if (idx >= 0 && idx < farms.size()) {
                for (FluidStack stack : farms.get(idx).getFluidList()) {
                    if (!stack.isEmpty()) return stack;
                }
            }

            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            List<FluidWarehouseBlockEntity> warehouses = warehouses();
            if (tank < warehouses.size()) {
                return warehouses.get(tank).getTankCapacity(0);
            }

            List<BaseFarmBlockEntity> farms = fluidFarms();
            int idx = tank - warehouses.size();
            return idx >= 0 && idx < farms.size() ? farms.get(idx).getEffectiveFluidCapacity() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
            return stack != null && !stack.isEmpty();
        }

        @Override
        public int fill(@Nonnull FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) return 0;

            int filled = 0;
            int remaining = resource.getAmount();

            for (FluidWarehouseBlockEntity warehouse : warehouses()) {
                if (remaining <= 0) break;
                int accepted = warehouse.fill(resource.copyWithAmount(remaining), action);
                filled += accepted;
                remaining -= accepted;
            }

            for (BaseFarmBlockEntity farm : fluidFarms()) {
                if (remaining <= 0) break;
                int accepted = farm.fillVirtualFluid(resource.copyWithAmount(remaining), action);
                filled += accepted;
                remaining -= accepted;
            }

            return filled;
        }

        @Override
        public @Nonnull FluidStack drain(@Nonnull FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty()) return FluidStack.EMPTY;

            for (FluidWarehouseBlockEntity warehouse : warehouses()) {
                FluidStack drained = warehouse.drain(resource, action);
                if (!drained.isEmpty()) return drained;
            }

            for (BaseFarmBlockEntity farm : fluidFarms()) {
                FluidStack drained = farm.drainVirtualFluid(resource, action);
                if (!drained.isEmpty()) return drained;
            }

            return FluidStack.EMPTY;
        }

        @Override
        public @Nonnull FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;

            for (FluidWarehouseBlockEntity warehouse : warehouses()) {
                FluidStack drained = warehouse.drain(maxDrain, action);
                if (!drained.isEmpty()) return drained;
            }

            for (BaseFarmBlockEntity farm : fluidFarms()) {
                FluidStack drained = farm.drainVirtualFluid(maxDrain, action);
                if (!drained.isEmpty()) return drained;
            }

            return FluidStack.EMPTY;
        }
    }

    /**
     * SourceEnergyHandler - Gerencia energia do manager e energy warehouses conectados.
     */
    private class SourceEnergyHandler implements IEnergyStorage {
        private final IEnergyStorage real;

        private SourceEnergyHandler(IEnergyStorage real) {
            this.real = real;
        }

        private List<EnergyWarehouseBlockEntity> warehouses() {
            return connectedEnergyWarehouses();
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (maxReceive <= 0) return 0;

            int totalReceived = 0;
            int remaining = maxReceive;

            // 1) Manager storage
            int toReal = real.receiveEnergy(remaining, simulate);
            totalReceived += toReal;
            remaining -= toReal;

            // 2) Energy Warehouses
            if (remaining > 0) {
                for (EnergyWarehouseBlockEntity warehouse : warehouses()) {
                    if (remaining <= 0 || !warehouse.getStatus()) continue;
                    int accepted = warehouse.receiveEnergy(remaining, simulate);
                    totalReceived += accepted;
                    remaining -= accepted;
                }
            }

            return totalReceived;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (maxExtract <= 0) return 0;

            int totalExtracted = 0;
            int remaining = maxExtract;

            // 1) Energy Warehouses
            for (EnergyWarehouseBlockEntity warehouse : warehouses()) {
                if (remaining <= 0 || !warehouse.getStatus()) continue;
                int extracted = warehouse.extractEnergy(remaining, simulate);
                totalExtracted += extracted;
                remaining -= extracted;
            }

            // 2) Manager storage
            if (remaining > 0) {
                int extracted = real.extractEnergy(remaining, simulate);
                totalExtracted += extracted;
                remaining -= extracted;
            }

            return totalExtracted;
        }

        @Override
        public int getEnergyStored() {
            long total = real.getEnergyStored();
            for (EnergyWarehouseBlockEntity warehouse : warehouses()) {
                total += warehouse.getStoredEnergy();
            }
            return (int) Math.min(total, Integer.MAX_VALUE);
        }

        @Override
        public int getMaxEnergyStored() {
            long total = real.getMaxEnergyStored();
            for (EnergyWarehouseBlockEntity warehouse : warehouses()) {
                total += warehouse.getEffectiveEnergyCapacity();
            }
            return (int) Math.min(total, Integer.MAX_VALUE);
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}