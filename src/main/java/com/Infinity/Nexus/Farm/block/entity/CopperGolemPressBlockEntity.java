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
import com.Infinity.Nexus.Farm.recipe.FluidInput;
import com.Infinity.Nexus.Farm.recipe.FluidOutput;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import com.Infinity.Nexus.Farm.recipe.OreMineRecipe;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

public class CopperGolemPressBlockEntity extends BaseFarmBlockEntity {

    private ResourceLocation selectedRecipeId = null;

    public CopperGolemPressBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COPPER_GOLEM_PRESS_BE.get(), pos, state);
        this.farmType = "Copper Golem Press";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.COPPER_GOLEM_PRESS_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        OreMineRecipe recipe = getSelectedRecipe();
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

    /**
     * Energia por operação vinda da receita selecionada.
     */
    @Override
    public int getEnergyPerOperation() {
        OreMineRecipe recipe = getSelectedRecipe();
        return recipe != null ? (int) recipe.energy() : 0;
    }

    /**
     * Produção por operação vinda da receita selecionada (aceita números quebrados).
     */
    @Override
    public double getProductionRate() {
        OreMineRecipe recipe = getSelectedRecipe();
        return recipe != null ? recipe.count() : 0;
    }

    /**
     * Gera a recompensa virtual baseada na receita do tier atual.
     * O fluxo comum (energia, inputs, armazenamento) fica no template {@link BaseFarmBlockEntity#process}.
     */
    @Override
    protected List<ItemStack> produceItems(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        ItemStack produced = generateReward();
        if (produced.isEmpty()) {
            return new ArrayList<>();
        }
        return List.of(produced);
    }

    /**
     * Gera os fluidos de saída da receita (chance por operação).
     */
    @Override
    protected List<FluidStack> produceFluids(IItemHandler managerInventory, IEnergyStorage managerEnergy) {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.fluidOutputs().isEmpty()) {
            return new ArrayList<>();
        }
        List<FluidStack> produced = new ArrayList<>();
        for (FluidOutput output : recipe.fluidOutputs()) {
            if (output.fluid().isEmpty()) continue;
            if (this.level != null && this.level.getRandom().nextDouble() >= output.chance()) continue;
            produced.add(output.fluid().copy());
        }
        return produced;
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
        if (!hasFluidInputs(managerFluids)) return false;
        if (itemList.size() >= maxStorageTypes) return false;
        if (getTotalItemCount() >= getEffectiveItemCapacity()) return false;
        if (resourceFluidCapacity > 0 && (fluidList.size() >= maxStorageTypes || getTotalFluidAmount() >= getEffectiveFluidCapacity())) return false;
        return true;
    }

    /**
     * Verifica se os fluidos exigidos pela receita (ex.: lava) estão no tanque do manager.
     */
    @Override
    protected boolean hasFluidInputs(IFluidHandler managerFluids) {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.fluidInputs().isEmpty()) return true;
        if (managerFluids == null) return false;
        for (FluidInput input : recipe.fluidInputs()) {
            if (input.fluid().isEmpty()) continue;
            if (managerFluids.drain(input.fluid(), IFluidHandler.FluidAction.SIMULATE).getAmount() < input.fluid().getAmount()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Consome os fluidos exigidos pela receita (com chance por operação) do tanque do manager.
     */
    @Override
    protected boolean consumeFluidInputs(IFluidHandler managerFluids) {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.fluidInputs().isEmpty()) return true;
        if (managerFluids == null) return false;
        if (!hasFluidInputs(managerFluids)) return false;
        for (FluidInput input : recipe.fluidInputs()) {
            if (input.fluid().isEmpty()) continue;
            if (this.level != null && this.level.getRandom().nextDouble() >= input.chance()) continue;
            managerFluids.drain(input.fluid(), IFluidHandler.FluidAction.EXECUTE);
        }
        return true;
    }

    /**
     * Verifica se todos os inputs da receita selecionada estão disponíveis no inventário.
     */
    @Override
    public boolean hasRequiredInputs(IItemHandler inventory) {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.inputs().isEmpty()) return true;

        for (FarmIngredient input : recipe.inputs()) {
            if (!hasEnoughItems(inventory, input.ingredient(), input.count())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Consome os inputs da receita selecionada, cada um com sua chance de ser consumido.
     */
    @Override
    public boolean consumeRequiredInputs(IItemHandler inventory) {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.inputs().isEmpty()) return true;

        // Garante que tudo está disponível antes de consumir
        if (!hasRequiredInputs(inventory)) return false;

        for (FarmIngredient input : recipe.inputs()) {
            if (this.level != null && this.level.getRandom().nextDouble() >= input.chance()) continue;
            consumeItem(inventory, input.ingredient(), input.count());
        }
        return true;
    }

    /**
     * Gera recompensa virtual baseada na receita do tier atual.
     * O item é definido pelos outputs da receita (com chance), e a quantidade
     * por operação respeita o count da receita (números quebrados:
     * 0.3 = 30% acumulativo por operação, 4.4 = 440%).
     */
    private ItemStack generateReward() {
        OreMineRecipe recipe = getSelectedRecipe();
        if (recipe == null || recipe.outputs().isEmpty()) {
            return ItemStack.EMPTY;
        }

        // Rola os outputs da receita pela chance
        ItemStack produced = rollOutput(this.level, recipe.outputs());
        if (produced.isEmpty()) {
            isWorking = true;
            return ItemStack.EMPTY;
        }

        // count da receita opera com números quebrados:
        // 1.2 = 1 garantido + 20% de chance de +1
        double rate = getProductionRate();
        int guaranteed = (int) Math.floor(rate);
        double chance = rate - guaranteed; // parte fracionada (0..1)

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

    /**
     * Receitas disponíveis para o tier atual, resolvidas para exibição
     * no overlay/JEI (desacopla o cliente de {@link OreMineRecipe}).
     */
    @Override
    public List<RecipeDisplayInfo> getRecipeDisplayInfoList() {
        List<RecipeDisplayInfo> list = new ArrayList<>();
        for (RecipeHolder<OreMineRecipe> holder : getAvailableRecipes()) {
            OreMineRecipe recipe = holder.value();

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
                    recipe.fluidOutputs().stream().map(FluidOutput::fluid).toList(),
                    recipe.fluidInputs().stream().map(FluidInput::fluid).toList(),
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
        for (RecipeHolder<OreMineRecipe> holder : getAllRecipes()) {
            if (holder.id().equals(location) && holder.value().tier() <= tier) {
                selectedRecipeId = location;
                setChanged();
                return;
            }
        }
    }

    @Override
    public void cycleRecipe(int direction, Player player) {
        List<RecipeHolder<OreMineRecipe>> available = getAvailableRecipes().stream()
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

    /**
     * Receita atualmente selecionada (null se nenhuma selecionada ou inválida para o tier).
     */
    public OreMineRecipe getSelectedRecipe() {
        if (selectedRecipeId == null)
            return null;
        for (RecipeHolder<OreMineRecipe> holder : getAllRecipes()) {
            if (holder.id().equals(selectedRecipeId) && holder.value().tier() <= tier) {
                return holder.value();
            }
        }
        return null;
    }

    /**
     * Receitas disponíveis para o tier atual da farm (todas com tier &lt;= tier da farm).
     */
    public List<RecipeHolder<OreMineRecipe>> getAvailableRecipes() {
        return getAllRecipes().stream().filter(h -> h.value().tier() <= tier).toList();
    }

    private List<RecipeHolder<OreMineRecipe>> getAllRecipes() {
        if (level == null)
            return new ArrayList<>();
        return new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRecipes.COPPER_GOLEM_PRESS_RECIPE_TYPE.get()));
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Rola os outputs da receita pelas chances individuais e escolhe
     * um aleatório entre os que passaram.
     */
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