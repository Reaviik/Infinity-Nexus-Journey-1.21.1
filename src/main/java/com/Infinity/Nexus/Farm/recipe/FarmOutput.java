package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Saída de item de uma receita de farm.
 * Suporta tags e itens via {@link Ingredient}:
 * <pre>
 * { "ingredient": "infinity_nexus_farm:copper_coin", "count": 1, "chance": 0.9 }
 * { "ingredient": { "tag": "minecraft:coals" }, "count": 2, "chance": 0.5 }
 * </pre>
 */
public record FarmOutput(Ingredient ingredient, int count, float chance) {

    public static final Codec<FarmOutput> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    FarmRecipeUtils.INGREDIENT_CODEC.fieldOf("ingredient").forGetter(FarmOutput::ingredient),
                    Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(FarmOutput::count),
                    Codec.floatRange(0.0f, 1.0f).optionalFieldOf("chance", 1.0f).forGetter(FarmOutput::chance)
            ).apply(inst, FarmOutput::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, FarmOutput> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, FarmOutput::ingredient,
                    ByteBufCodecs.VAR_INT, FarmOutput::count,
                    ByteBufCodecs.FLOAT, FarmOutput::chance,
                    FarmOutput::new
            );
}