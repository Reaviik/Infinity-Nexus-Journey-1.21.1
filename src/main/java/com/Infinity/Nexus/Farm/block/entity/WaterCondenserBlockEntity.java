package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.ModFarmTypes;
import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.component.FarmInfo;
import com.Infinity.Nexus.Farm.component.FarmResult;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import com.Infinity.Nexus.Farm.recipe.RecipeDisplayInfo;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.recipe.WaterCondenserRecipe;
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
 * Water Condenser - farm da Era I que captura água da atmosfera e a condensa
 * usando energia do manager (base da cadeia de fluidos). O jogador NÃO coloca
 * água nele: ele gera água do "ar" com energia.
 * <p>
 * Ao contrário das farms de item, este block entity NÃO produz recursos
 * virtuais de item: o {@code process()} é sobrescrito por completo e, por
 * chamada, extrai a energia da receita do manager e enche o storage virtual
 * da farm com a água da receita.
 */
public class WaterCondenserBlockEntity extends BaseFarmBlockEntity {

    /** Receita (energia -> água) selecionada no overlay; null = modo automático. */
    private ResourceLocation selectedRecipeId = null;

    public WaterCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATER_CONDENSER_BE.get(), pos, state);
        this.farmType = "Water Condenser";
        FarmType farmTypeInfo = FarmTypeRegistry.get(ModFarmTypes.WATER_CONDENSER_ID);
        FarmDefinition definition = farmTypeInfo != null
                ? FarmDefinitionReloadListener.getOrDefault(farmTypeInfo.id(), farmTypeInfo.definition())
                : FarmDefinition.DEFAULT;
        this.resourceFluidCapacity = definition.fluidCapacity();
        this.resourceItemCapacity = definition.itemCapacity();
        this.maxStorageTypes = definition.maxStorageTypes();
    }

    @Override
    public List<ItemStack> getRequiredInputs() {
        return new ArrayList<>();
    }

    @Override
    public int getEnergyPerOperation() {
        WaterCondenserRecipe recipe = getSelectedRecipe();
        return recipe != null ? recipe.energyCost() : 0;
    }

    @Override
    public double getProductionRate() {
        WaterCondenserRecipe recipe = getSelectedRecipe();
        if (recipe == null) return 0;
        return recipe.water() * (isRaining() ? 1.5 : 1.0);
    }

    /**
     * Dias chuvosos aceleram a condensação: +50% de água por operação.
     */
    private boolean isRaining() {
        return level != null && level.isRaining();
    }

    /**
     * Água efetiva por operação (com bônus de chuva), usada no processamento.
     */
    private int effectiveWater(WaterCondenserRecipe recipe) {
        return (int) Math.round(recipe.water() * (isRaining() ? 1.5 : 1.0));
    }

    @Override
    public boolean canProcess(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        if (!status) return false;
        WaterCondenserRecipe recipe = getSelectedRecipe();
        if (recipe == null) return false;
        if (managerEnergy.getEnergyStored() < recipe.energyCost()) return false;
        if (recipe.water() <= 0) return false;
        // Armazena no próprio storage virtual: para de produzir quando o tanque interno está cheio.
        int amount = effectiveWater(recipe);
        FluidStack water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amount);
        int total = getTotalFluidAmount();
        if (total + water.getAmount() > getEffectiveFluidCapacity()) return false;
        boolean typePresent = fluidList.stream().anyMatch(f -> f.getFluid() == water.getFluid());
        return typePresent || fluidList.size() < maxStorageTypes;
    }

    /**
     * Fluxo exclusivo do condensador de água: extrai energia do manager e armazena
     * a água no próprio storage virtual (capacidade baseada no tier). Só consome
     * energia quando a água da receita cabe inteira no tanque interno.
     */
    @Override
    public FarmResult process(IItemHandler managerInventory, IEnergyStorage managerEnergy, IFluidHandler managerFluids) {
        WaterCondenserRecipe recipe = getSelectedRecipe();
        if (recipe == null) {
            isWorking = false;
            return new FarmResult(null, null, false, "Nenhuma receita selecionada");
        }
        if (recipe.water() <= 0) {
            isWorking = false;
            return new FarmResult(null, null, false, "Receita sem água");
        }

        // Simula a extração de energia antes de consumir.
        int simulatedExtract = managerEnergy.extractEnergy(recipe.energyCost(), true);
        if (simulatedExtract < recipe.energyCost()) {
            isWorking = false;
            return new FarmResult(null, null, false, "Energia insuficiente");
        }

        // Água efetiva com bônus de chuva; só produz se couber inteira no tanque interno.
        FluidStack water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, effectiveWater(recipe));
        if (!canAddProducedFluids(List.of(water))) {
            isWorking = false;
            return new FarmResult(null, null, false, "Tanque interno cheio");
        }

        managerEnergy.extractEnergy(recipe.energyCost(), false);
        addProducedFluids(List.of(water));

        isWorking = true;
        incrementTotalProcesses();
        if (level != null && !level.isClientSide) {
            lastProcessGameTime = level.getGameTime();
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return new FarmResult(null, null, true, "Água condensada");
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
        for (RecipeHolder<WaterCondenserRecipe> holder : getAllRecipeHolders()) {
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
        List<RecipeHolder<WaterCondenserRecipe>> available = getAllRecipeHolders().stream()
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
        for (RecipeHolder<WaterCondenserRecipe> holder : getAllRecipeHolders()) {
            WaterCondenserRecipe recipe = holder.value();
            list.add(new RecipeDisplayInfo(
                    holder.id().toString(),
                    holder.id().getPath(),
                    new ArrayList<>(),
                    new ArrayList<>(),
                    recipe.fluidOutputs().stream().map(f -> f.fluid()).toList(),
                    new ArrayList<>(),
                    recipe.energyCost(),
                    recipe.tier()
            ));
        }
        return list;
    }

    private List<RecipeHolder<WaterCondenserRecipe>> getAllRecipeHolders() {
        if (level == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRecipes.WATER_CONDENSER_RECIPE_TYPE.get()));
    }

    public WaterCondenserRecipe getSelectedRecipe() {
        if (selectedRecipeId == null) {
            return null;
        }
        for (RecipeHolder<WaterCondenserRecipe> holder : getAllRecipeHolders()) {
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