package com.Infinity.Nexus.Farm.block;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.common.*;
import com.Infinity.Nexus.Farm.items.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(InfinityNexusFarm.MOD_ID);

    public static final DeferredBlock<Block> FARM_MANAGER = registerBlock("farm_manager", () -> new FarmManager(BlockBehaviour.Properties.of().strength(2.0f, 6.0f).sound(SoundType.STONE).mapColor(MapColor.STONE)));

    public static final DeferredBlock<Block> COPPER_GOLEM_PRESS = registerBlock("copper_golem_press", () -> new OreMine(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> ENERGY_GENERATOR = registerBlock("energy_generator", () -> new EnergyGenerator(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    public static final DeferredBlock<Block> GRAVEL_WASHER = registerBlock("gravel_washer", () -> new GravelWasher(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> LAVA_GENERATOR = registerBlock("lava_generator", () -> new LavaGenerator(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> WAREHOUSE = registerBlock("warehouse", () -> new Warehouse(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0f).sound(SoundType.WOOD)));

    public static final DeferredBlock<Block> FLUID_WAREHOUSE = registerBlock("fluid_warehouse", () -> new FluidWarehouse(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(3.0f).sound(SoundType.GLASS).noOcclusion()));

    public static final DeferredBlock<Block> ENERGY_WAREHOUSE = registerBlock("energy_warehouse", () -> new EnergyWarehouse(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(3.0f).sound(SoundType.METAL).noOcclusion()));

    public static final DeferredBlock<Block> WATER_CONDENSER = registerBlock("water_condenser", () -> new WaterCondenser(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0f).sound(SoundType.GLASS).noOcclusion()));

    public static final DeferredBlock<Block> GREENHOUSE = registerBlock("greenhouse", () -> new Greenhouse(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(3.0f).sound(SoundType.GRASS).noOcclusion()));

    public static final DeferredBlock<Block> FURNACE = registerBlock("furnace", () -> new Furnace(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> CRUSHER = registerBlock("crusher", () -> new Crusher(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> QUARRY = registerBlock("quarry", () -> new Quarry(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    public static final DeferredBlock<Block> MELTER = registerBlock("melter", () -> new Melter(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    //Defesa (canhão/balista atiram nos mobs da raid; config em data/<ns>/turret/)
    public static final DeferredBlock<Block> CANNON = registerBlock("cannon", () -> new Cannon(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredBlock<Block> BALLISTA = registerBlock("ballista", () -> new Ballista(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0f).sound(SoundType.WOOD).noOcclusion()));

    //Munição das defesas (fabricadas com energia)
    public static final DeferredBlock<Block> FLETCHER = registerBlock("fletcher", () -> new Fletcher(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<Block> TUMBLER = registerBlock("tumbler", () -> new Tumbler(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f).sound(SoundType.STONE).noOcclusion()));

    //Others
    public static final DeferredBlock<Block> FARM_FLOOR = registerBlock("farm_floor", () -> new FarmFloor(BlockBehaviour.Properties.of().strength(2.0f, 6.0f).sound(SoundType.COPPER).mapColor(MapColor.STONE)));
    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
