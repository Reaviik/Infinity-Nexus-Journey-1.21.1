package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Ingrediente de item de uma receita de farm.
 * Suporta tags e itens via {@link Ingredient}:
 * <pre>
 * { "ingredient": "minecraft:torch", "count": 1, "chance": 0.1 }
 * { "ingredient": { "tag": "minecraft:coals" }, "count": 1, "chance": 0.1 }
 * </pre>
 */
public record FarmIngredient(Ingredient ingredient, int count, float chance) {

    public static final Codec<FarmIngredient> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    FarmRecipeUtils.INGREDIENT_CODEC.fieldOf("ingredient").forGetter(FarmIngredient::ingredient),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(FarmIngredient::count),
                    Codec.floatRange(0.0f, 1.0f).optionalFieldOf("chance", 1.0f).forGetter(FarmIngredient::chance)
            ).apply(inst, FarmIngredient::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, FarmIngredient> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, FarmIngredient::ingredient,
                    ByteBufCodecs.VAR_INT, FarmIngredient::count,
                    ByteBufCodecs.FLOAT, FarmIngredient::chance,
                    FarmIngredient::new
            );
}