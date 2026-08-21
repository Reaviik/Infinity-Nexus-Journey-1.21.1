package com.Infinity.Nexus.Farm;

import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.api.RegisterFarmTypeEvent;
import com.Infinity.Nexus.Farm.block.ModBlocks;
import com.Infinity.Nexus.Farm.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Farm.component.CoreDataComponents;
import com.Infinity.Nexus.Farm.config.Config;
import com.Infinity.Nexus.Farm.config.ManagerConfig;
import com.Infinity.Nexus.Farm.entity.ModEntities;
import com.Infinity.Nexus.Farm.items.ModItems;
import com.Infinity.Nexus.Farm.networking.ModMessages;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import com.Infinity.Nexus.Farm.screen.ModMenuTypes;
import com.Infinity.Nexus.Farm.screen.manager.ManagerScreen;
import com.Infinity.Nexus.Farm.screen.warehouse.WarehouseScreen;
import com.Infinity.Nexus.Farm.tab.ModTab;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.slf4j.Logger;

@Mod(InfinityNexusFarm.MOD_ID)
public class InfinityNexusFarm {
    public static final String MOD_ID = "infinity_nexus_farm";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String PREFIX = "§f[§bINF§f]: ";

    private final IEventBus modEventBus;

    public InfinityNexusFarm(IEventBus modEventBus, ModContainer modContainer) {
        this.modEventBus = modEventBus;

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModTab.register(modEventBus);

        ModRecipes.register(modEventBus);

        CoreDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);

        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModEntities.register(modEventBus);

        modEventBus.register(ModMessages.class);
        modEventBus.addListener((RegisterFarmTypeEvent event) -> ModFarmTypes.register(event));
        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::registerScreens);


        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC,MOD_ID+"/Config.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, ManagerConfig.SPEC,MOD_ID+"/ManagerConfig.toml");
    }

    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.FARM_MANAGER_MENU.get(), ManagerScreen::new);
        event.register(ModMenuTypes.WAREHOUSE_MENU.get(), WarehouseScreen::new);
    }


    private void setup(final FMLCommonSetupEvent event)
    {
        RegisterFarmTypeEvent farmTypeEvent = new RegisterFarmTypeEvent();
        modEventBus.post(farmTypeEvent);
        farmTypeEvent.getFarmTypes().forEach(FarmTypeRegistry::register);

        LOGGER.info("   §4_____§5_   __§9__________§3_   ______§b_______  __");
        LOGGER.info("  §4/_  _§5/ | / §9/ ____/  _§3/ | / /  _§b/_  __| \\/ /");
        LOGGER.info("   §4/ /§5/  |/ §9/ /_   / /§3/  |/ // /  §b/ /   \\  / ");
        LOGGER.info(" §4_/ /§5/ /|  §9/ __/ _/ /§3/ /|  // /  §b/ /    / /  ");
        LOGGER.info("§4/___§5/_/ |_§9/_/   /___§3/_/ |_/___/ §b/_/    /_/   ");
        LOGGER.info("§b             Infinty Nexus Farm");

    }
}
