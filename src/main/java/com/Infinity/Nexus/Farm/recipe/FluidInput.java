package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Input de fluido de uma receita de farm (chance de ser consumido por operação).
 * <pre>
 * { "fluid": { "fluid": "minecraft:water", "amount": 100 }, "chance": 0.5 }
 * </pre>
 */
public record FluidInput(FluidStack fluid, float chance) {

    public static final Codec<FluidInput> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    FarmRecipeUtils.FLUID_STACK_CODEC.fieldOf("fluid").forGetter(FluidInput::fluid),
                    Codec.FLOAT.optionalFieldOf("chance", 1.0f).forGetter(FluidInput::chance)
            ).apply(inst, FluidInput::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidInput> STREAM_CODEC =
            StreamCodec.composite(
                    FluidStack.STREAM_CODEC, FluidInput::fluid,
                    ByteBufCodecs.FLOAT, FluidInput::chance,
                    FluidInput::new
            );
}