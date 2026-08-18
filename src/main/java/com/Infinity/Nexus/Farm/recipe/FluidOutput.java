package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Output de fluido de uma receita de farm (chance de ser gerado por operação).
 * <pre>
 * { "fluid": { "fluid": "minecraft:water", "amount": 100 }, "chance": 0.8 }
 * </pre>
 */
public record FluidOutput(FluidStack fluid, float chance) {

    public static final Codec<FluidOutput> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    FarmRecipeUtils.FLUID_STACK_CODEC.fieldOf("fluid").forGetter(FluidOutput::fluid),
                    Codec.FLOAT.optionalFieldOf("chance", 1.0f).forGetter(FluidOutput::chance)
            ).apply(inst, FluidOutput::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidOutput> STREAM_CODEC =
            StreamCodec.composite(
                    FluidStack.STREAM_CODEC, FluidOutput::fluid,
                    ByteBufCodecs.FLOAT, FluidOutput::chance,
                    FluidOutput::new
            );
}