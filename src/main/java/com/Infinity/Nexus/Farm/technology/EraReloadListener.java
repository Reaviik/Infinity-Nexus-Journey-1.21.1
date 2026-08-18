package com.Infinity.Nexus.Farm.technology;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Carrega as eras do manager de datapacks em
 * {@code data/<namespace>/era/<id>.json}.
 * <p>
 * O JSON segue o codec de {@link Era}:
 * <pre>
 * {
 *   "index": 0,
 *   "name": "Start"
 * }
 * </pre>
 * O {@code id} da era é o nome do arquivo (ex: {@code start.json} → {@code "start"},
 * {@code era_ii.json} → {@code "era_ii"}) e é o valor que as tecnologias usam
 * no campo {@code "era"}.
 * <p>
 * Addons podem adicionar novas eras ou renomear/editar as existentes sem tocar
 * no código do mod. A GUI do manager mostra tantas eras quanto o maior índice
 * definido (era + tecnologias).
 */
public class EraReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "era";

    private static final EraReloadListener INSTANCE = new EraReloadListener();

    public EraReloadListener() {
        super(new Gson(), DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        List<Era> eras = new ArrayList<>();
        objects.forEach((id, json) ->
                Era.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> InfinityNexusFarm.LOGGER.error(
                                "Falha ao carregar era '{}': {}", id, error))
                        .ifPresent(era -> eras.add(new Era(id.getPath(), era.index(), era.name(), era.goalItem(), era.goalCount())))
        );
        EraRegistry.setEras(eras);
        InfinityNexusFarm.LOGGER.info("Carregadas {} eras do datapack", eras.size());
        resyncClients();
    }

    private static void resyncClients() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null)
            return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            TechnologyRegistry.sendSync(player);
        }
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }
}