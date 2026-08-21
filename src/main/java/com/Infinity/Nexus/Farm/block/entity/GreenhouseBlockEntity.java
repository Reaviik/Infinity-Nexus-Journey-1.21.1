package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.recipe.FarmIngredient;
import com.Infinity.Nexus.Farm.recipe.FarmOutput;
import com.Infinity.Nexus.Farm.recipe.FarmRecipeUtils;
import com.Infinity.Nexus.Farm.recipe.GreenhouseRecipe;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import com.Infinity.Nexus.Farm.recipe.RecipeDisplayInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Estufa (Greenhouse) - farm da Era I que cultiva mudas com energia para obter
 * madeira e mudas (base da cadeia de energia). Consome mudas + energia do manager.
 */
public class GreenhouseBlockEntity extends BaseFarmBlockEntity {

    private ResourceLocation selectedRecipeId = null;

    /** Inputs de fato consumidos na última operação (para a animação visual). */
    private List<ItemStack> lastConsumedInputs = new ArrayList<>();

    public GreenhouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GREENHOUSE_BE.get(), pos, state);
        this.farmType = "Greenhouse";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.GREENHOUSE_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        GreenhouseRecipe recipe = getSelectedRecipe();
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
        GreenhouseRecipe recipe = getSelectedRecipe();
        return recipe != null ? (int) recipe.energy() : 0;
    }

    @Override
    public double getProductionRate() {
        GreenhouseRecipe recipe = getSelectedRecipe();
        return recipe != null ? recipe.count() : 0;
    }

    @Override
    protected List<ItemStack> produceItems(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        ItemStack produced = generateReward();
        if (produced.isEmpty()) {
            return new ArrayList<>();
        }
        return List.of(produced);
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

    @Override
    public boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        if (!status) return false;
        if (getSelectedRecipe() == null) return false;
        if (managerEnergy.getEnergyStored() < getEnergyPerOperation()) return false;
        if (!hasRequiredInputs(managerInventory)) return false;
        if (itemList.size() >= maxStorageTypes) return false;
        if (getTotalItemCount() >= getEffectiveItemCapacity()) return false;
        return true;
    }

    @Override
    public boolean hasRequiredInputs(IItemHandler inventory) {
        GreenhouseRecipe recipe = getSelectedRecipe();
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
        GreenhouseRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.inputs().isEmpty()) return true;

        if (!hasRequiredInputs(inventory)) return false;

        lastConsumedInputs = new ArrayList<>();
        for (FarmIngredient input : recipe.inputs()) {
            if (this.level != null && this.level.getRandom().nextDouble() >= input.chance()) continue;
            consumeItem(inventory, input.ingredient(), input.count());
            ItemStack item = FarmRecipeUtils.getItemFromIngredient(input.ingredient(), Math.max(1, input.count()));
            if (!item.isEmpty()) {
                lastConsumedInputs.add(item);
            }
        }
        return true;
    }

    /**
     * Só os inputs que foram de fato consumidos (a chance falha e não consome)
     * aparecem na animação manager -> greenhouse.
     */
    @Override
    protected List<ItemStack> getConsumedInputsForVisual() {
        return lastConsumedInputs;
    }

    /**
     * Gera a recompensa virtual baseada na receita do tier atual (outputs com
     * chance + count fracionado por operação).
     */
    private ItemStack generateReward() {
        GreenhouseRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.outputs().isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack produced = rollOutput(this.level, recipe.outputs());
        if (produced.isEmpty()) {
            isWorking = true;
            return ItemStack.EMPTY;
        }

        double rate = getProductionRate();
        int guaranteed = (int) Math.floor(rate);
        double chance = rate - guaranteed;

        int toGenerate = guaranteed;
        if (this.level != null && this.level.getRandom().nextDouble() < chance) {
            toGenerate++;
        }

        if (toGenerate < 1) {
            isWorking = true;
            return ItemStack.EMPTY;
        }

        long total = (long) produced.getCount() * toGenerate;
        produced.setCount((int) Math.min(total, Integer.MAX_VALUE));
        return produced;
    }

    // ==================== SELEÇÃO DE RECEITA ====================

    @Override
    public List<RecipeDisplayInfo> getRecipeDisplayInfoList() {
        List<RecipeDisplayInfo> list = new ArrayList<>();
        for (RecipeHolder<GreenhouseRecipe> holder : getAvailableRecipes()) {
            GreenhouseRecipe recipe = holder.value();

            List<ItemStack> outputs = new ArrayList<>();
            for (FarmOutput out : recipe.outputs()) {
                ItemStack stack = FarmRecipeUtils.getItemFromIngredient(out.ingredient(), Math.max(1, out.count()));
                if (!stack.isEmpty()) {
                    outputs.add(stack);
                }
            }

            List<ItemStack> inputs = new ArrayList<>();
            for (FarmIngredient in : recipe.inputs()) {
                ItemStack stack = FarmRecipeUtils.getItemFromIngredient(in.ingredient(), Math.max(1, in.count()));
                if (!stack.isEmpty()) {
                    inputs.add(stack);
                }
            }

            String name = outputs.isEmpty() ? holder.id().getPath() : outputs.get(0).getHoverName().getString();

            list.add(new RecipeDisplayInfo(
                    holder.id().toString(),
                    name,
                    outputs,
                    inputs,
                    new ArrayList<>(),
                    new ArrayList<>(),
                    (int) recipe.energy(),
                    recipe.tier()
            ));
        }
        return list;
    }

    @Override
    public String getSelectedRecipeId() {
        return selectedRecipeId != null ? selectedRecipeId.toString() : null;
    }

    @Override
    public void setSelectedRecipeId(String recipeId) {
        if (recipeId == null || recipeId.isEmpty()) {
            selectedRecipeId = null;
            setChanged();
            return;
        }
        ResourceLocation location = ResourceLocation.tryParse(recipeId);
        if (location == null)
            return;
        for (RecipeHolder<GreenhouseRecipe> holder : getAllRecipes()) {
            if (holder.id().equals(location) && holder.value().tier() <= tier) {
                selectedRecipeId = location;
                setChanged();
                return;
            }
        }
    }

    @Override
    public void cycleRecipe(int direction, Player player) {
        List<RecipeHolder<GreenhouseRecipe>> available = getAvailableRecipes().stream()
                .filter(holder -> player == null || PlayerFarmData.isRecipeUnlocked(player, holder.id().toString()))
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
            if (next < 0) next += available.size();
            if (next >= available.size()) next -= available.size();
        }
        selectedRecipeId = available.get(next).id();
        setChanged();
        sync();
    }

    public GreenhouseRecipe getSelectedRecipe() {
        if (selectedRecipeId == null)
            return null;
        for (RecipeHolder<GreenhouseRecipe> holder : getAllRecipes()) {
            if (holder.id().equals(selectedRecipeId) && holder.value().tier() <= tier) {
                return holder.value();
            }
        }
        return null;
    }

    public List<RecipeHolder<GreenhouseRecipe>> getAvailableRecipes() {
        return getAllRecipes().stream().filter(h -> h.value().tier() <= tier).toList();
    }

    private List<RecipeHolder<GreenhouseRecipe>> getAllRecipes() {
        if (level == null)
            return new ArrayList<>();
        return new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRecipes.GREENHOUSE_RECIPE_TYPE.get()));
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private ItemStack rollOutput(Level level, List<FarmOutput> outputs) {
        if (level == null) return ItemStack.EMPTY;

        List<FarmOutput> passed = new ArrayList<>();
        for (FarmOutput output : outputs) {
            if (level.getRandom().nextDouble() < output.chance()) {
                passed.add(output);
            }
        }
        if (passed.isEmpty()) return ItemStack.EMPTY;

        FarmOutput chosen = passed.get(level.getRandom().nextInt(passed.size()));
        ItemStack stack = FarmRecipeUtils.getItemFromIngredient(chosen.ingredient(), Math.max(1, chosen.count()));
        if (stack.isEmpty()) return ItemStack.EMPTY;
        return stack;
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