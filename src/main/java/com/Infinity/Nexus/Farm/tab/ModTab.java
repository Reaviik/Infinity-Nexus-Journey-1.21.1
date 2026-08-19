package com.Infinity.Nexus.Farm.tab;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.block.ModBlocks;
import com.Infinity.Nexus.Farm.items.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModTab {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InfinityNexusFarm.MOD_ID);

    public static final Supplier<CreativeModeTab> NEXUS_TAB_UPGRADES = CREATIVE_MODE_TABS.register("infinity_nexus_farm",//Tab Name
                                                                //Tab Icon
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.GUIDE_ME.get()))
                    //Tab Title
                    .title(Component.translatable("itemGroup.infinity_nexus_farm"))
                    .displayItems((pParameters, pOutput) -> {
                        pOutput.accept(ModItems.GUIDE_ME);
                        pOutput.accept(ModBlocks.FARM_MANAGER);
                        pOutput.accept(ModBlocks.COPPER_GOLEM_PRESS);
                        pOutput.accept(ModBlocks.ENERGY_GENERATOR);
                        pOutput.accept(ModBlocks.GRAVEL_WASHER);
                        pOutput.accept(ModBlocks.LAVA_GENERATOR);
                        pOutput.accept(ModBlocks.WAREHOUSE);
                        pOutput.accept(ModBlocks.FLUID_WAREHOUSE);
                        pOutput.accept(ModBlocks.WATER_CONDENSER);
                        pOutput.accept(ModBlocks.GREENHOUSE);
                        pOutput.accept(ModBlocks.FURNACE);
                        pOutput.accept(ModBlocks.CRUSHER);
                        pOutput.accept(ModBlocks.QUARRY);
                        pOutput.accept(ModBlocks.MELTER);
                        //===================================
                        pOutput.accept(ModBlocks.FARM_FLOOR);
                        //===================================
                        pOutput.accept(ModItems.COPPER_COIN);
                        pOutput.accept(ModItems.ASTRAL_DIAMOND);
                        pOutput.accept(ModItems.DEW_PEARL);
                        pOutput.accept(ModItems.EDEN_FRAGMENT);
                        pOutput.accept(ModItems.SUN_COIN);
                        pOutput.accept(ModItems.SHINE_SILVER);
                        pOutput.accept(ModItems.GOLD_BAR);
                        pOutput.accept(ModItems.ETERNAL_PLATINUM);
                        //===================================
                        pOutput.accept(ModItems.WOOD_LOG);
                        pOutput.accept(ModItems.CHARCOAL);
                        pOutput.accept(ModItems.RICH_COBBLESTONE);
                        pOutput.accept(ModItems.RAW_GRAVEL);
                        pOutput.accept(ModItems.COPPER_AGGREGATE);
                        pOutput.accept(ModItems.COPPER_PIECE);

                    })
                    .build());
    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}