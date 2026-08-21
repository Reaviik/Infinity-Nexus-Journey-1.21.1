// BaseFarmBlockEntity.java - Refatorado conforme spec
package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.block.common.FarmBase;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.config.ManagerConfig;
import com.Infinity.Nexus.Farm.recipe.RecipeDisplayInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Farm (BlockEntity);
 *  - Sem GUI, sem menu, sem inventário.
 *  - Gera uma lista de recursos virtuais entre 1 e 10 tipos.
 *  - Guarda informações sobre si nos seus dados e retorna para o manager quando process() é chamado.
 *  - O tier NÃO é incrementado automaticamente: apenas pela GUI do manager (upgrade/downgrade).
 *  - Requer um recurso específico para funcionar além de energia (ex.: energia + água, energia + comida).
 *  - Possui sua própria config: energyPerOperation, energyIncreasedPerLevel, resourceGenerationPerOperation.
 */
public abstract class BaseFarmBlockEntity extends BlockEntity implements com.Infinity.Nexus.Farm.raid.AttackableByRaid {

    private static final Logger LOGGER = LoggerFactory.getLogger(BaseFarmBlockEntity.class);

    protected String farmType = "Farm";

    // Recursos virtuais (max 10 tipos)
    protected List<ItemStack> itemList = new ArrayList<>();
    protected List<FluidStack> fluidList = new ArrayList<>();
    protected int resourceItemCapacity;
    protected int resourceFluidCapacity;
    protected int maxStorageTypes = 10;

    // Estado / dados da farm
    protected boolean isWorking = false;
    protected boolean status = false;
    protected boolean locked = false;
    protected int totalProcesses = 0;
    protected int tier = 1;
    protected ItemStack lastGen = ItemStack.EMPTY;

    // Dono que colocou a farm (usado para restringir a coleta direta)
    protected UUID ownerUuid = null;

    // Posição do Farm Manager ao qual esta farm está bindada. Farms não bindadas
    // não são processadas por nenhum manager até serem ativadas na GUI dele.
    @Nullable
    protected BlockPos boundManagerPos = null;

    // Progresso offline (catch-up): game time do último processamento e backlog pendente.
    // pendingCatchUpProcesses = -1 significa "ainda não calculado após o load".
    protected long lastProcessGameTime = 0;
    protected int pendingCatchUpProcesses = 0;

    public BaseFarmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ==================== SPEC / PROCESSAMENTO ====================

    /**
     * Recurso específico que a farm requer para funcionar além de energia (ex.: água, comida).
     */
    public abstract List<ItemStack> getRequiredInputs();

    /**
     * Processa a farm usando os recursos do manager.
     * <p>
     * Implementação padrão (template method) que já cuida de:
     * canProcess → energia → inputs obrigatórios → produção (produceItems/produceFluids) → armazenamento virtual.
     * <p>
     * Farms que precisarem de um fluxo diferente podem sobrescrever este método.
     *
     * @param managerInventory Inventário do Manager para consumir/fornecer recursos
     * @param managerEnergy    Armazenamento de energia do Manager
     * @return FarmResult com os itens/fluidos produzidos e status + dados da farm
     */
    public FarmResult process(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {

        if (isDestroyed()) {
            isWorking = false;
            status = false;
            return new FarmResult(null, null, false, "Farm destruída");
        }

        if (!canProcess(managerInventory, managerEnergy, managerFluids)) {
            isWorking = false;
            return new FarmResult(null, null, false, "Falta recursos ou energia");
        }

        // Valida os inputs de fluido (ex.: lava) ANTES de gastar energia/inputs de item.
        if (!hasFluidInputs(managerFluids)) {
            isWorking = false;
            return new FarmResult(null, null, false, "Recurso específico insuficiente");
        }

        int energyPerOp = getEnergyPerOperation();

        // Simula a extração antes de consumir qualquer coisa (não remove energia de verdade).
        int simulatedExtract = managerEnergy.extractEnergy(energyPerOp, true);
        if (simulatedExtract < energyPerOp) {
            return new FarmResult(null, null, false, "Energia insuficiente");
        }

        // Pré-computa a produção para validar a capacidade antes de consumir inputs/energia.
        List<ItemStack> producedItems = produceItems(managerInventory, managerEnergy);
        List<FluidStack> producedFluids = produceFluids(managerInventory, managerEnergy);

        if ((producedItems == null || producedItems.isEmpty()) && (producedFluids == null || producedFluids.isEmpty())) {
            isWorking = true;
            return new FarmResult(null, null, false, "Nenhum recurso foi gerado");
        }

        // Valida a capacidade da lista inteira ANTES de mutar (transacional).
        if (producedItems != null && !producedItems.isEmpty() && !canAddProducedItems(producedItems)) {
            return new FarmResult(null, null, false, "Capacidade de recurso atingida");
        }
        if (producedFluids != null && !producedFluids.isEmpty() && !canAddProducedFluids(producedFluids)) {
            return new FarmResult(null, null, false, "Capacidade de fluido atingida");
        }

        // Pré-localiza a origem dos inputs ANTES de consumir (o consumo remove
        // os itens da origem, então não dá para rastrear depois).
        captureInputSources();

        // Consome inputs obrigatórios (só depois de garantir que a produção cabe).
        if (!consumeRequiredInputs(managerInventory)) {
            return new FarmResult(null, null, false, "Recurso específico insuficiente");
        }
        // Animação visual: inputs consumidos do manager/warehouse/farm voam até a farm.
        notifyInputsConsumed();

        // Consome os inputs de fluido (com chance por operação).
        if (!consumeFluidInputs(managerFluids)) {
            return new FarmResult(null, null, false, "Recurso específico insuficiente");
        }

        // Extrai energia de verdade (já validado pelo simulate acima).
        int energyExtracted = managerEnergy.extractEnergy(energyPerOp, false);
        if (energyExtracted < energyPerOp) {
            return new FarmResult(null, null, false, "Energia insuficiente");
        }

        // Persiste a produção (não deve falhar: a capacidade já foi validada).
        if (producedItems != null && !producedItems.isEmpty() && !addProducedItems(producedItems)) {
            return new FarmResult(null, null, false, "Capacidade de recurso atingida");
        }
        if (producedFluids != null && !producedFluids.isEmpty() && !addProducedFluids(producedFluids)) {
            return new FarmResult(null, null, false, "Capacidade de fluido atingida");
        }

        isWorking = true;
        incrementTotalProcesses();
        if (level != null && !level.isClientSide) {
            lastProcessGameTime = level.getGameTime();
        }
        if (producedItems != null && !producedItems.isEmpty()) {
            setLastGen(producedItems.get(0));
        }
        setChanged();
        return new FarmResult(producedItems, producedFluids, true, "Produção bem sucedida");
    }

    /**
     * Gera os itens produzidos nesta operação. Hook do template {@link #process}.
     * Retorne uma lista vazia se esta farm não produz itens nesta operação.
     */
    protected List<ItemStack> produceItems(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        return new ArrayList<>();
    }

    /**
     * Gera os fluidos produzidos nesta operação. Hook do template {@link #process}.
     * Retorne uma lista vazia se esta farm não produz fluidos nesta operação.
     */
    protected List<FluidStack> produceFluids(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        return new ArrayList<>();
    }

    /**
     * Retorna informações sobre a farm.
     */
    public abstract FarmInfo getFarmInfo();

    /**
     * Verifica se a farm pode processar com os recursos atuais.
     */
    public abstract boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids);

    /**
     * Verifica se os inputs de fluido da receita (ex.: lava) estão disponíveis
     * no tanque do manager. Hook do template {@link #process}; farms sem inputs
     * de fluido não precisam sobrescrever.
     */
    protected boolean hasFluidInputs(IFluidHandler managerFluids) {
        return true;
    }

    /**
     * Consome os inputs de fluido da receita (com chance por operação) do tanque
     * do manager. Hook do template {@link #process}; farms sem inputs de fluido
     * não precisam sobrescrever.
     */
    protected boolean consumeFluidInputs(IFluidHandler managerFluids) {
        return true;
    }

    /**
     * Nome da farm (farmType). Ex.: Extrator de Elexir.
     */
    public String getFarmType() {
        return farmType;
    }

    /**
     * Taxa de produção calculada com base no nível (tier).
     * <p>
     * Deve ser sobrescrita pela farm (a referência Copper Golem Press usa o {@code count}
     * da receita selecionada).
     */
    public double getProductionRate() {
        return 0.0;
    }

    /**
     * Energia por operação calculada com base no nível (tier).
     * <p>
     * Deve ser sobrescrita pela farm (a referência Copper Golem Press usa o {@code energy}
     * da receita selecionada).
     */
    public int getEnergyPerOperation() {
        return 0;
    }

    // ==================== RECURSOS VIRTUAIS ====================

    /**
     * Verifica se TODA a lista de itens cabe na capacidade sem mutar o estoque.
     * Usado pelo {@link #process} para validar antes de consumir recursos.
     */
    protected boolean canAddProducedItems(List<ItemStack> items) {
        if (items == null || items.isEmpty())
            return true;

        int total = getTotalItemCount();
        List<ItemStack> knownTypes = new ArrayList<>(itemList);
        for (ItemStack newStack : items) {
            if (newStack == null || newStack.isEmpty())
                continue;

            boolean found = false;
            for (ItemStack existing : knownTypes) {
                if (ItemStack.isSameItemSameComponents(existing, newStack)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                if (knownTypes.size() >= maxStorageTypes)
                    return false;
                knownTypes.add(newStack.copy());
            }
            total += newStack.getCount();
            if (total > getEffectiveItemCapacity())
                return false;
        }
        return true;
    }

    /**
     * Verifica se TODA a lista de fluidos cabe na capacidade sem mutar o estoque.
     */
    protected boolean canAddProducedFluids(List<FluidStack> fluids) {
        if (fluids == null || fluids.isEmpty())
            return true;

        int total = getTotalFluidAmount();
        List<FluidStack> knownTypes = new ArrayList<>(fluidList);
        for (FluidStack newFluid : fluids) {
            if (newFluid == null || newFluid.isEmpty())
                continue;

            boolean found = false;
            for (FluidStack existing : knownTypes) {
                if (existing.getFluid() == newFluid.getFluid()) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                if (knownTypes.size() >= maxStorageTypes)
                    return false;
                knownTypes.add(newFluid.copy());
            }
            total += newFluid.getAmount();
            if (total > getEffectiveFluidCapacity())
                return false;
        }
        return true;
    }

    /**
     * Capacidade de armazenamento de itens escalada pelo tier da farm.
     */
    public int getEffectiveItemCapacity() {
        long value = (long) Math.max(1, resourceItemCapacity) * Math.max(1, tier);
        return (int) Math.min(value, Integer.MAX_VALUE);
    }

    /**
     * Capacidade de armazenamento de fluidos escalada pelo tier da farm.
     */
    public int getEffectiveFluidCapacity() {
        long value = (long) Math.max(1, resourceFluidCapacity) * Math.max(1, tier);
        return (int) Math.min(value, Integer.MAX_VALUE);
    }

    /**
     * Adiciona recursos virtuais à lista da farm (max 10 tipos, respeitando capacity).
     * Transacional: valida a lista inteira antes de mutar qualquer entrada.
     */
    protected boolean addProducedItems(List<ItemStack> items) {
        if (items == null || items.isEmpty())
            return true;

        if (!canAddProducedItems(items))
            return false;

        for (ItemStack newStack : items) {
            if (newStack == null || newStack.isEmpty())
                continue;

            boolean found = false;
            for (ItemStack existingStack : itemList) {
                if (ItemStack.isSameItemSameComponents(existingStack, newStack)) {
                    existingStack.grow(newStack.getCount());
                    found = true;
                    break;
                }
            }

            if (!found) {
                itemList.add(newStack.copy());
            }
        }

        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return true;
    }

    /**
     * Adiciona fluidos virtuais à lista da farm.
     * Transacional: valida a lista inteira antes de mutar qualquer entrada.
     */
    protected boolean addProducedFluids(List<FluidStack> fluids) {
        if (fluids == null || fluids.isEmpty())
            return true;

        if (!canAddProducedFluids(fluids))
            return false;

        for (FluidStack newFluid : fluids) {
            if (newFluid == null || newFluid.isEmpty())
                continue;

            boolean found = false;
            for (FluidStack existingFluid : fluidList) {
                if (existingFluid.getFluid() == newFluid.getFluid()) {
                    existingFluid.setAmount(existingFluid.getAmount() + newFluid.getAmount());
                    found = true;
                    break;
                }
            }

            if (!found) {
                fluidList.add(newFluid.copy());
            }
        }

        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return true;
    }

    /**
     * Total de itens virtuais armazenados.
     */
    public int getTotalItemCount() {
        return itemList.stream().mapToInt(ItemStack::getCount).sum();
    }

    /**
     * Total de fluidos virtuais armazenados.
     */
    public int getTotalFluidAmount() {
        return fluidList.stream().mapToInt(FluidStack::getAmount).sum();
    }

    // ==================== POOL VIRTUAL (OUTRAS FARMS / WAREHOUSES) ====================

    /**
     * Verifica se o storage virtual desta farm possui {@code amount} de itens que
     * casam com o {@link Ingredient} (suporta tags). Usado pelo manager para
     * "emprestar" recursos de outras farms para a farm que está processando.
     */
    public boolean hasVirtualItems(Ingredient ingredient, int amount) {
        int found = 0;
        for (ItemStack stack : itemList) {
            if (!stack.isEmpty() && ingredient.test(stack)) {
                found += stack.getCount();
                if (found >= amount)
                    return true;
            }
        }
        return found >= amount;
    }

    /**
     * Consome {@code amount} de itens que casam com o {@link Ingredient} do
     * storage virtual desta farm. Retorna a quantidade efetivamente consumida.
     */
    public int consumeVirtualItems(Ingredient ingredient, int amount) {
        int remaining = amount;
        for (int i = itemList.size() - 1; i >= 0 && remaining > 0; i--) {
            ItemStack stack = itemList.get(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
                if (stack.isEmpty()) {
                    itemList.remove(i);
                }
            }
        }
        if (remaining < amount) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        return amount - remaining;
    }

    /**
     * Drena fluidos do storage virtual desta farm por tipo.
     */
    public FluidStack drainVirtualFluid(FluidStack resource, IFluidHandler.FluidAction action) {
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
                setChanged();
                if (level != null && !level.isClientSide) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
            return out;
        }
        return FluidStack.EMPTY;
    }

    /**
     * Drena qualquer fluido do storage virtual desta farm (até {@code maxDrain} mB).
     */
    public FluidStack drainVirtualFluid(int maxDrain, IFluidHandler.FluidAction action) {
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
                setChanged();
                if (level != null && !level.isClientSide) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
            return out;
        }
        return FluidStack.EMPTY;
    }

    /**
     * Insere fluidos no storage virtual desta farm (respeitando capacidade e tipos).
     */
    public int fillVirtualFluid(FluidStack resource, IFluidHandler.FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        if (locked && !acceptsLockedFluid(resource)) {
            return 0;
        }
        int total = getTotalFluidAmount();
        int space = getEffectiveFluidCapacity() - total;
        if (space <= 0) {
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
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        return toFill;
    }

    /**
     * Travado ({@link #isLocked()}): só aceita itens do mesmo tipo dos que já
     * estão armazenados. Storage vazio + travado = nada entra (não muda o tipo
     * depois que seca).
     */
    protected boolean acceptsLockedItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || itemList.isEmpty()) {
            return false;
        }
        for (ItemStack existing : itemList) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Travado: só aceita fluidos do mesmo tipo dos que já estão armazenados.
     */
    protected boolean acceptsLockedFluid(FluidStack resource) {
        if (resource == null || resource.isEmpty() || fluidList.isEmpty()) {
            return false;
        }
        for (FluidStack existing : fluidList) {
            if (existing.getFluid() == resource.getFluid()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Retorna true se esta farm possui pelo menos 1 balde (1000 mB) de um fluido
     * que tenha item de balde cheio (ex.: lava, água).
     */
    public boolean hasBucketableFluid() {
        for (FluidStack stack : fluidList) {
            if (stack.getAmount() >= 1000) {
                Item bucketItem = stack.getFluid().getBucket();
                if (bucketItem != null && bucketItem != Items.AIR) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Extrai exatamente 1 balde (1000 mB) do storage virtual desta farm e o
     * devolve como {@link ItemStack} preenchido. Retorna {@link ItemStack#EMPTY}
     * se não houver fluido baleável suficiente.
     */
    public ItemStack extractBucketFluid() {
        for (int i = 0; i < fluidList.size(); i++) {
            FluidStack stack = fluidList.get(i);
            if (stack.isEmpty() || stack.getAmount() < 1000) {
                continue;
            }
            Item bucketItem = stack.getFluid().getBucket();
            if (bucketItem == null || bucketItem == Items.AIR) {
                continue;
            }
            stack.setAmount(stack.getAmount() - 1000);
            if (stack.getAmount() <= 0) {
                fluidList.remove(i);
            }
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
            return new ItemStack(bucketItem);
        }
        return ItemStack.EMPTY;
    }

    /**
     * Localiza o {@link FarmManagerBlockEntity} ao qual esta farm está bindada.
     * <p>
     * A farm só responde ao manager bindado na ativação (GUI do manager). Se ainda
     * não foi ativada (bind vazio) ou o manager bindado sumiu/destruiu, retorna
     * {@code null} — a farm não é processada.
     */
    @Nullable
    public FarmManagerBlockEntity findManager() {
        if (level == null || level.isClientSide || boundManagerPos == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(boundManagerPos);
        if (be instanceof FarmManagerBlockEntity manager && !manager.isDestroyed()) {
            return manager;
        }
        return null;
    }

    // ==================== BIND DE MANAGER ====================

    /** Posição do manager ao qual esta farm está bindada (null = não ativada). */
    @Nullable
    public BlockPos getBoundManagerPos() {
        return boundManagerPos;
    }

    /** Indica se esta farm está bindada ao manager na posição informada. */
    public boolean isBoundTo(BlockPos managerPos) {
        return boundManagerPos != null && boundManagerPos.equals(managerPos);
    }

    /** Bind desta farm a um manager (ativação pela GUI do manager). */
    public void setBoundManagerPos(@Nullable BlockPos managerPos) {
        this.boundManagerPos = managerPos;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Exporta os recursos virtuais para um inventário real (ex.: inventário do manager).
     * Após inserir com sucesso, remove as quantidades exportadas dos recursos virtuais.
     *
     * @return true se exportou pelo menos um recurso
     */
    public boolean exportVirtualResources(IItemHandler target) {
        boolean exported = false;

        // Exporta itens (cada quantidade é inserida uma única vez nos restantes).
        List<ItemStack> remainingItems = new ArrayList<>();
        for (ItemStack virtual : itemList) {
            if (virtual.isEmpty())
                continue;

            int count = virtual.getCount();
            ItemStack toInsert = virtual.copy();

            while (count > 0 && !toInsert.isEmpty()) {
                ItemStack chunk = toInsert.copy();
                chunk.setCount(Math.min(count, chunk.getMaxStackSize()));
                ItemStack leftover = insertIntoHandler(target, chunk);
                int inserted = chunk.getCount() - leftover.getCount();
                if (inserted > 0) exported = true;
                count -= inserted;
                if (!leftover.isEmpty()) break;
            }
            if (count > 0) {
                ItemStack rest = virtual.copy();
                rest.setCount(count);
                remainingItems.add(rest);
            }
        }
        itemList.clear();
        itemList.addAll(remainingItems);

        exported |= exportVirtualFluids(target);

        if (exported) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        return exported;
    }

    /**
     * Exporta fluidos virtuais convertendo-os em baldes cheios no inventário do manager.
     * Requer um balde vazio no inventário de destino; fluidos sem balde ficam retidos.
     */
    private boolean exportVirtualFluids(IItemHandler target) {
        boolean exported = false;
        List<FluidStack> remainingFluids = new ArrayList<>();

        for (FluidStack virtual : fluidList) {
            if (virtual.isEmpty())
                continue;

            int amount = virtual.getAmount();
            while (amount >= 1000) {
                int emptyBucketSlot = findEmptyBucketSlot(target);
                if (emptyBucketSlot < 0) break;
                Item filledBucketItem = virtual.getFluid().getBucket();
                if (filledBucketItem == null || filledBucketItem == Items.AIR) break;

                ItemStack filledBucket = new ItemStack(filledBucketItem);
                if (!insertIntoHandler(target, filledBucket).isEmpty()) break;

                ItemStack emptyBucket = target.getStackInSlot(emptyBucketSlot);
                emptyBucket.shrink(1);
                amount -= 1000;
                exported = true;
            }

            if (amount > 0) {
                FluidStack rest = virtual.copy();
                rest.setAmount(amount);
                remainingFluids.add(rest);
            }
        }

        fluidList.clear();
        fluidList.addAll(remainingFluids);
        return exported;
    }

    private int findEmptyBucketSlot(IItemHandler handler) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.is(Items.BUCKET) && stack.getCount() > 0) {
                return i;
            }
        }
        return -1;
    }

    private ItemStack insertIntoHandler(IItemHandler handler, ItemStack stack) {
        ItemStack remaining = stack;
        for (int i = 0; i < handler.getSlots() && !remaining.isEmpty(); i++) {
            remaining = handler.insertItem(i, remaining, false);
        }
        return remaining;
    }

    /**
     * Consome itens do inventário do manager (recursos exigidos pela farm).
     */
    protected boolean consumeItems(IItemHandler inventory, Map<ItemStack, Integer> requiredItems) {
        for (Map.Entry<ItemStack, Integer> entry : requiredItems.entrySet()) {
            if (!hasEnoughItems(inventory, entry.getKey(), entry.getValue())) {
                return false;
            }
        }

        for (Map.Entry<ItemStack, Integer> entry : requiredItems.entrySet()) {
            consumeItem(inventory, entry.getKey(), entry.getValue());
        }
        return true;
    }

    /**
     * Consome os recursos obrigatórios (além de energia) da lista de required inputs.
     */
    public boolean consumeRequiredInputs(IItemHandler inventory) {
        List<ItemStack> required = getRequiredInputs();
        if (required == null || required.isEmpty())
            return true;

        for (ItemStack req : required) {
            if (req.isEmpty())
                continue;
            if (!hasEnoughItems(inventory, req, req.getCount()))
                return false;
        }

        for (ItemStack req : required) {
            if (req.isEmpty())
                continue;
            consumeItem(inventory, req, req.getCount());
        }
        return true;
    }

    public boolean hasRequiredInputs(IItemHandler inventory) {
        List<ItemStack> required = getRequiredInputs();
        if (required == null || required.isEmpty())
            return true;

        for (ItemStack req : required) {
            if (req.isEmpty())
                continue;
            if (!hasEnoughItems(inventory, req, req.getCount()))
                return false;
        }
        return true;
    }

    // ==================== ANIMAÇÃO DE TRANSFERÊNCIA (INPUTS) ====================

    /** Candidatos (item -> origem) capturados ANTES do consumo para a animação. */
    private List<ItemStack> tossCandidateItems = new ArrayList<>();
    private List<BlockPos> tossCandidateSources = new ArrayList<>();

    /**
     * Inputs consumidos nesta operação, para a animação visual manager -> farm.
     * Default: todos os inputs obrigatórios. Farms com chance de consumo podem
     * sobrescrever para reportar só o que foi de fato consumido.
     */
    protected List<ItemStack> getConsumedInputsForVisual() {
        List<ItemStack> required = getRequiredInputs();
        if (required == null) {
            return new ArrayList<>();
        }
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack req : required) {
            if (!req.isEmpty()) {
                items.add(req);
            }
        }
        return items;
    }

    /**
     * Pré-localiza a origem de cada input obrigatório ANTES do consumo. Com a
     * tech farm_sharing a origem pode ser o storage de outra farm ou um
     * warehouse; sem ela, cai no inventário real do manager.
     */
    private void captureInputSources() {
        tossCandidateItems = new ArrayList<>();
        tossCandidateSources = new ArrayList<>();
        if (level == null || level.isClientSide) {
            return;
        }
        FarmManagerBlockEntity manager = findManager();
        if (manager == null) {
            return;
        }
        for (ItemStack item : getRequiredInputs()) {
            if (item.isEmpty()) {
                continue;
            }
            boolean already = false;
            for (ItemStack existing : tossCandidateItems) {
                if (ItemStack.isSameItemSameComponents(existing, item)) {
                    already = true;
                    break;
                }
            }
            if (already) {
                continue;
            }
            tossCandidateItems.add(item);
            tossCandidateSources.add(manager.locateInputSource(item));
        }
    }

    /**
     * Registra a animação visual dos inputs consumidos voando em arco até a
     * farm, saindo da origem real (manager, warehouse ou farm compartilhada).
     * Chamado pelo {@link #process} após consumir os inputs; o manager acumula
     * e envia em batch no fim do scan.
     */
    private void notifyInputsConsumed() {
        if (level == null || level.isClientSide) {
            return;
        }
        FarmManagerBlockEntity manager = findManager();
        if (manager == null) {
            return;
        }
        List<ItemStack> items = getConsumedInputsForVisual();
        if (items.isEmpty()) {
            return;
        }
        for (ItemStack item : items) {
            if (item.isEmpty()) {
                continue;
            }
            BlockPos source = null;
            for (int i = 0; i < tossCandidateItems.size(); i++) {
                if (ItemStack.isSameItemSameComponents(tossCandidateItems.get(i), item)) {
                    source = tossCandidateSources.get(i);
                    break;
                }
            }
            if (source == null) {
                source = manager.getBlockPos();
            }
            manager.addToss(source, worldPosition, item);
        }
    }

    protected boolean hasEnoughItems(IItemHandler inventory, ItemStack required, int amount) {
        int found = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, required)) {
                found += stack.getCount();
                if (found >= amount)
                    return true;
            }
        }
        return found >= amount;
    }

    /**
     * Variante por {@link Ingredient}: suporta itens e tags.
     */
    protected boolean hasEnoughItems(IItemHandler inventory, Ingredient ingredient, int amount) {
        int found = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                found += stack.getCount();
                if (found >= amount)
                    return true;
            }
        }
        return found >= amount;
    }

    protected void consumeItem(IItemHandler inventory, ItemStack required, int amount) {
        int remaining = amount;
        for (int i = 0; i < inventory.getSlots() && remaining > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, required)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
            }
        }
    }

    /**
     * Variante por {@link Ingredient}: suporta itens e tags.
     */
    protected void consumeItem(IItemHandler inventory, Ingredient ingredient, int amount) {
        int remaining = amount;
        for (int i = 0; i < inventory.getSlots() && remaining > 0; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;
            }
        }
    }

    // ==================== TIER ====================

    public int getTier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = Math.max(1, tier);
        setChanged();
    }

    public int getTotalProcesses() {
        return totalProcesses;
    }

    public void setTotalProcesses(int totalProcesses) {
        this.totalProcesses = Math.max(0, totalProcesses);
        setChanged();
    }

    public void incrementTotalProcesses() {
        if (totalProcesses < Integer.MAX_VALUE) {
            totalProcesses++;
        }
        setChanged();
    }

    /**
     * O tier NÃO é incrementado automaticamente. Apenas pela GUI do manager.
     * Verifica se é possível subir de tier (totalProcesses >= threshold do próximo tier).
     */
    public boolean canUpgradeTier() {
        int nextTier = tier + 1;
        return totalProcesses >= getTierThreshold(nextTier);
    }

    /**
     * Upgrade de tier executado pela GUI do manager.
     *
     * @return true se o upgrade foi realizado com sucesso
     */
    public boolean upgradeTier() {
        if (canUpgradeTier()) {
            tier++;
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
            return true;
        }
        return false;
    }

    /**
     * Downgrade de tier executado pela GUI do manager.
     */
    public void downgradeTier() {
        if (tier > 1) {
            tier--;
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    /**
     * Quantidade de processos necessária para alcançar um determinado tier.
     * Vem da {@link com.Infinity.Nexus.Farm.api.FarmDefinition} do
     * {@link com.Infinity.Nexus.Farm.api.FarmType} registrado para o bloco desta farm.
     * A definição do datapack ({@code farm_type/<id>.json}) tem prioridade sobre o default.
     */
    public int getTierThreshold(int tier) {
        FarmType farmTypeInfo = FarmTypeRegistry.getByBlock(getBlockState().getBlock());
        if (farmTypeInfo != null) {
            FarmDefinition definition = FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition());
            return definition.getTierThreshold(tier);
        }
        return Integer.MAX_VALUE;
    }

    // ==================== COLETA / DROP ====================

    /**
     * Converte os recursos virtuais em itens reais dropados no mundo (usado ao quebrar o bloco).
     * Sem {@code force}, se a quantidade total atingir {@link ManagerConfig#dropItemThreshold},
     * retorna {@code false} sem dropar nada (exige confirmação do jogador).
     * Com {@code force}, ignora o limite e dropa tudo.
     */
    public boolean dropItemsInWorld() {
        return dropItemsInWorld(false);
    }

    public boolean dropItemsInWorld(boolean force) {
        if (itemList.isEmpty() || level == null)
            return true;

        if (!force && getTotalItemCount() >= ManagerConfig.dropItemThreshold) {
            return false;
        }

        BlockPos pos = this.worldPosition;
        for (ItemStack stack : itemList) {
            if (stack.isEmpty())
                continue;
            int remaining = stack.getCount();
            while (remaining > 0) {
                int dropCount = Math.min(remaining, stack.getMaxStackSize());
                ItemStack dropStack = stack.copy();
                dropStack.setCount(dropCount);
                ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, dropStack);
                level.addFreshEntity(entity);
                remaining -= dropCount;
            }
        }
        itemList.clear();
        setChanged();
        return true;
    }

    public void collectItemsAsPlayer(ServerPlayer player) {
        if (itemList.isEmpty())
            return;

        Map<String, Integer> collected = new LinkedHashMap<>();
        for (ItemStack stack : itemList) {
            if (stack.isEmpty())
                continue;
            collected.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
            PlayerFarmData.add(player, stack);
        }
        itemList.clear();
        setChanged();

        MutableComponent msg = Component.translatable("message.farm.collected");
        collected.forEach((name, count) -> msg.append(Component.translatable("message.farm.collected_item", name, count)));
        msg.append(Component.translatable("message.farm.collected_total", PlayerFarmData.getTotalAmount(player)));
        player.sendSystemMessage(msg);

        PlayerFarmData.sendSync(player);

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ==================== GETTERS / SETTERS ====================

    public boolean isWorking() {
        return isWorking;
    }

    public boolean getStatus() {
        return status;
    }

    public void setStatus(boolean status) {
        this.status = status;
        setChanged();
    }

    /**
     * Warehouses: quando {@code locked} está ativo, o storage não aceita tipos
     * novos — se esvaziar, não entra item/líquido/energia diferente do que já
     * armazenava (se estiver vazio e travado, nada entra).
     */
    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwner(UUID uuid) {
        this.ownerUuid = uuid;
        setChanged();
    }

    public List<ItemStack> getItemList() {
        return itemList;
    }

    public List<FluidStack> getFluidList() {
        return fluidList;
    }

    public int getItemCount() {
        return getTotalItemCount();
    }

    public ItemStack getLastGen() {
        return this.lastGen;
    }

    public void setLastGen(ItemStack stack) {
        this.lastGen = stack != null ? stack.copy() : ItemStack.EMPTY;
        setChanged();
    }

    /**
     * Id da receita selecionada (null se a farm não usa receitas ou nenhuma selecionada).
     */
    public String getSelectedRecipeId() {
        return null;
    }

    public void setSelectedRecipeId(String recipeId) {
    }

    public void cycleRecipe(int direction) {
        cycleRecipe(direction, null);
    }

    /**
     * Alterna a receita selecionada na direção dada. {@code player} restringe a
     * seleção às receitas que o jogador já desbloqueou (null = sem restrição).
     */
    public void cycleRecipe(int direction, Player player) {
    }

    /**
     * Receitas disponíveis prontas para exibição no overlay/JEI.
     * <p>
     * Farms que usam receitas devem sobrescrever este método retornando
     * a lista resolvida (itens/fluidos) para o tier atual da farm.
     */
    public List<RecipeDisplayInfo> getRecipeDisplayInfoList() {
        return new ArrayList<>();
    }

    public void toggleWork() {
        if (isDestroyed()) {
            return;
        }
        status = !status;
        setChanged();
    }

    // ==================== ESTADO DESTRUÍDO (RAID) ====================

    /** Farm destruída por raid: o bloco continua no mundo mas desativado. */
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
     * Marca a farm como destruída por raid (state {@code destroyed=true}) sem
     * remover o bloco: nenhum onRemove, nenhum drop, nenhum evento de quebra —
     * apenas desativa a máquina. Bloco de proteção não é tocado.
     */
    public void destroyByRaid() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof FarmBase && !state.getValue(FarmBase.DESTROYED)) {
            level.setBlock(worldPosition, state.setValue(FarmBase.DESTROYED, true), 3);
        }
        status = false;
        isWorking = false;
        setChanged();
        level.sendBlockUpdated(worldPosition, state, level.getBlockState(worldPosition), 3);
    }

    // ==================== PROGRESSO OFFLINE (CATCH-UP) ====================

    /**
     * Calcula quantos ciclos a farm teria processado enquanto esteve
     * descarregada, usando o game time salvo como âncora. O intervalo de
     * referência é o ciclo de processo do manager ({@code getProcessCycleTicks});
     * se o manager ainda não for localizável (chunk carregando), o cálculo é
     * adiado para o primeiro {@link #drainCatchUp}.
     */
    private void prepareCatchUp() {
        if (level == null || level.isClientSide || lastProcessGameTime <= 0) {
            pendingCatchUpProcesses = 0;
            return;
        }
        // Farm destruída por raid não "retroproduz".
        if (isDestroyed()) {
            pendingCatchUpProcesses = 0;
            return;
        }
        // Anti-exploit: só concede catch-up se a farm estava DE FATO produzindo
        // no momento do descarregamento. Farm ligada mas parada (sem energia,
        // inputs obrigatórios ou capacidade) NÃO "retroproduz" nada depois que
        // o jogador colocar recursos — ela teria ficado ociosa o tempo todo.
        if (!isWorking) {
            pendingCatchUpProcesses = 0;
            return;
        }
        long elapsedTicks = level.getGameTime() - lastProcessGameTime;
        if (elapsedTicks <= 0) {
            pendingCatchUpProcesses = 0;
            return;
        }
        int maxCycles = Math.max(0, ManagerConfig.catch_up_max_cycles);
        if (maxCycles == 0) {
            pendingCatchUpProcesses = 0;
            return;
        }
        FarmManagerBlockEntity manager = findManager();
        if (manager == null) {
            // Manager ainda não localizável (ordem de load de chunks): adia o
            // cálculo para o drainCatchUp, quando o manager estará presente e
            // fornecerá o ciclo real. Evita usar um intervalo errado no backlog.
            pendingCatchUpProcesses = -1;
            return;
        }
        int interval = manager.getProcessCycleTicks();
        long cycles = elapsedTicks / interval;
        pendingCatchUpProcesses = (int) Math.min(cycles, maxCycles);
    }

    /**
     * Processa o backlog de produção offline em lotes pequenos por chamada
     * (limite {@code maxPerCall}), evitando que o servidor trave com muitos
     * processos no mesmo tick. O PRIMEIRO ciclo que falhar (energia, inputs
     * obrigatórios ou capacidade do estoque virtual esgotados) ABORTA todo o
     * backlog restante — a farm só "produziu" no tempo offline enquanto os
     * requisitos estiveram satisfeitos; não retoma retrogeração depois.
     *
     * @return quantidade de processos executados com sucesso
     */
    public int drainCatchUp(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids, int maxPerCall) {
        if (pendingCatchUpProcesses < 0) {
            prepareCatchUp();
        }
        if (pendingCatchUpProcesses <= 0 || level == null || level.isClientSide) {
            return 0;
        }

        int done = 0;
        int budget = Math.max(1, maxPerCall);
        while (pendingCatchUpProcesses > 0 && done < budget) {
            FarmResult result = process(managerInventory, managerEnergy, managerFluids);
            if (!result.isSuccess()) {
                // Aborta TODO o backlog restante: a farm só produz enquanto os
                // requisitos estão satisfeitos. Se quebrou no primeiro ciclo
                // (energia, inputs, capacidade), não havia como ela ter
                // continuado produzindo no tempo offline — retomar depois,
                // quando novos recursos chegarem, seria retrogeração de exploit.
                pendingCatchUpProcesses = 0;
                break;
            }
            done++;
            pendingCatchUpProcesses--;
        }

        if (done > 0) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        return done;
    }



    public void tick(Level pLevel, BlockPos pPos, BlockState pState) {
    }

    // ==================== NBT ====================

    /**
     * Serialização manual de stacks virtuais: o {@link ItemStack#save} passa pelo codec
     * vanilla que limita o count ao range [1;99] (lança IllegalStateException acima disso),
     * então stacks com mais de 99 itens não podem usar save/parse. Aqui o count é gravado
     * como int sem limite e os componentes (encantamentos, durabilidade, etc.) são preservados
     * via {@link DataComponentPatch}.
     */
    private static CompoundTag saveVirtualStack(ItemStack stack, HolderLookup.Provider registries) {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        nbt.putInt("count", stack.getCount());
        DataComponentPatch patch = stack.getComponentsPatch();
        if (!patch.isEmpty()) {
            DataComponentPatch.CODEC.encodeStart(NbtOps.INSTANCE, patch)
                    .result()
                    .ifPresent(encoded -> nbt.put("components", encoded));
        }
        return nbt;
    }

    private static ItemStack loadVirtualStack(CompoundTag nbt, HolderLookup.Provider registries) {
        ResourceLocation id = ResourceLocation.tryParse(nbt.getString("id"));
        Item item = id != null ? BuiltInRegistries.ITEM.get(id) : null;
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item, Math.max(1, nbt.getInt("count")));
        if (nbt.contains("components", Tag.TAG_COMPOUND)) {
            DataComponentPatch.CODEC.parse(NbtOps.INSTANCE, nbt.get("components"))
                    .resultOrPartial(err -> LOGGER.error("Falha ao carregar componentes de stack virtual: {}", err))
                    .ifPresent(stack::applyComponents);
        }
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("isWorking", isWorking);
        tag.putBoolean("status", status);
        tag.putBoolean("locked", locked);
        tag.putInt("totalProcesses", totalProcesses);
        tag.putInt("tier", tier);
        tag.putString("farmType", farmType);

        // lastGen (virtual, NBT completo)
        if (!lastGen.isEmpty()) {
            tag.put("lastGen", saveVirtualStack(lastGen, registries));
        } else {
            tag.remove("lastGen");
        }

        // Recursos virtuais por tipo (NBT completo preserva componentes/encantamentos)
        ListTag itemListTag = new ListTag();
        for (ItemStack stack : itemList) {
            if (stack.isEmpty())
                continue;
            itemListTag.add(saveVirtualStack(stack, registries));
        }
        tag.put("itemList", itemListTag);

        ListTag fluidListTag = new ListTag();
        for (FluidStack fluid : fluidList) {
            if (fluid.isEmpty())
                continue;
            fluidListTag.add(fluid.save(registries, new CompoundTag()));
        }
        tag.put("fluidList", fluidListTag);

        tag.putInt("itemCapacity", resourceItemCapacity);
        tag.putInt("fluidCapacity", resourceFluidCapacity);
        if (ownerUuid != null) {
            tag.putUUID("farm.owner", ownerUuid);
        }
        if (boundManagerPos != null) {
            tag.putInt("farm.boundManagerX", boundManagerPos.getX());
            tag.putInt("farm.boundManagerY", boundManagerPos.getY());
            tag.putInt("farm.boundManagerZ", boundManagerPos.getZ());
        }
        tag.putLong("farm.lastProcessGameTime", lastProcessGameTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        isWorking = tag.getBoolean("isWorking");
        status = tag.getBoolean("status");
        locked = tag.getBoolean("locked");
        totalProcesses = tag.getInt("totalProcesses");
        tier = Math.max(1, tag.getInt("tier"));
        farmType = tag.getString("farmType");

        // lastGen
        lastGen = ItemStack.EMPTY;
        if (tag.contains("lastGen", Tag.TAG_COMPOUND)) {
            lastGen = loadVirtualStack(tag.getCompound("lastGen"), registries);
        }

        // Recursos virtuais
        itemList.clear();
        ListTag itemListTag = tag.getList("itemList", Tag.TAG_COMPOUND);
        for (int i = 0; i < itemListTag.size(); i++) {
            ItemStack stack = loadVirtualStack(itemListTag.getCompound(i), registries);
            if (!stack.isEmpty()) {
                itemList.add(stack);
            }
        }

        // Fluidos virtuais
        fluidList.clear();
        ListTag fluidListTag = tag.getList("fluidList", Tag.TAG_COMPOUND);
        for (int i = 0; i < fluidListTag.size(); i++) {
            FluidStack fluid = FluidStack.parseOptional(registries, fluidListTag.getCompound(i));
            if (!fluid.isEmpty()) {
                fluidList.add(fluid);
            }
        }

        resourceItemCapacity = tag.getInt("itemCapacity");
        resourceFluidCapacity = tag.getInt("fluidCapacity");

        ownerUuid = tag.hasUUID("farm.owner") ? tag.getUUID("farm.owner") : null;

        if (tag.contains("farm.boundManagerX")) {
            boundManagerPos = new BlockPos(
                    tag.getInt("farm.boundManagerX"),
                    tag.getInt("farm.boundManagerY"),
                    tag.getInt("farm.boundManagerZ"));
        } else {
            boundManagerPos = null;
        }

        // Recalcula o backlog de progresso offline no primeiro drain após o load.
        lastProcessGameTime = tag.getLong("farm.lastProcessGameTime");
        pendingCatchUpProcesses = -1;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // Depois de recarregar do NBT, já deixa o backlog calculado (âncora =
        // instante do descarregamento registrado em onChunkUnloaded).
        if (level != null && !level.isClientSide && pendingCatchUpProcesses < 0) {
            prepareCatchUp();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        // Âncora explícita do descarregamento: o backlog offline só conta o tempo
        // realmente descarregado, sem o "rabo" ocioso enquanto a chunk esteve
        // carregada (último processo pode ter acontecido até um ciclo completo
        // do manager — maxProgress ticks — antes do descarregar).
        if (level != null && !level.isClientSide && lastProcessGameTime > 0) {
            lastProcessGameTime = level.getGameTime();
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
        super.onDataPacket(net, pkt, lookupProvider);
        if (pkt.getTag() != null) {
            loadAdditional(pkt.getTag(), lookupProvider);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        loadAdditional(tag, registries);
    }
}