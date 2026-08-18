package com.Infinity.Nexus.Farm.block.common;

import com.Infinity.Nexus.Farm.block.entity.GravelWasherBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class GravelWasher extends FarmBase {

    public static final MapCodec<GravelWasher> CODEC = simpleCodec(GravelWasher::new);

    public GravelWasher(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GravelWasherBlockEntity(pos, state);
    }
}