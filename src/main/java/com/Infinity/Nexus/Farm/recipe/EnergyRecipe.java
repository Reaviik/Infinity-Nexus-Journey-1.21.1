package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Recipe do Energy Generator: transforma um combustível sólido em energia.
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:energy_generator",
 *   "fuel":   { "tag": "minecraft:coals" },
 *   "energy": 10000
 * }
 * </pre>
 * {@code fuel} aceita item, tag ou array via {@link Ingredient}.
 * {@code energy} é a quantidade de FE gerada ao consumir 1 unidade de combustível.
 */
public record EnergyRecipe(Ingredient fuel, int generated) implements IFarmRecipe, Recipe<CraftingInput> {

    public EnergyRecipe {
        fuel = fuel != null ? fuel : Ingredient.EMPTY;
    }

    @Override
    public int tier() {
        return 1;
    }

    @Override
    public double energy() {
        return 0.0;
    }

    @Override
    public double count() {
        return 1.0;
    }

    @Override
    public List<FarmIngredient> inputs() {
        return List.of(new FarmIngredient(fuel, 1, 1.0f));
    }

    @Override
    public List<FarmOutput> outputs() {
        return List.of();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !level.isClientSide();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider provider) {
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
        return ModRecipes.ENERGY_GENERATOR_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ENERGY_GENERATOR_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(fuel);
        return list;
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<EnergyRecipe> {

        public static final MapCodec<EnergyRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        FarmRecipeUtils.INGREDIENT_CODEC.fieldOf("fuel").forGetter(EnergyRecipe::fuel),
                        com.mojang.serialization.Codec.intRange(1, Integer.MAX_VALUE)
                                .optionalFieldOf("energy", 10000)
                                .forGetter(EnergyRecipe::generated)
                ).apply(inst, EnergyRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, EnergyRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        Ingredient.CONTENTS_STREAM_CODEC, EnergyRecipe::fuel,
                        ByteBufCodecs.VAR_INT, EnergyRecipe::generated,
                        EnergyRecipe::new
                );

        @Override
        public MapCodec<EnergyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnergyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}