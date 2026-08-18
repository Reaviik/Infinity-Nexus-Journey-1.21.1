package com.Infinity.Nexus.Farm.config;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = InfinityNexusFarm.MOD_ID)
public class Config
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue FARM_ENERGY_CAPACITY = BUILDER.comment("Define a quantidade de energia que o gerenciado de farms vai armazenar").defineInRange("manager_energy_capacity", 150000, 1, Integer.MAX_VALUE);
    private static final ModConfigSpec.IntValue FARM_ENERGY_TRANSFER = BUILDER.comment("Define a quantidade de energia que o gerenciado de farms vai transferir").defineInRange("manager_energy_transfer", 100000, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue FARMS_ITEM_RENDER_DISTANCE = BUILDER.comment("Define o valor da distancia entre o jogador e a farm para a renderização dos itens flutuantes").defineInRange("farm_item_render_distance", 16, 1, 64);

    public static final ModConfigSpec SPEC = BUILDER.build();



    public static volatile int farm_manager_energy_capacity;
    public static volatile int farm_manager_energy_transfer;

    public static volatile int farm_item_render_distance;


    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        farm_manager_energy_capacity = FARM_ENERGY_CAPACITY.get();
        farm_manager_energy_transfer = FARM_ENERGY_TRANSFER.get();

        farm_item_render_distance = FARMS_ITEM_RENDER_DISTANCE.get();
    }
}
