package com.Infinity.Nexus.Farm.block.common;

import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Farm.config.ManagerConfig;
import com.Infinity.Nexus.Farm.raid.RaidManager;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class FarmManager extends FarmBase {

    public static final MapCodec<FarmManager> CODEC =
            simpleCodec(FarmManager::new);

    public FarmManager(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        VoxelShape shape = Shapes.empty();
        shape = Shapes.join(shape, Shapes.box(0, 0, 0, 1, 1.1, 1), BooleanOp.OR);
        return shape;
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving) {
        if (pState.getBlock() != pNewState.getBlock()) {
            BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
            if (blockEntity instanceof FarmManagerBlockEntity manager) {
                // Dropar o inventário armazenado (com slot 49 incluso)
                manager.drops();
                // Dropar o próprio manager em um único item com os dados preservados
                if (!pLevel.isClientSide) {
                    ItemStack stack = new ItemStack(pState.getBlock());
                    manager.writeManagerDataToItem(stack);
                    popResource(pLevel, pPos, stack);
                }
            }
        }
        super.onRemove(pState, pLevel, pPos, pNewState, pIsMoving);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Durante uma raid ativa que cobre este manager, NENHUMA interação é
        // permitida (abrir menu, reparar...) — o jogador não pode interferir.
        if (RaidManager.isUnderRaidProtection(level, pos)) {
            if (!level.isClientSide) {
                player.sendSystemMessage(Component.translatable("message.farm.raid_blocks_interaction"));
            }
            return ItemInteractionResult.SUCCESS;
        }
        // Bloco destruído por raid: a única interação é reparar pagando o custo da config.
        if (isDestroyed(state)) {
            return repairDestroyed(level, pos, state, player, ManagerConfig.getManagerRepairCost());
        }
        if (!level.isClientSide) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof FarmManagerBlockEntity farmManager) {
                player.openMenu(farmManager, pos);
                return ItemInteractionResult.sidedSuccess(true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new FarmManagerBlockEntity(pPos, pState);
    }

    /**
     * Restaura o tier, a quantidade de processos e a energia salvos no NBT do item
     * quando o manager foi quebrado anteriormente.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        if (!(placer instanceof Player player)) return;

        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof FarmManagerBlockEntity manager)) return;

        manager.setOwner(player.getUUID());
        manager.readManagerDataFromItem(stack);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.FARM_MANAGER_BE.get(),
                (pLevel1, pPos, pState1, pBlockEntity) -> pBlockEntity.tick(pLevel1, pPos, pState1));
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof MenuProvider) {
            return (MenuProvider) entity;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> components, TooltipFlag tooltipFlag) {
        if (Screen.hasShiftDown()) {
            components.add(Component.translatable("item.infinity_nexus_farm.farm_manager_description"));
        } else {
            components.add(Component.translatable("tooltip.infinity_nexus.pressShift"));
        }
        super.appendHoverText(stack, context, components, tooltipFlag);
    }
}
