package com.Infinity.Nexus.Farm;

import com.Infinity.Nexus.Farm.api.FarmDefinition;
import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.RegisterFarmTypeEvent;
import com.Infinity.Nexus.Farm.block.ModBlocks;
import com.Infinity.Nexus.Farm.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Farm.recipe.ModRecipes;
import net.minecraft.resources.ResourceLocation;

/**
 * Farm types nativos da Infinity Nexus Farm.
 * <p>
 * O Copper Golem Press é a referência de implementação para addons:
 * registra um {@link FarmType} completo (bloco, block entity, receitas e definição)
 * usando exatamente o mesmo fluxo que um addon usaria.
 */
public final class ModFarmTypes {

    public static final ResourceLocation COPPER_GOLEM_PRESS_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "copper_golem_press");

    public static final ResourceLocation ENERGY_GENERATOR_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "energy_generator");

    public static final ResourceLocation GRAVEL_WASHER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "gravel_washer");

    public static final ResourceLocation LAVA_GENERATOR_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "lava_generator");

    public static final ResourceLocation WAREHOUSE_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "warehouse");

    public static final ResourceLocation FLUID_WAREHOUSE_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "fluid_warehouse");

    public static final ResourceLocation ENERGY_WAREHOUSE_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "energy_warehouse");

    public static final ResourceLocation WATER_CONDENSER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "water_condenser");

    public static final ResourceLocation GREENHOUSE_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "greenhouse");

    public static final ResourceLocation FURNACE_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "furnace");

    public static final ResourceLocation CRUSHER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "crusher");

    public static final ResourceLocation QUARRY_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "quarry");

    public static final ResourceLocation MELTER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "melter");

    public static final ResourceLocation FLETCHER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "fletcher");

    public static final ResourceLocation TUMBLER_ID =
            ResourceLocation.fromNamespaceAndPath(InfinityNexusFarm.MOD_ID, "tumbler");

    private ModFarmTypes() {
    }

    public static void register(RegisterFarmTypeEvent event) {
        event.register(new FarmType(
                COPPER_GOLEM_PRESS_ID,
                "farm_type.infinity_nexus_farm.copper_golem_press",
                ModBlocks.COPPER_GOLEM_PRESS,
                ModBlockEntities.COPPER_GOLEM_PRESS_BE,
                ModRecipes.COPPER_GOLEM_PRESS_RECIPE_TYPE,
                ModRecipes.COPPER_GOLEM_PRESS_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                ENERGY_GENERATOR_ID,
                "farm_type.infinity_nexus_farm.energy_generator",
                ModBlocks.ENERGY_GENERATOR,
                ModBlockEntities.ENERGY_GENERATOR_BE,
                ModRecipes.ENERGY_GENERATOR_RECIPE_TYPE,
                ModRecipes.ENERGY_GENERATOR_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                GRAVEL_WASHER_ID,
                "farm_type.infinity_nexus_farm.gravel_washer",
                ModBlocks.GRAVEL_WASHER,
                ModBlockEntities.GRAVEL_WASHER_BE,
                ModRecipes.GRAVEL_WASHER_RECIPE_TYPE,
                ModRecipes.GRAVEL_WASHER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                LAVA_GENERATOR_ID,
                "farm_type.infinity_nexus_farm.lava_generator",
                ModBlocks.LAVA_GENERATOR,
                ModBlockEntities.LAVA_GENERATOR_BE,
                ModRecipes.LAVA_GENERATOR_RECIPE_TYPE,
                ModRecipes.LAVA_GENERATOR_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                WAREHOUSE_ID,
                "farm_type.infinity_nexus_farm.warehouse",
                ModBlocks.WAREHOUSE,
                ModBlockEntities.WAREHOUSE_BE,
                ModRecipes.WAREHOUSE_RECIPE_TYPE,
                ModRecipes.WAREHOUSE_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                FLUID_WAREHOUSE_ID,
                "farm_type.infinity_nexus_farm.fluid_warehouse",
                ModBlocks.FLUID_WAREHOUSE,
                ModBlockEntities.FLUID_WAREHOUSE_BE,
                ModRecipes.FLUID_WAREHOUSE_RECIPE_TYPE,
                ModRecipes.FLUID_WAREHOUSE_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                ENERGY_WAREHOUSE_ID,
                "farm_type.infinity_nexus_farm.energy_warehouse",
                ModBlocks.ENERGY_WAREHOUSE,
                ModBlockEntities.ENERGY_WAREHOUSE_BE,
                ModRecipes.ENERGY_WAREHOUSE_RECIPE_TYPE,
                ModRecipes.ENERGY_WAREHOUSE_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                WATER_CONDENSER_ID,
                "farm_type.infinity_nexus_farm.water_condenser",
                ModBlocks.WATER_CONDENSER,
                ModBlockEntities.WATER_CONDENSER_BE,
                ModRecipes.WATER_CONDENSER_RECIPE_TYPE,
                ModRecipes.WATER_CONDENSER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                GREENHOUSE_ID,
                "farm_type.infinity_nexus_farm.greenhouse",
                ModBlocks.GREENHOUSE,
                ModBlockEntities.GREENHOUSE_BE,
                ModRecipes.GREENHOUSE_RECIPE_TYPE,
                ModRecipes.GREENHOUSE_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                FURNACE_ID,
                "farm_type.infinity_nexus_farm.furnace",
                ModBlocks.FURNACE,
                ModBlockEntities.FURNACE_BE,
                ModRecipes.FURNACE_RECIPE_TYPE,
                ModRecipes.FURNACE_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                CRUSHER_ID,
                "farm_type.infinity_nexus_farm.crusher",
                ModBlocks.CRUSHER,
                ModBlockEntities.CRUSHER_BE,
                ModRecipes.CRUSHER_RECIPE_TYPE,
                ModRecipes.CRUSHER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                QUARRY_ID,
                "farm_type.infinity_nexus_farm.quarry",
                ModBlocks.QUARRY,
                ModBlockEntities.QUARRY_BE,
                ModRecipes.QUARRY_RECIPE_TYPE,
                ModRecipes.QUARRY_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                MELTER_ID,
                "farm_type.infinity_nexus_farm.melter",
                ModBlocks.MELTER,
                ModBlockEntities.MELTER_BE,
                ModRecipes.MELTER_RECIPE_TYPE,
                ModRecipes.MELTER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                FLETCHER_ID,
                "farm_type.infinity_nexus_farm.fletcher",
                ModBlocks.FLETCHER,
                ModBlockEntities.FLETCHER_BE,
                ModRecipes.FLETCHER_RECIPE_TYPE,
                ModRecipes.FLETCHER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));

        event.register(new FarmType(
                TUMBLER_ID,
                "farm_type.infinity_nexus_farm.tumbler",
                ModBlocks.TUMBLER,
                ModBlockEntities.TUMBLER_BE,
                ModRecipes.TUMBLER_RECIPE_TYPE,
                ModRecipes.TUMBLER_RECIPE_SERIALIZER,
                FarmDefinition.DEFAULT
        ));
    }
}