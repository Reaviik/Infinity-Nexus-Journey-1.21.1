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
 * Recipe do Water Condenser: transforma energia (FE) do manager em água no
 * tanque de fluido do manager. Como o Lava Generator, NÃO produz recursos
 * virtuais de item: o {@code process()} sobrescrito extrai energia do manager
 * e enche o storage virtual da farm com a água da receita.
 * <pre>
 * {
 *   "type": "infinity_nexus_farm:water_condenser",
 *   "tier": 1,
 *   "energy": 100,
 *   "water": 200
 * }
 * </pre>
 */
public record WaterCondenserRecipe(int tier, int energyCost, int water) implements IFarmRecipe, Recipe<OreMineRecipeInput> {

    @Override
    public double energy() {
        return energyCost;
    }

    @Override
    public double count() {
        return 1.0;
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
    public List<FluidOutput> fluidOutputs() {
        if (water <= 0) {
            return List.of();
        }
        return List.of(new FluidOutput(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, water), 1.0f));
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
        return ModRecipes.WATER_CONDENSER_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.WATER_CONDENSER_RECIPE_TYPE.get();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    // ============ SERIALIZER ============

    public static class Serializer implements RecipeSerializer<WaterCondenserRecipe> {

        public static final MapCodec<WaterCondenserRecipe> CODEC = RecordCodecBuilder.mapCodec(inst ->
                inst.group(
                        Codec.INT.fieldOf("tier").forGetter(WaterCondenserRecipe::tier),
                        Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("energy", 0).forGetter(WaterCondenserRecipe::energyCost),
                        Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("water", 0).forGetter(WaterCondenserRecipe::water)
                ).apply(inst, WaterCondenserRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, WaterCondenserRecipe> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, WaterCondenserRecipe::tier,
                        ByteBufCodecs.VAR_INT, WaterCondenserRecipe::energyCost,
                        ByteBufCodecs.VAR_INT, WaterCondenserRecipe::water,
                        WaterCondenserRecipe::new
                );

        @Override
        public MapCodec<WaterCondenserRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WaterCondenserRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}