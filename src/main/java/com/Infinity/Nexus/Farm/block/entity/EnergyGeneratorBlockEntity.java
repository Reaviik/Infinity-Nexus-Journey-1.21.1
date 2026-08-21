package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.recipe.EnergyRecipe;
import com.Infinity.Nexus.Farm.recipe.FarmRecipeUtils;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import com.Infinity.Nexus.Farm.recipe.RecipeDisplayInfo;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Energy Generator - farm que transforma combustível sólido em energia.
 * <p>
 * Lógica de funcionamento:
 * <ol>
 *   <li><b>Transfere energia do buffer interno</b> para o manager sempre que houver
 *       energia no buffer E espaço no manager (prioridade máxima);</li>
 *   <li><b>Queima combustível</b> se houver espaço no buffer interno E combustível
 *       disponível no inventário do manager — independente do estado do manager;</li>
 *   <li><b>Para de processar</b> apenas quando ambos o buffer interno e o manager
 *       estiverem cheios (ou não houver combustível).</li>
 * </ol>
 */
public class EnergyGeneratorBlockEntity extends BaseFarmBlockEntity {

    /** Capacidade do buffer interno de energia do gerador (10k FE). */
    public static final long ENERGY_CAPACITY = 10_000L;

    private long virtualEnergy = 0L;

    /** Última quantidade de energia gerada/transferida por operação (para a GUI do manager). */
    private int lastEnergyGenerated = 0;

    /** Receita (combustível) selecionada no overlay; null = modo automático (qualquer combustível desbloqueado). */
    private ResourceLocation selectedRecipeId = null;

    public EnergyGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_GENERATOR_BE.get(), pos, state);
        this.farmType = "Energy Generator";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.ENERGY_GENERATOR_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
        // Inicia o gerador ligado por padrão
        this.status = true;
    }

    /**
     * Energia gerada por operação (exibida como "Energy FE/op" na GUI do manager).
     */
    @Override
    public int getEnergyPerOperation() {
        return lastEnergyGenerated;
    }

    /**
     * Combustíveis aceitos pelas receitas do gerador (para exibição no overlay).
     */
    @Override
    public List<ItemStack> getRequiredInputs() {
        List<ItemStack> fuels = new ArrayList<>();
        for (RecipeHolder<EnergyRecipe> holder : getAllRecipeHolders()) {
            ItemStack stack = FarmRecipeUtils.getItemFromIngredient(holder.value().fuel(), 1);
            if (!stack.isEmpty()) {
                fuels.add(stack);
            }
        }
        return fuels;
    }

    @Override
    public boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        if(!status){
            return false;
        }

        if (virtualEnergy > 0 && canReceiveEnergy(managerEnergy)) {
            return true;
        }

        if (virtualEnergy < ENERGY_CAPACITY && findFuelRecipe(managerInventory, managerEnergy) != null) {
            return true;
        }

        return false;
    }

    /**
     * Fluxo exclusivo do gerador: transfere o buffer interno e depois queima combustível.
     * <p>
     * NUNCA extrai energia do manager — o gerador só produz. O combustível é consumido
     * sempre que o buffer interno tiver espaço para receber TODA a geração da receita;
     * quando o buffer enche, o gerador pausa até o manager receber a energia acumulada.
     */
    @Override
    public FarmResult process(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        boolean didAnything = false;
        boolean shouldContinue = true;

        // 1) PRIORIDADE MÁXIMA: Entrega a energia do buffer ao manager
        if (virtualEnergy > 0 && canReceiveEnergy(managerEnergy)) {
            int maxSend = (int) Math.min(virtualEnergy, Integer.MAX_VALUE);
            int simulated = managerEnergy.receiveEnergy(maxSend, true);
            if (simulated > 0) {
                int received = managerEnergy.receiveEnergy(simulated, false);
                virtualEnergy -= received;
                if (received > 0) {
                    lastEnergyGenerated = received;
                    isWorking = true;
                    didAnything = true;
                }
            }
        }

        // 2) Queima combustível se houver espaço no buffer
        //    (não depende do status do manager - pode acumular no buffer)
        if (shouldContinue && virtualEnergy < ENERGY_CAPACITY) {
            EnergyRecipe recipe = findFuelRecipe(managerInventory, managerEnergy);
            if (recipe != null) {
                // Verifica se a geração cabe inteira no espaço livre do buffer
                long freeBuffer = ENERGY_CAPACITY - virtualEnergy;
                if (recipe.generated() <= freeBuffer) {
                    consumeItem(managerInventory, recipe.fuel(), 1);
                    notifyFuelConsumed(recipe);
                    virtualEnergy = Math.min(ENERGY_CAPACITY, virtualEnergy + recipe.generated());
                    lastEnergyGenerated = recipe.generated();
                    isWorking = true;
                    incrementTotalProcesses();
                    if (level != null && !level.isClientSide) {
                        lastProcessGameTime = level.getGameTime();
                    }
                    didAnything = true;
                }
            }
        }

        // Se não fez nada, marca como não trabalhando
        if (!didAnything) {
            isWorking = false;
            return new FarmResult(null, null, false, "Nada para processar: " +
                    (virtualEnergy >= ENERGY_CAPACITY && !canReceiveEnergy(managerEnergy) ?
                            "Buffer e manager cheios" : "Sem combustível"));
        }

        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return new FarmResult(null, null, true, "Energia gerada/transferida");
    }

    /**
     * Animação visual: o combustível consumido do manager voa até o gerador
     * (acumulado no scan do manager e enviado em batch).
     */
    private void notifyFuelConsumed(EnergyRecipe recipe) {
        if (level == null || level.isClientSide) {
            return;
        }
        FarmManagerBlockEntity manager = findManager();
        if (manager == null) {
            return;
        }
        ItemStack fuel = FarmRecipeUtils.getItemFromIngredient(recipe.fuel(), 1);
        if (fuel.isEmpty()) {
            return;
        }
        manager.addToss(manager.getBlockPos(), worldPosition, fuel);
    }

    private boolean canReceiveEnergy(IEnergyStorage managerEnergy) {
        return managerEnergy.canReceive()
                && managerEnergy.getEnergyStored() < managerEnergy.getMaxEnergyStored();
    }

    /**
     * Combustível cuja geração cabe inteira no espaço livre do buffer interno
     * (não depende do espaço do manager). Receitas com desbloqueio de datapack
     * só são usadas se o dono da farm as liberou no manager.
     */
    private EnergyRecipe findFuelRecipe(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        // Só busca combustível se o buffer não estiver cheio
        long freeBuffer = ENERGY_CAPACITY - virtualEnergy;
        if (freeBuffer <= 0) {
            return null;
        }

        for (RecipeHolder<EnergyRecipe> holder : getAllRecipeHolders()) {
            if (!matchesSelection(holder)) {
                continue;
            }
            EnergyRecipe recipe = holder.value();

            // A geração deve caber inteira no espaço livre do buffer
            if (recipe.generated() > freeBuffer) {
                continue;
            }

            // Verifica se a receita está desbloqueada
            if (!isFuelUnlocked(holder.id())) {
                continue;
            }

            // Verifica se tem combustível suficiente no inventário do manager
            if (hasEnoughItems(managerInventory, recipe.fuel(), 1)) {
                return recipe;
            }
        }
        return null;
    }

    /**
     * Com uma receita selecionada, apenas ela é queimada; sem seleção (modo automático),
     * qualquer combustível desbloqueado serve.
     */
    private boolean matchesSelection(RecipeHolder<EnergyRecipe> holder) {
        return selectedRecipeId == null || holder.id().equals(selectedRecipeId);
    }

    /**
     * Mesma regra do manager ({@link FarmManagerBlockEntity#processFarms}): receita sem
     * desbloqueio de datapack sempre disponível; com desbloqueio, exige que o dono da farm
     * a tenha liberado (dono offline bloqueia, igual ao manager).
     */
    private boolean isFuelUnlocked(ResourceLocation recipeId) {
        if (RecipeUnlockRegistry.getById(recipeId.toString()) == null) {
            return true;
        }
        if (ownerUuid == null || level == null || level.isClientSide) {
            return true;
        }
        Player owner = level.getPlayerByUUID(ownerUuid);
        if (owner == null) {
            return false;
        }
        return PlayerFarmData.getUnlockedRecipes(owner).contains(recipeId.toString());
    }

    private List<RecipeHolder<EnergyRecipe>> getAllRecipeHolders() {
        if (level == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRecipes.ENERGY_GENERATOR_RECIPE_TYPE.get()));
    }

    @Override
    public FarmInfo getFarmInfo() {
        return new FarmInfo(
                this.farmType,
                0.0,
                this.status,
                this.lastEnergyGenerated,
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

    // ==================== SELEÇÃO DE RECEITA (OVERLAY) ====================

    @Override
    public String getSelectedRecipeId() {
        return selectedRecipeId != null ? selectedRecipeId.toString() : null;
    }

    @Override
    public void setSelectedRecipeId(String recipeId) {
        if (recipeId == null || recipeId.isEmpty()) {
            selectedRecipeId = null;
            setChanged();
            sync();
            return;
        }
        ResourceLocation location = ResourceLocation.tryParse(recipeId);
        if (location == null) {
            return;
        }
        for (RecipeHolder<EnergyRecipe> holder : getAllRecipeHolders()) {
            if (holder.id().equals(location)) {
                selectedRecipeId = location;
                setChanged();
                sync();
                return;
            }
        }
    }

    @Override
    public void cycleRecipe(int direction, Player player) {
        List<RecipeHolder<EnergyRecipe>> available = getAllRecipeHolders().stream()
                .filter(holder -> player == null || isFuelUnlocked(holder.id()))
                .toList();
        if (available.isEmpty()) {
            selectedRecipeId = null;
            setChanged();
            sync();
            return;
        }
        int current = -1;
        if (selectedRecipeId != null) {
            for (int i = 0; i < available.size(); i++) {
                if (available.get(i).id().equals(selectedRecipeId)) {
                    current = i;
                    break;
                }
            }
        }
        int next;
        if (current < 0) {
            next = direction > 0 ? 0 : available.size() - 1;
        } else {
            next = current + direction;
            if (next < 0) {
                next += available.size();
            }
            if (next >= available.size()) {
                next -= available.size();
            }
        }
        selectedRecipeId = available.get(next).id();
        setChanged();
        sync();
    }

    /**
     * Cada combustível é uma "receita" exibível: inputs = combustível, outputs = vazio
     * (a energia gerada aparece na linha própria do overlay).
     */
    @Override
    public List<RecipeDisplayInfo> getRecipeDisplayInfoList() {
        List<RecipeDisplayInfo> list = new ArrayList<>();
        for (RecipeHolder<EnergyRecipe> holder : getAllRecipeHolders()) {
            EnergyRecipe recipe = holder.value();
            List<ItemStack> inputs = new ArrayList<>();
            ItemStack fuel = FarmRecipeUtils.getItemFromIngredient(recipe.fuel(), 1);
            if (!fuel.isEmpty()) {
                inputs.add(fuel);
            }
            list.add(new RecipeDisplayInfo(
                    holder.id().toString(),
                    fuel.isEmpty() ? holder.id().getPath() : fuel.getHoverName().getString(),
                    new ArrayList<>(),
                    inputs,
                    new ArrayList<>(),
                    new ArrayList<>(),
                    recipe.generated(),
                    recipe.tier()
            ));
        }
        return list;
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public long getVirtualEnergy() {
        return virtualEnergy;
    }

    // ==================== NBT ====================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("virtualEnergy", virtualEnergy);
        tag.putInt("lastEnergyGenerated", lastEnergyGenerated);
        if (selectedRecipeId != null) {
            tag.putString("selectedRecipeId", selectedRecipeId.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        virtualEnergy = Math.max(0L, tag.getLong("virtualEnergy"));
        lastEnergyGenerated = Math.max(0, tag.getInt("lastEnergyGenerated"));
        selectedRecipeId = tag.contains("selectedRecipeId", net.minecraft.nbt.Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString("selectedRecipeId"))
                : null;
    }
}