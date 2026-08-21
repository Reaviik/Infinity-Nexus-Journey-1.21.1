package com.Infinity.Nexus.Farm.block.entity;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.ModBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlockEntities {
    public  static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, InfinityNexusFarm.MOD_ID);

    public static final Supplier<BlockEntityType<FarmManagerBlockEntity>> FARM_MANAGER_BE =
            BLOCK_ENTITY.register("farm_manager_block_entity", () -> BlockEntityType.Builder.of(
                    FarmManagerBlockEntity::new, ModBlocks.FARM_MANAGER.get()).build(null));

    public static final Supplier<BlockEntityType<CopperGolemPressBlockEntity>> COPPER_GOLEM_PRESS_BE =
            BLOCK_ENTITY.register("copper_golem_press_block_entity", () -> BlockEntityType.Builder.of(
                    CopperGolemPressBlockEntity::new, ModBlocks.COPPER_GOLEM_PRESS.get()).build(null));

    public static final Supplier<BlockEntityType<EnergyGeneratorBlockEntity>> ENERGY_GENERATOR_BE =
            BLOCK_ENTITY.register("energy_generator_block_entity", () -> BlockEntityType.Builder.of(
                    EnergyGeneratorBlockEntity::new, ModBlocks.ENERGY_GENERATOR.get()).build(null));

    public static final Supplier<BlockEntityType<GravelWasherBlockEntity>> GRAVEL_WASHER_BE =
            BLOCK_ENTITY.register("gravel_washer_block_entity", () -> BlockEntityType.Builder.of(
                    GravelWasherBlockEntity::new, ModBlocks.GRAVEL_WASHER.get()).build(null));

    public static final Supplier<BlockEntityType<LavaGeneratorBlockEntity>> LAVA_GENERATOR_BE =
            BLOCK_ENTITY.register("lava_generator_block_entity", () -> BlockEntityType.Builder.of(
                    LavaGeneratorBlockEntity::new, ModBlocks.LAVA_GENERATOR.get()).build(null));

    public static final Supplier<BlockEntityType<WarehouseBlockEntity>> WAREHOUSE_BE =
            BLOCK_ENTITY.register("warehouse_block_entity", () -> BlockEntityType.Builder.of(
                    WarehouseBlockEntity::new, ModBlocks.WAREHOUSE.get()).build(null));

    public static final Supplier<BlockEntityType<FluidWarehouseBlockEntity>> FLUID_WAREHOUSE_BE =
            BLOCK_ENTITY.register("fluid_warehouse_block_entity", () -> BlockEntityType.Builder.of(
                    FluidWarehouseBlockEntity::new, ModBlocks.FLUID_WAREHOUSE.get()).build(null));

    public static final Supplier<BlockEntityType<EnergyWarehouseBlockEntity>> ENERGY_WAREHOUSE_BE =
            BLOCK_ENTITY.register("energy_warehouse_block_entity", () -> BlockEntityType.Builder.of(
                    EnergyWarehouseBlockEntity::new, ModBlocks.ENERGY_WAREHOUSE.get()).build(null));

    public static final Supplier<BlockEntityType<WaterCondenserBlockEntity>> WATER_CONDENSER_BE =
            BLOCK_ENTITY.register("water_condenser_block_entity", () -> BlockEntityType.Builder.of(
                    WaterCondenserBlockEntity::new, ModBlocks.WATER_CONDENSER.get()).build(null));

    public static final Supplier<BlockEntityType<GreenhouseBlockEntity>> GREENHOUSE_BE =
            BLOCK_ENTITY.register("greenhouse_block_entity", () -> BlockEntityType.Builder.of(
                    GreenhouseBlockEntity::new, ModBlocks.GREENHOUSE.get()).build(null));

    public static final Supplier<BlockEntityType<FurnaceBlockEntity>> FURNACE_BE =
            BLOCK_ENTITY.register("furnace_block_entity", () -> BlockEntityType.Builder.of(
                    FurnaceBlockEntity::new, ModBlocks.FURNACE.get()).build(null));

    public static final Supplier<BlockEntityType<CrusherBlockEntity>> CRUSHER_BE =
            BLOCK_ENTITY.register("crusher_block_entity", () -> BlockEntityType.Builder.of(
                    CrusherBlockEntity::new, ModBlocks.CRUSHER.get()).build(null));

    public static final Supplier<BlockEntityType<QuarryBlockEntity>> QUARRY_BE =
            BLOCK_ENTITY.register("quarry_block_entity", () -> BlockEntityType.Builder.of(
                    QuarryBlockEntity::new, ModBlocks.QUARRY.get()).build(null));

    public static final Supplier<BlockEntityType<MelterBlockEntity>> MELTER_BE =
            BLOCK_ENTITY.register("melter_block_entity", () -> BlockEntityType.Builder.of(
                    MelterBlockEntity::new, ModBlocks.MELTER.get()).build(null));

    public static final Supplier<BlockEntityType<TurretBlockEntity>> TURRET_BE =
            BLOCK_ENTITY.register("turret_block_entity", () -> BlockEntityType.Builder.of(
                    TurretBlockEntity::new, ModBlocks.CANNON.get(), ModBlocks.BALLISTA.get()).build(null));

    public static final Supplier<BlockEntityType<FletcherBlockEntity>> FLETCHER_BE =
            BLOCK_ENTITY.register("fletcher_block_entity", () -> BlockEntityType.Builder.of(
                    FletcherBlockEntity::new, ModBlocks.FLETCHER.get()).build(null));

    public static final Supplier<BlockEntityType<TumblerBlockEntity>> TUMBLER_BE =
            BLOCK_ENTITY.register("tumbler_block_entity", () -> BlockEntityType.Builder.of(
                    TumblerBlockEntity::new, ModBlocks.TUMBLER.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY.register(eventBus);
    }
}
