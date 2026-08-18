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

import java.util.List;

/**
 * Recipe da Fornalha (Furnace) - Uma receita por tier. Queima madeira com energia
 * para obter carvão (base da cadeia de energia da Era I).
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:furnace",
 *   "tier": 1,
 *   "energy": 40,
 *   "count": 1.0,
 *   "outputs": [ { "ingredient": "minecraft:coal", "count": 1, "chance": 1.0 } ],
 *   "inputs":  [ { "ingredient": { "tag": "minecraft:logs" }, "count": 1, "chance": 1.0 } ]
 * }
 * </pre>
 */
public record FurnaceRecipe(
        int tier,
        double energy,
        double count,
        List<FarmOutput> outputs,
        List<FarmIngredient> inputs,
        List<FluidOutput> fluidOutputs,
        List<FluidInput> fluidInputs
) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

    public FurnaceRecipe {
        outputs = outputs != null ? List.copyOf(outputs) : List.of();
        inputs = inputs != null ? List.copyOf(inputs) : List.of();
        fluidOutputs = fluidOutputs != null ? List.copyOf(fluidOutputs) : List.of();
        fluidInputs = fluidInputs != null ? List.copyOf(fluidInputs) : List.of();
    }

    @Override
    public boolean matches(OreMineRecipeInput input, Level level) {
        if (level.isClientSide()) {
            return false;
        }
        return input.getTierLevel() == this.tier;
    }

    @Override
    public ItemStack assemble(OreMineRecipeInput input, HolderLookup.Provider provider) {
        return getResultItem(provider);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        if (!outputs.isEmpty()) {
            return FarmRecipeUtils.getItemFromIngredient(outputs.get(0).ingredient(), outputs.get(0).count());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.FURNACE_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.FURNACE_RECIPE_TYPE.get();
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

    public static class Serializer implements RecipeSerializer<FurnaceRecipe> {

        public static final MapCodec<FurnaceRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        Codec.INT.fieldOf("tier").forGetter(FurnaceRecipe::tier),
                        Codec.DOUBLE.optionalFieldOf("energy", 0.0).forGetter(FurnaceRecipe::energy),
                        Codec.DOUBLE.optionalFieldOf("count", 1.0).forGetter(FurnaceRecipe::count),
                        Codec.list(FarmOutput.CODEC).optionalFieldOf("outputs", List.of()).forGetter(FurnaceRecipe::outputs),
                        Codec.list(FarmIngredient.CODEC).optionalFieldOf("inputs", List.of()).forGetter(FurnaceRecipe::inputs),
                        Codec.list(FluidOutput.CODEC).optionalFieldOf("fluidOutputs", List.of()).forGetter(FurnaceRecipe::fluidOutputs),
                        Codec.list(FluidInput.CODEC).optionalFieldOf("fluidInputs", List.of()).forGetter(FurnaceRecipe::fluidInputs)
                ).apply(inst, FurnaceRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, FurnaceRecipe> STREAM_CODEC =
                new StreamCodec<>() {
                    private static final StreamCodec<RegistryFriendlyByteBuf, List<FarmOutput>> OUTPUTS_CODEC =
                            FarmOutput.STREAM_CODEC.apply(ByteBufCodecs.list());
                    private static final StreamCodec<RegistryFriendlyByteBuf, List<FarmIngredient>> INPUTS_CODEC =
                            FarmIngredient.STREAM_CODEC.apply(ByteBufCodecs.list());
                    private static final StreamCodec<RegistryFriendlyByteBuf, List<FluidOutput>> FLUID_OUTPUTS_CODEC =
                            FluidOutput.STREAM_CODEC.apply(ByteBufCodecs.list());
                    private static final StreamCodec<RegistryFriendlyByteBuf, List<FluidInput>> FLUID_INPUTS_CODEC =
                            FluidInput.STREAM_CODEC.apply(ByteBufCodecs.list());

                    @Override
                    public FurnaceRecipe decode(RegistryFriendlyByteBuf buf) {
                        return new FurnaceRecipe(
                                ByteBufCodecs.VAR_INT.decode(buf),
                                buf.readDouble(),
                                buf.readDouble(),
                                OUTPUTS_CODEC.decode(buf),
                                INPUTS_CODEC.decode(buf),
                                FLUID_OUTPUTS_CODEC.decode(buf),
                                FLUID_INPUTS_CODEC.decode(buf)
                        );
                    }

                    @Override
                    public void encode(RegistryFriendlyByteBuf buf, FurnaceRecipe recipe) {
                        ByteBufCodecs.VAR_INT.encode(buf, recipe.tier());
                        buf.writeDouble(recipe.energy());
                        buf.writeDouble(recipe.count());
                        OUTPUTS_CODEC.encode(buf, recipe.outputs());
                        INPUTS_CODEC.encode(buf, recipe.inputs());
                        FLUID_OUTPUTS_CODEC.encode(buf, recipe.fluidOutputs());
                        FLUID_INPUTS_CODEC.encode(buf, recipe.fluidInputs());
                    }
                };

        @Override
        public MapCodec<FurnaceRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FurnaceRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}