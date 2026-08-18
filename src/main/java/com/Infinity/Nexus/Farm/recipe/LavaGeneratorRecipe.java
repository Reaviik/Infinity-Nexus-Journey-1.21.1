package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Recipe do Lava Generator: transforma energia (FE) do manager em lava no tanque
 * de fluido do manager. A partir do rework da Era I, receitas podem exigir inputs
 * de item (T1: cobblestone; T2: netherrack da Pedreira) além da energia.
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:lava_generator",
 *   "tier": 1,
 *   "energy": 150,
 *   "lava": 200,
 *   "inputs": [ { "ingredient": "minecraft:cobblestone", "count": 1, "chance": 1.0 } ]
 * }
 * </pre>
 */
public record LavaGeneratorRecipe(
        int tier,
        int energyCost,
        int lava,
        List<FarmIngredient> inputs
) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

    public LavaGeneratorRecipe {
        inputs = inputs != null ? List.copyOf(inputs) : List.of();
    }

    public LavaGeneratorRecipe(int tier, int energyCost, int lava) {
        this(tier, energyCost, lava, List.of());
    }

    @Override
    public double energy() {
        return energyCost;
    }

    @Override
    public double count() {
        return 1.0;
    }

    @Override
    public List<FarmOutput> outputs() {
        return List.of();
    }

    @Override
    public List<FluidOutput> fluidOutputs() {
        if (lava <= 0) {
            return List.of();
        }
        return List.of(new FluidOutput(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, lava), 1.0f));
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
        return ModRecipes.LAVA_GENERATOR_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.LAVA_GENERATOR_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (FarmIngredient input : inputs) {
            list.add(input.ingredient());
        }
        return list;
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<LavaGeneratorRecipe> {

        public static final MapCodec<LavaGeneratorRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        Codec.INT.fieldOf("tier").forGetter(LavaGeneratorRecipe::tier),
                        Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("energy", 0).forGetter(LavaGeneratorRecipe::energyCost),
                        Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("lava", 0).forGetter(LavaGeneratorRecipe::lava),
                        Codec.list(FarmIngredient.CODEC).optionalFieldOf("inputs", List.of()).forGetter(LavaGeneratorRecipe::inputs)
                ).apply(inst, LavaGeneratorRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, LavaGeneratorRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, LavaGeneratorRecipe::tier,
                        ByteBufCodecs.VAR_INT, LavaGeneratorRecipe::energyCost,
                        ByteBufCodecs.VAR_INT, LavaGeneratorRecipe::lava,
                        FarmIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), LavaGeneratorRecipe::inputs,
                        LavaGeneratorRecipe::new
                );

        @Override
        public MapCodec<LavaGeneratorRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LavaGeneratorRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}