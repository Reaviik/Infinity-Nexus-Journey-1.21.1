package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Recipe "vazia" do Energy Warehouse (bateria). Assim como o item/fluid
 * Warehouse, o armazém de energia não processa nada por conta própria: é o
 * banco de energia da base, alimentado pela produção de energia das farms
 * (ex.: Energy Generator). Esta receita existe apenas para o farm ter um
 * {@link RecipeType} registrado (exigência do {@link com.Infinity.Nexus.Farm.api.FarmType})
 * e aparecer consistentemente no JEI/overlay.
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:energy_warehouse",
 *   "tier": 1
 * }
 * </pre>
 */
public record EnergyWarehouseRecipe(int tier) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

    @Override
    public double energy() {
        return 0.0;
    }

    @Override
    public double count() {
        return 0.0;
    }

    @Override
    public List<FarmIngredient> inputs() {
        return List.of();
    }

    @Override
    public List<FarmOutput> outputs() {
        return List.of();
    }

    @Override
    public boolean matches(OreMineRecipeInput input, Level level) {
        return !level.isClientSide();
    }

    @Override
    public ItemStack assemble(OreMineRecipeInput input, HolderLookup.Provider provider) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ENERGY_WAREHOUSE_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ENERGY_WAREHOUSE_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<EnergyWarehouseRecipe> {

        public static final MapCodec<EnergyWarehouseRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        com.mojang.serialization.Codec.INT.optionalFieldOf("tier", 1).forGetter(EnergyWarehouseRecipe::tier)
                ).apply(inst, EnergyWarehouseRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, EnergyWarehouseRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, EnergyWarehouseRecipe::tier,
                        EnergyWarehouseRecipe::new
                );

        @Override
        public MapCodec<EnergyWarehouseRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnergyWarehouseRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}