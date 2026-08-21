package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.utils.FarmCoreResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Warehouse - o banco de recursos da base (storage). Não processa nada por conta
 * própria: o manager encaminha (auto-sort) a produção das farms para o storage
 * virtual do warehouse no recurso que ele armazena. A retirada é feita por
 * shift-click (vai para a data do player) ou pelo botão de coletar do manager
 * (vai para o inventário do manager).
 */
public class WarehouseBlockEntity extends BaseFarmBlockEntity {

    public WarehouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WAREHOUSE_BE.get(), pos, state);
        this.farmType = "Warehouse";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.WAREHOUSE_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    /**
     * Item "preso" pelo lock ({@code setLocked(true)}) ou reservado ao armazenar
     * um recurso com 0 na data ({@code storeFromPlayerData}). Guarda APENAS o
     * tipo (count 0): enquanto reservado, o storage continua exibindo-o com
     * quantidade 0 mesmo depois de esvaziar — o lugar fica salvo na lista.
     */
    protected ItemStack lockedItem = ItemStack.EMPTY;

    public ItemStack getLockedItem() {
        return lockedItem;
    }

    /**
     * True se o {@code itemId} é o item reservado (count 0) no storage.
     */
    public boolean isLockedItemReserved(String itemId) {
        if (lockedItem.getItem() == Items.AIR || itemId == null) {
            return false;
        }
        return BuiltInRegistries.ITEM.getKey(lockedItem.getItem()).toString().equals(itemId);
    }

    /**
     * Lista de itens para exibição na GUI: os itens armazenados + o item
     * reservado ({@link #lockedItem}) com quantidade 0 quando não estiver entre
     * os armazenados — o lugar fica salvo mesmo com o armazém esvaziando.
     * O stack reservado é reconstruído com count 0 (copy() de count 0 retorna EMPTY).
     */
    public List<ItemStack> getDisplayItems() {
        List<ItemStack> result = new ArrayList<>();
        boolean lockedPresent = false;
        for (ItemStack stack : itemList) {
            if (!stack.isEmpty()) {
                result.add(stack);
                if (lockedItem.getItem() != Items.AIR && stack.getItem() == lockedItem.getItem()) {
                    lockedPresent = true;
                }
            }
        }
        if (!lockedPresent && lockedItem.getItem() != Items.AIR) {
            result.add(new ItemStack(lockedItem.getItem(), 0));
        }
        return result;
    }

    @Override
    public void setLocked(boolean locked) {
        super.setLocked(locked);
        if (locked) {
            if (lockedItem.getItem() == Items.AIR) {
                for (ItemStack stack : itemList) {
                    if (!stack.isEmpty()) {
                        lockedItem = stack.copyWithCount(0);
                        break;
                    }
                }
            }
        }
        // Ao desbloquear mantém a reserva: o lugar continua salvo na lista.
    }

    /**
     * Travado: só aceita o item reservado ({@link #lockedItem}), mesmo com o
     * armazém vazio. Sem item reservado, cai no comportamento da base (só o tipo
     * já armazenado).
     */
    @Override
    protected boolean acceptsLockedItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (lockedItem.getItem() != Items.AIR) {
            return ItemStack.isSameItemSameComponents(stack, lockedItem);
        }
        return super.acceptsLockedItem(stack);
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

    /**
     * Move itens do storage virtual de {@code source} (uma farm de produção)
     * para este warehouse, respeitando os limites de capacidade e de tipos.
     * Só aceita depósito enquanto o warehouse estiver ativo ({@link #getStatus()}).
     *
     * @return true se pelo menos um item foi depositado
     */
    public boolean depositFrom(BaseFarmBlockEntity source) {
        if (source == null || !status) {
            return false;
        }
        boolean moved = false;
        for (int i = source.getItemList().size() - 1; i >= 0; i--) {
            ItemStack stack = source.getItemList().get(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (locked && !acceptsLockedItem(stack)) {
                continue;
            }
            if (addProducedItems(List.of(stack))) {
                source.getItemList().remove(i);
                moved = true;
            }
        }
        if (moved) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        return moved;
    }

    /**
     * Limpa o warehouse: dropa todos os itens no mundo (forçado).
     *
     * @return quantidade de itens descartados
     */
    public int clearWarehouse() {
        int cleared = getTotalItemCount();
        dropItemsInWorld(true);
        return cleared;
    }

    /**
     * Move os itens core (whitelist {@code core_resources}) do warehouse para a
     * data do player.
     *
     * @return quantidade de itens coletados
     */
    public int collectCoreItemsToPlayer(ServerPlayer player) {
        if (itemList.isEmpty() || player == null) {
            return 0;
        }
        int collected = 0;
        for (int i = itemList.size() - 1; i >= 0; i--) {
            ItemStack stack = itemList.get(i);
            if (stack == null || stack.isEmpty() || !FarmCoreResources.isCoreItem(stack)) {
                continue;
            }
            PlayerFarmData.add(player, stack);
            collected += stack.getCount();
            itemList.remove(i);
        }
        if (collected > 0) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
            PlayerFarmData.sendSync(player);
        }
        return collected;
    }

    /**
     * Move um item ESPECÍFICO do warehouse para a data do player.
     *
     * @return quantidade de itens coletados
     */
    public int collectItemToPlayer(ServerPlayer player, String itemId) {
        if (player == null || itemId == null || itemId.isEmpty() || itemList.isEmpty()) {
            return 0;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null) {
            return 0;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null || item == Items.AIR) {
            return 0;
        }
        int collected = 0;
        for (int i = itemList.size() - 1; i >= 0; i--) {
            ItemStack stack = itemList.get(i);
            if (stack == null || stack.isEmpty() || stack.getItem() != item) {
                continue;
            }
            PlayerFarmData.add(player, stack);
            collected += stack.getCount();
            itemList.remove(i);
        }
        if (collected > 0) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
            PlayerFarmData.sendSync(player);
        }
        return collected;
    }

    /**
     * Armazena um recurso da data do player no warehouse, respeitando a
     * capacidade e o limite de tipos (maxStorageTypes).
     *
     * @return quantidade armazenada (0 = nada coube / item inválido)
     */
    public int storeFromPlayerData(ServerPlayer player, String itemId) {
        if (player == null || itemId == null || itemId.isEmpty()) {
            return 0;
        }
        int available = PlayerFarmData.getItemAmount(player, itemId);
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
        if (item == null || item == Items.AIR) {
            return 0;
        }
        // Player não tem o recurso: registra o item com 0 para "salvar o lugar"
        // na lista do storage (o tipo fica reservado e continua exibido).
        if (available <= 0) {
            if (lockedItem.getItem() == Items.AIR) {
                lockedItem = new ItemStack(item, 0);
                setChanged();
                if (level != null && !level.isClientSide) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
            return 0;
        }
        int space = getEffectiveItemCapacity() - getTotalItemCount();
        if (space <= 0) {
            return 0;
        }
        int toStore = Math.min(available, space);
        if (toStore <= 0) {
            return 0;
        }
        ItemStack stack = new ItemStack(item, toStore);
        if (locked && !acceptsLockedItem(stack)) {
            return 0;
        }
        if (!canAddProducedItems(List.of(stack))) {
            return 0;
        }
        int consumed = PlayerFarmData.consumeItems(player, itemId, toStore);
        if (consumed <= 0) {
            return 0;
        }
        if (addProducedItems(List.of(new ItemStack(item, consumed)))) {
            return consumed;
        }
        // Rollback da data (não deveria acontecer após o pré-check).
        PlayerFarmData.add(player, new ItemStack(item, consumed));
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (lockedItem.getItem() != Items.AIR) {
            tag.putString("lockedItem", BuiltInRegistries.ITEM.getKey(lockedItem.getItem()).toString());
        } else {
            tag.remove("lockedItem");
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lockedItem = ItemStack.EMPTY;
        if (tag.contains("lockedItem")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("lockedItem"));
            if (id != null) {
                Item item = BuiltInRegistries.ITEM.get(id);
                if (item != null && item != Items.AIR) {
                    lockedItem = new ItemStack(item, 0);
                }
            }
        }
    }
}