package com.Infinity.Nexus.Farm.recipe;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModRecipes {

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, InfinityNexusFarm.MOD_ID);

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, InfinityNexusFarm.MOD_ID);

    // ---- Copper Golem Press ----

    public static final Supplier<RecipeSerializer<OreMineRecipe>> COPPER_GOLEM_PRESS_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("copper_golem_press", OreMineRecipe.Serializer::new);

    public static final Supplier<RecipeType<OreMineRecipe>> COPPER_GOLEM_PRESS_RECIPE_TYPE =
            RECIPE_TYPES.register("copper_golem_press", () -> new RecipeType<OreMineRecipe>() {});

    // ---- Energy Generator ----

    public static final Supplier<RecipeSerializer<EnergyRecipe>> ENERGY_GENERATOR_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("energy_generator", EnergyRecipe.Serializer::new);

    public static final Supplier<RecipeType<EnergyRecipe>> ENERGY_GENERATOR_RECIPE_TYPE =
            RECIPE_TYPES.register("energy_generator", () -> new RecipeType<EnergyRecipe>() {});

    // ---- Gravel Washer ----

    public static final Supplier<RecipeSerializer<GravelWasherRecipe>> GRAVEL_WASHER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("gravel_washer", GravelWasherRecipe.Serializer::new);

    public static final Supplier<RecipeType<GravelWasherRecipe>> GRAVEL_WASHER_RECIPE_TYPE =
            RECIPE_TYPES.register("gravel_washer", () -> new RecipeType<GravelWasherRecipe>() {});

    // ---- Lava Generator ----

    public static final Supplier<RecipeSerializer<LavaGeneratorRecipe>> LAVA_GENERATOR_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("lava_generator", LavaGeneratorRecipe.Serializer::new);

    public static final Supplier<RecipeType<LavaGeneratorRecipe>> LAVA_GENERATOR_RECIPE_TYPE =
            RECIPE_TYPES.register("lava_generator", () -> new RecipeType<LavaGeneratorRecipe>() {});

    // ---- Warehouse ----

    public static final Supplier<RecipeSerializer<WarehouseRecipe>> WAREHOUSE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("warehouse", WarehouseRecipe.Serializer::new);

    public static final Supplier<RecipeType<WarehouseRecipe>> WAREHOUSE_RECIPE_TYPE =
            RECIPE_TYPES.register("warehouse", () -> new RecipeType<WarehouseRecipe>() {});

    // ---- Fluid Warehouse ----

    public static final Supplier<RecipeSerializer<FluidWarehouseRecipe>> FLUID_WAREHOUSE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("fluid_warehouse", FluidWarehouseRecipe.Serializer::new);

    public static final Supplier<RecipeType<FluidWarehouseRecipe>> FLUID_WAREHOUSE_RECIPE_TYPE =
            RECIPE_TYPES.register("fluid_warehouse", () -> new RecipeType<FluidWarehouseRecipe>() {});

    // ---- Energy Warehouse ----

    public static final Supplier<RecipeSerializer<EnergyWarehouseRecipe>> ENERGY_WAREHOUSE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("energy_warehouse", EnergyWarehouseRecipe.Serializer::new);

    public static final Supplier<RecipeType<EnergyWarehouseRecipe>> ENERGY_WAREHOUSE_RECIPE_TYPE =
            RECIPE_TYPES.register("energy_warehouse", () -> new RecipeType<EnergyWarehouseRecipe>() {});

    // ---- Water Condenser ----

    public static final Supplier<RecipeSerializer<WaterCondenserRecipe>> WATER_CONDENSER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("water_condenser", WaterCondenserRecipe.Serializer::new);

    public static final Supplier<RecipeType<WaterCondenserRecipe>> WATER_CONDENSER_RECIPE_TYPE =
            RECIPE_TYPES.register("water_condenser", () -> new RecipeType<WaterCondenserRecipe>() {});

    // ---- Greenhouse (Estufa) ----

    public static final Supplier<RecipeSerializer<GreenhouseRecipe>> GREENHOUSE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("greenhouse", GreenhouseRecipe.Serializer::new);

    public static final Supplier<RecipeType<GreenhouseRecipe>> GREENHOUSE_RECIPE_TYPE =
            RECIPE_TYPES.register("greenhouse", () -> new RecipeType<GreenhouseRecipe>() {});

    // ---- Furnace (Fornalha) ----

    public static final Supplier<RecipeSerializer<FurnaceRecipe>> FURNACE_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("furnace", FurnaceRecipe.Serializer::new);

    public static final Supplier<RecipeType<FurnaceRecipe>> FURNACE_RECIPE_TYPE =
            RECIPE_TYPES.register("furnace", () -> new RecipeType<FurnaceRecipe>() {});

    // ---- Crusher ----

    public static final Supplier<RecipeSerializer<CrusherRecipe>> CRUSHER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("crusher", CrusherRecipe.Serializer::new);

    public static final Supplier<RecipeType<CrusherRecipe>> CRUSHER_RECIPE_TYPE =
            RECIPE_TYPES.register("crusher", () -> new RecipeType<CrusherRecipe>() {});

    // ---- Quarry (Pedreira) ----

    public static final Supplier<RecipeSerializer<QuarryRecipe>> QUARRY_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("quarry", QuarryRecipe.Serializer::new);

    public static final Supplier<RecipeType<QuarryRecipe>> QUARRY_RECIPE_TYPE =
            RECIPE_TYPES.register("quarry", () -> new RecipeType<QuarryRecipe>() {});

    // ---- Melter ----

    public static final Supplier<RecipeSerializer<MelterRecipe>> MELTER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("melter", MelterRecipe.Serializer::new);

    public static final Supplier<RecipeType<MelterRecipe>> MELTER_RECIPE_TYPE =
            RECIPE_TYPES.register("melter", () -> new RecipeType<MelterRecipe>() {});

    // ---- Fletcher (munição das defesas) ----

    public static final Supplier<RecipeSerializer<FletcherRecipe>> FLETCHER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("fletcher", FletcherRecipe.Serializer::new);

    public static final Supplier<RecipeType<FletcherRecipe>> FLETCHER_RECIPE_TYPE =
            RECIPE_TYPES.register("fletcher", () -> new RecipeType<FletcherRecipe>() {});

    // ---- Tumbler (munição das defesas) ----

    public static final Supplier<RecipeSerializer<TumblerRecipe>> TUMBLER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("tumbler", TumblerRecipe.Serializer::new);

    public static final Supplier<RecipeType<TumblerRecipe>> TUMBLER_RECIPE_TYPE =
            RECIPE_TYPES.register("tumbler", () -> new RecipeType<TumblerRecipe>() {});

    public static void register(IEventBus eventBus) {
        RECIPE_SERIALIZERS.register(eventBus);
        RECIPE_TYPES.register(eventBus);
    }
}