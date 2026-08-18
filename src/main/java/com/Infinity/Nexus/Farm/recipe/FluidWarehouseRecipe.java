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
 * Recipe "vazia" do Fluid Warehouse (banco de líquidos). Assim como o item
 * Warehouse, o armazém de líquido não processa nada por conta própria: é o
 * banco de fluidos da base, alimentado pela produção de fluidos das farms
 * (ex.: lava do Lava Generator). Esta receita existe apenas para o farm ter um
 * {@link RecipeType} registrado (exigência do {@link com.Infinity.Nexus.Farm.api.FarmType})
 * e aparecer consistentemente no JEI/overlay.
 * <p>
 * Variantes futuras de storage seguem o mesmo padrão (ex.: Vapor Warehouse,
 * Mana Warehouse quando houver geração de mana).
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:fluid_warehouse",
 *   "tier": 1
 * }
 * </pre>
 */
public record FluidWarehouseRecipe(int tier) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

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
        return ModRecipes.FLUID_WAREHOUSE_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.FLUID_WAREHOUSE_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<FluidWarehouseRecipe> {

        public static final MapCodec<FluidWarehouseRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        com.mojang.serialization.Codec.INT.optionalFieldOf("tier", 1).forGetter(FluidWarehouseRecipe::tier)
                ).apply(inst, FluidWarehouseRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, FluidWarehouseRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, FluidWarehouseRecipe::tier,
                        FluidWarehouseRecipe::new
                );

        @Override
        public MapCodec<FluidWarehouseRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FluidWarehouseRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}