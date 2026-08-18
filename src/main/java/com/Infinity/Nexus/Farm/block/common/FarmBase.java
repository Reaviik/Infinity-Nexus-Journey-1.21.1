package com.Infinity.Nexus.Farm.block.common;

import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.EnergyGeneratorBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FluidWarehouseBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.WarehouseBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.screen.warehouse.WarehouseMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.Optional;
import java.util.UUID;

public abstract class FarmBase extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected FarmBase(Properties properties) {
        super(properties);

        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected abstract MapCodec<? extends BaseEntityBlock> codec();

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // No 1.21.1 o client envia o pacote de interação para a main hand e, se não consumir,
        // também para a offhand. Sem este guard, a mensagem (e a coleta com shift) dispararia 2x.
        if (hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof BaseFarmBlockEntity farm) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                // Só o dono da farm pode coletar/inspecionar os recursos virtuais.
                UUID owner = farm.getOwnerUuid();
                if (owner != null && !owner.equals(player.getUUID())) {
                    player.sendSystemMessage(Component.translatable("message.farm.not_owner"));
                    return ItemInteractionResult.SUCCESS;
                }

                // Balde na mão: coleta até 1 balde (1000 mB) de fluido por interação.
                if (stack.is(Items.BUCKET) && farm.hasBucketableFluid()) {
                    ItemStack filled = farm.extractBucketFluid();
                    if (!filled.isEmpty()) {
                        // Captura o nome ANTES de addItem: o Inventory.add faz split
                        // do stack passado, deixando `filled` vazio → getDisplayName() = "Air".
                        Component filledName = filled.getHoverName();
                        stack.shrink(1);
                        if (!player.addItem(filled)) {
                            player.drop(filled, false);
                        }
                        player.sendSystemMessage(Component.translatable("message.farm.bucket_filled", filledName));
                        return ItemInteractionResult.SUCCESS;
                    }
                }

                // Balde cheio na mão: deposita o fluido do balde no Fluid Warehouse
                // (respeitando capacidade e limite de tipos). O balde volta vazio.
                if (!stack.is(Items.BUCKET) && farm instanceof FluidWarehouseBlockEntity) {
                    Optional<FluidStack> contained = FluidUtil.getFluidContained(stack);
                    if (contained.isPresent() && !contained.get().isEmpty() && contained.get().getAmount() >= 1000) {
                        FluidStack fluid = contained.get();
                        int filled = farm.fillVirtualFluid(fluid.copyWithAmount(1000), IFluidHandler.FluidAction.EXECUTE);
                        if (filled >= 1000) {
                            stack.shrink(1);
                            if (!player.addItem(new ItemStack(Items.BUCKET))) {
                                player.drop(new ItemStack(Items.BUCKET), false);
                            }
                            player.sendSystemMessage(Component.translatable("message.farm.bucket_deposited", fluid.getDisplayName()));
                            return ItemInteractionResult.SUCCESS;
                        }
                    }
                }

                // Warehouse: abre o popup de gerenciamento (limpar/coletar/armazenar).
                if (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity) {
                    openWarehouseMenu(serverPlayer, farm);
                    return ItemInteractionResult.SUCCESS;
                }
            }

            if (level.isClientSide && (farm instanceof WarehouseBlockEntity || farm instanceof FluidWarehouseBlockEntity)) {
                // Consome o clique também no cliente para não disparar duplo processamento.
                return ItemInteractionResult.SUCCESS;
            }

            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                // Balde na mão: a interação é exclusiva de fluido (encher/esvaziar),
                // já tratada acima. Não deposita a produção — senão a água que o
                // jogador queria coletar com o balde "some" para os warehouses e a
                // interação é consumida com a mensagem de depósito.
                if (stack.getItem() instanceof BucketItem) {
                    return ItemInteractionResult.SUCCESS;
                }
                if (serverPlayer.isShiftKeyDown()) {
                    // Shift-click NÃO manda mais para a data do player: recursos fora
                    // da whitelist "core" sumiam da overlay. Agora deposita nos
                    // warehouses conectados e, se sobrar, tenta o inventário real do
                    // manager; se não houver espaço, NÃO coleta — a produção fica na farm.
                    FarmManagerBlockEntity manager = farm.findManager();
                    if (manager == null) {
                        showFarmContents(farm, player);
                    } else {
                        int before = farm.getTotalItemCount() + farm.getTotalFluidAmount();
                        manager.depositFarmToWarehouses(pos);
                        manager.depositFarmToManagerInventory(pos);
                        int after = farm.getTotalItemCount() + farm.getTotalFluidAmount();
                        if (before == 0) {
                            player.sendSystemMessage(Component.translatable("message.farm.collect_empty"));
                        } else if (after == 0) {
                            player.sendSystemMessage(Component.translatable("message.farm.deposited"));
                        } else {
                            player.sendSystemMessage(Component.translatable("message.farm.deposit_full"));
                        }
                    }
                } else {
                    // Interação normal: deposita a produção nos warehouses conectados.
                    FarmManagerBlockEntity manager = farm.findManager();
                    if (manager != null && manager.depositFarmToWarehouses(pos)) {
                        player.sendSystemMessage(Component.translatable("message.farm.deposited"));
                    } else {
                        showFarmContents(farm, player);
                    }
                }
                return ItemInteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    /**
     * Abre o menu de gerenciamento do warehouse (popup limpar/coletar/armazenar).
     */
    private void openWarehouseMenu(ServerPlayer player, BaseFarmBlockEntity farm) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, p) -> new WarehouseMenu(containerId, inventory, farm),
                Component.literal(farm.getFarmType())), farm.getBlockPos());
    }

    /**
     * Mostra o conteúdo atual da farm (itens e fluidos) ao jogador, ou indica
     * que está vazia. No gerador de energia, mostra também a energia acumulada
     * no buffer interno. Usado quando não há para onde depositar.
     */
    private void showFarmContents(BaseFarmBlockEntity farm, Player player) {
        var items = farm.getItemList();
        var fluids = farm.getFluidList();
        long bufferedEnergy = 0;
        if (farm instanceof EnergyGeneratorBlockEntity generator) {
            bufferedEnergy = generator.getVirtualEnergy();
        }
        MutableComponent message = Component.literal(farm.getFarmType());
        if (items.isEmpty() && fluids.isEmpty() && bufferedEnergy <= 0) {
            message.append(Component.translatable("message.farm.empty_storage"));
        } else {
            for (ItemStack item : items) {
                String itemName = item.getDisplayName().getString().replace("[", "").replace("]", "");
                message.append(Component.translatable("message.farm.copper_golem_press_item_line", itemName, item.getCount()));
            }
            for (FluidStack fluid : fluids) {
                if (fluid.isEmpty()) {
                    continue;
                }
                String fluidName = fluid.getFluid().getFluidType().getDescription().getString();
                message.append(Component.translatable("message.farm.fluid_line", fluidName, fluid.getAmount()));
            }
            if (bufferedEnergy > 0) {
                message.append(Component.translatable("message.farm.energy_line", bufferedEnergy));
            }
        }
        player.sendSystemMessage(message);
    }

    /**
     * Restaura o tier e a quantidade de processos salvos na data do player
     * quando a farm foi quebrada anteriormente.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        if (!(placer instanceof Player player)) return;

        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof BaseFarmBlockEntity farm)) return;

        farm.setOwner(player.getUUID());

        PlayerFarmData.FarmData data = PlayerFarmData.takeFarmData(player, farm.getFarmType(), pos);
        if (data != null) {
            farm.setTier(data.tier());
            farm.setTotalProcesses(data.totalProcesses());
            farm.setSelectedRecipeId(data.recipeId());
            farm.setChanged();
        }
    }

    /**
     * Preserva os recursos virtuais quando a farm é destruída por algo que NÃO é
     * o jogador (explosão, fogo, pistão quebrando, etc.). O caso do jogador já é
     * tratado no {@link com.Infinity.Nexus.Farm.events.Listeners} (BreakEvent), que
     * esvazia a lista antes da remoção — aqui apenas dropamos o que sobrou.
     */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock())) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof BaseFarmBlockEntity farm) {
                farm.dropItemsInWorld(true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
