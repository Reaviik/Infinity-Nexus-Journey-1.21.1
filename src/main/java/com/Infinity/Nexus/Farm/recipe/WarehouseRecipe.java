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
 * Recipe "vazia" do Warehouse. O warehouse não processa/produz nada por conta
 * própria: é o banco de recursos da base, alimentado pelo auto-sort do manager.
 * Esta receita existe apenas para o warehouse ter um {@link RecipeType} registrado
 * (exigência do {@link com.Infinity.Nexus.Farm.api.FarmType}) e aparecer
 * consistentemente no JEI/overlay.
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:warehouse",
 *   "tier": 1
 * }
 * </pre>
 */
public record WarehouseRecipe(int tier) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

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
        return ModRecipes.WAREHOUSE_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.WAREHOUSE_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<WarehouseRecipe> {

        public static final MapCodec<WarehouseRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        com.mojang.serialization.Codec.INT.optionalFieldOf("tier", 1).forGetter(WarehouseRecipe::tier)
                ).apply(inst, WarehouseRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, WarehouseRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        net.minecraft.network.codec.ByteBufCodecs.VAR_INT, WarehouseRecipe::tier,
                        WarehouseRecipe::new
                );

        @Override
        public MapCodec<WarehouseRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WarehouseRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}