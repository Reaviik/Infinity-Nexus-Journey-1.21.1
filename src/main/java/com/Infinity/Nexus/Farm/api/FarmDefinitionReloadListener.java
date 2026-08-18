package com.Infinity.Nexus.Farm.api;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Carrega definições de farms de datapacks em
 * {@code data/<namespace>/farm_type/<id>.json}.
 * <p>
 * O JSON segue o codec de {@link FarmDefinition}:
 * <pre>
 * {
 *   "itemCapacity": 1000,
 *   "fluidCapacity": 10000,
 *   "tierThresholds": [100, 1000, 25000, 300000, 1000000]
 * }
 * </pre>
 * A definição do datapack tem prioridade sobre o default registrado no
 * {@link FarmType}. Pack de dados (addons) podem assim ajustar capacidades
 * e thresholds de qualquer farm (inclusive as nativas).
 */
public class FarmDefinitionReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "farm_type";

    private static final Map<ResourceLocation, FarmDefinition> DEFINITIONS = new HashMap<>();

    private static final FarmDefinitionReloadListener INSTANCE = new FarmDefinitionReloadListener();

    public FarmDefinitionReloadListener() {
        super(new Gson(), DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, FarmDefinition> loaded = new HashMap<>();
        objects.forEach((id, json) ->
                FarmDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> InfinityNexusFarm.LOGGER.error(
                                "Falha ao carregar farm_type '{}': {}", id, error))
                        .ifPresent(definition -> {
                            if (!definition.hasValidTierThresholds()) {
                                InfinityNexusFarm.LOGGER.error(
                                        "farm_type '{}' tem tierThresholds não crescente {}; usando o default",
                                        id, definition.tierThresholds());
                                loaded.put(id, FarmDefinition.DEFAULT);
                                return;
                            }
                            loaded.put(id, definition);
                        })
        );
        DEFINITIONS.clear();
        DEFINITIONS.putAll(loaded);
        InfinityNexusFarm.LOGGER.info("Carregadas {} farm type definitions do datapack", DEFINITIONS.size());
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /**
     * Registra o mesmo listener no {@code ResourceManager} do client, para que o
     * {@code FarmRenderer} (lado cliente) leia as definições do datapack
     * ({@code farm_type/<id>.json}) ao renderizar o item sobre a farm.
     */
    public static void registerClient(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(INSTANCE);
    }

    /**
     * Definição carregada do datapack (null se não houver JSON para o id).
     */
    public static FarmDefinition get(ResourceLocation id) {
        return DEFINITIONS.get(id);
    }

    /**
     * Definição do datapack, ou o fallback (default do {@link FarmType}).
     */
    public static FarmDefinition getOrDefault(ResourceLocation id, FarmDefinition fallback) {
        return DEFINITIONS.getOrDefault(id, fallback);
    }
}