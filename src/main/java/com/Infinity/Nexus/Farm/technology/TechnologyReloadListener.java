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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Carrega as tecnologias do manager de datapacks em
 * {@code data/<namespace>/technology/<id>.json}.
 * <p>
 * O JSON segue o codec de {@link Technology}:
 * <pre>
 * {
 *   "id": "copper_golem_press",
 *   "era": "start",
 *   "name": "Copper Golem Press",
 *   "icon": "infinity_nexus_farm:copper_golem_press",
 *   "unlockCost": [ { "item": "minecraft:oak_log", "count": 12 } ],
 *   "buyCost": [],
 *   "unlockResources": [],
 *   "buyResources": [],
 *   "requires": [],
 *   "requiredTier": 1
 * }
 * </pre>
 * O campo {@code era} é o id da era (nome do arquivo em
 * {@code data/<namespace>/era/<id>.json}, ex: {@code start}, {@code era_ii}).
 * Addons podem adicionar novas eras/tecnologias (ou sobrescrever as nativas)
 * sem tocar no código do mod.
 */
public class TechnologyReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "technology";

    private static final TechnologyReloadListener INSTANCE = new TechnologyReloadListener();

    public TechnologyReloadListener() {
        super(new Gson(), DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        List<Technology> technologies = new ArrayList<>();
        objects.forEach((id, json) ->
                Technology.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> InfinityNexusFarm.LOGGER.error(
                                "Falha ao carregar technology '{}': {}", id, error))
                        .ifPresent(technologies::add)
        );
        validatePositions(technologies);
        validateRequires(technologies);
        TechnologyRegistry.setTechnologies(technologies);
        InfinityNexusFarm.LOGGER.info("Carregadas {} tecnologias do datapack", technologies.size());
        resyncClients();
    }

    /**
     * Validação de datapack: posição {@code "linha:coluna"} (1-based) dentro do grid
     * de 4x9. Posição inválida vira automática (vazia) com um aviso no log.
     */
    private static void validatePositions(List<Technology> technologies) {
        for (Technology tech : new ArrayList<>(technologies)) {
            if (tech.position() == null || tech.position().isBlank())
                continue;
            int[] pos = tech.gridPosition();
            if (pos == null || pos[0] < 1 || pos[0] > 4 || pos[1] < 1 || pos[1] > 9) {
                InfinityNexusFarm.LOGGER.error(
                        "technology '{}' tem position inválida '{}' (esperado \"linha:coluna\" 1-4:1-9); usando posição automática",
                        tech.id(), tech.position());
                technologies.remove(tech);
                technologies.add(new Technology(tech.id(), tech.era(), tech.name(), tech.description(), tech.icon(),
                        tech.unlockCost(), tech.buyCost(), tech.unlockResources(), tech.buyResources(),
                        tech.rewardItem(), tech.requires(), tech.requiredTier(), "", tech.repurchaseAble(),
                        tech.raidChance(), tech.raidId()));
            }
        }
    }

    /**
     * Validação de datapack: {@code requires} deve referenciar tecnologias existentes.
     */
    private static void validateRequires(List<Technology> technologies) {
        Set<String> ids = new HashSet<>();
        for (Technology tech : technologies) {
            ids.add(tech.id());
        }
        for (Technology tech : technologies) {
            for (String req : tech.requires()) {
                if (!ids.contains(req)) {
                    InfinityNexusFarm.LOGGER.warn(
                            "technology '{}' requer '{}', mas ela não existe no datapack",
                            tech.id(), req);
                }
            }
        }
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