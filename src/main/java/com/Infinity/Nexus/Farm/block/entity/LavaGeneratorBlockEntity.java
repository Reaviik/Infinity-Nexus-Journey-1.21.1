package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.recipe.FarmIngredient;
import com.Infinity.Nexus.Farm.recipe.FarmRecipeUtils;
import com.Infinity.Nexus.Farm.recipe.LavaGeneratorRecipe;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Lava Generator - farm da Era I que transforma energia do manager em lava no
 * tanque de fluido do manager (logística de fluido da cadeia do cobre).
 * <p>
 * Ao contrário das farms de item, este block entity NÃO produz recursos
 * virtuais: o {@code process()} é sobrescrito por completo e, por chamada,
 * extrai a energia da receita do manager e enche o tanque de fluido do manager
 * com a lava da receita.
 */
public class LavaGeneratorBlockEntity extends BaseFarmBlockEntity {

    /** Receita (energia -> lava) selecionada no overlay; null = modo automático. */
    private ResourceLocation selectedRecipeId = null;

    public LavaGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAVA_GENERATOR_BE.get(), pos, state);
        this.farmType = "Lava Generator";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.LAVA_GENERATOR_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        if (recipe == null) return new ArrayList<>();
        List<ItemStack> inputs = new ArrayList<>();
        for (FarmIngredient input : recipe.inputs()) {
            ItemStack stack = FarmRecipeUtils.getItemFromIngredient(input.ingredient(), Math.max(1, input.count()));
            if (!stack.isEmpty()) {
                inputs.add(stack);
            }
        }
        return inputs;
    }

    @Override
    public int getEnergyPerOperation() {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        return recipe != null ? recipe.energyCost() : 0;
    }

    @Override
    public double getProductionRate() {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        return recipe != null ? recipe.lava() : 0;
    }

    @Override
    public boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        if (!status) return false;
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        if (recipe == null) return false;
        if (managerEnergy.getEnergyStored() < recipe.energyCost()) return false;
        if (!hasRequiredInputs(managerInventory)) return false;
        FluidStack lava = recipe.fluidOutputs().isEmpty() ? FluidStack.EMPTY : recipe.fluidOutputs().get(0).fluid();
        if (lava.isEmpty()) return false;
        // Armazena no próprio storage virtual: para de produzir quando o tanque interno está cheio.
        int total = getTotalFluidAmount();
        if (total + lava.getAmount() > getEffectiveFluidCapacity()) return false;
        boolean typePresent = fluidList.stream().anyMatch(f -> f.getFluid() == lava.getFluid());
        return typePresent || fluidList.size() < maxStorageTypes;
    }

    @Override
    public boolean hasRequiredInputs(IItemHandler inventory) {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.inputs().isEmpty()) return true;

        for (FarmIngredient input : recipe.inputs()) {
            if (!hasEnoughItems(inventory, input.ingredient(), input.count())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean consumeRequiredInputs(IItemHandler inventory) {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.inputs().isEmpty()) return true;

        if (!hasRequiredInputs(inventory)) return false;

        for (FarmIngredient input : recipe.inputs()) {
            if (this.level != null && this.level.getRandom().nextDouble() >= input.chance()) continue;
            consumeItem(inventory, input.ingredient(), input.count());
        }
        return true;
    }

    /**
     * Fluxo exclusivo do gerador de lava: extrai energia do manager e armazena a
     * lava no próprio storage virtual (capacidade baseada no tier). Só consome
     * energia quando a lava da receita cabe inteira no tanque interno.
     */
    @Override
    public FarmResult process(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        LavaGeneratorRecipe recipe = getSelectedRecipe();
        if (recipe == null) {
            isWorking = false;
            return new FarmResult(null, null, false, "Nenhuma receita selecionada");
        }
        FluidStack lava = recipe.fluidOutputs().isEmpty() ? FluidStack.EMPTY : recipe.fluidOutputs().get(0).fluid();
        if (lava.isEmpty()) {
            isWorking = false;
            return new FarmResult(null, null, false, "Receita sem lava");
        }

        // Simula a extração de energia antes de consumir.
        int simulatedExtract = managerEnergy.extractEnergy(recipe.energyCost(), true);
        if (simulatedExtract < recipe.energyCost()) {
            isWorking = false;
            return new FarmResult(null, null, false, "Energia insuficiente");
        }

        // Só produz se a lava da operação inteira couber no tanque interno.
        if (!canAddProducedFluids(List.of(lava))) {
            isWorking = false;
            return new FarmResult(null, null, false, "Tanque interno cheio");
        }

        // Consome os inputs de item da receita (ex.: cobblestone/netherrack).
        if (!consumeRequiredInputs(managerInventory)) {
            isWorking = false;
            return new FarmResult(null, null, false, "Recurso específico insuficiente");
        }

        managerEnergy.extractEnergy(recipe.energyCost(), false);
        addProducedFluids(List.of(lava));

        isWorking = true;
        incrementTotalProcesses();
        if (level != null && !level.isClientSide) {
            lastProcessGameTime = level.getGameTime();
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return new FarmResult(null, null, true, "Lava gerada");
    }

    @Override
    public FarmInfo getFarmInfo() {
        return new FarmInfo(
                this.farmType,
                0.0,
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
        for (RecipeHolder<LavaGeneratorRecipe> holder : getAllRecipeHolders()) {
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
        List<RecipeHolder<LavaGeneratorRecipe>> available = getAvailableRecipes().stream()
                .filter(holder -> player == null || isRecipeUnlocked(holder.id()))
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
     * Mesma regra do manager: receita sem desbloqueio de datapack sempre
     * disponível; com desbloqueio, exige que o dono a tenha liberado.
     */
    private boolean isRecipeUnlocked(ResourceLocation recipeId) {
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
        return com.Infinity.Nexus.Farm.client.PlayerFarmData.getUnlockedRecipes(owner).contains(recipeId.toString());
    }

    @Override
    public List<RecipeDisplayInfo> getRecipeDisplayInfoList() {
        List<RecipeDisplayInfo> list = new ArrayList<>();
        for (RecipeHolder<LavaGeneratorRecipe> holder : getAvailableRecipes()) {
            LavaGeneratorRecipe recipe = holder.value();

            List<ItemStack> inputs = new ArrayList<>();
            for (FarmIngredient in : recipe.inputs()) {
                ItemStack stack = FarmRecipeUtils.getItemFromIngredient(in.ingredient(), Math.max(1, in.count()));
                if (!stack.isEmpty()) {
                    inputs.add(stack);
                }
            }

            list.add(new RecipeDisplayInfo(
                    holder.id().toString(),
                    holder.id().getPath(),
                    new ArrayList<>(),
                    inputs,
                    recipe.fluidOutputs().stream().map(f -> f.fluid()).toList(),
                    new ArrayList<>(),
                    recipe.energyCost(),
                    recipe.tier()
            ));
        }
        return list;
    }

    private List<RecipeHolder<LavaGeneratorRecipe>> getAllRecipeHolders() {
        if (level == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRecipes.LAVA_GENERATOR_RECIPE_TYPE.get()));
    }

    /**
     * Receitas disponíveis para o tier atual da farm (todas com tier &lt;= tier da farm).
     */
    public List<RecipeHolder<LavaGeneratorRecipe>> getAvailableRecipes() {
        return getAllRecipeHolders().stream().filter(h -> h.value().tier() <= tier).toList();
    }

    public LavaGeneratorRecipe getSelectedRecipe() {
        if (selectedRecipeId == null) {
            return null;
        }
        for (RecipeHolder<LavaGeneratorRecipe> holder : getAllRecipeHolders()) {
            if (holder.id().equals(selectedRecipeId) && holder.value().tier() <= tier) {
                return holder.value();
            }
        }
        return null;
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ==================== NBT ====================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (selectedRecipeId != null) {
            tag.putString("selectedRecipeId", selectedRecipeId.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        selectedRecipeId = tag.contains("selectedRecipeId", net.minecraft.nbt.Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString("selectedRecipeId"))
                : null;
    }
}