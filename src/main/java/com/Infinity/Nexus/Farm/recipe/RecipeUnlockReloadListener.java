package com.Infinity.Nexus.Farm.recipe;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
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
 * Carrega as receitas desbloqueáveis do manager de datapacks em
 * {@code data/<namespace>/recipe_unlock/<name>.json}.
 * <p>
 * O JSON segue o codec de {@link RecipeUnlock}. Addons podem adicionar novos
 * desbloqueios de receita (ou sobrescrever os nativos) sem tocar no código do mod.
 */
public class RecipeUnlockReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "recipe_unlock";

    private static final RecipeUnlockReloadListener INSTANCE = new RecipeUnlockReloadListener();

    public RecipeUnlockReloadListener() {
        super(new Gson(), DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        List<RecipeUnlock> unlocks = new ArrayList<>();
        objects.forEach((id, json) ->
                RecipeUnlock.CODEC.parse(JsonOps.INSTANCE, json)
                        .resultOrPartial(error -> InfinityNexusFarm.LOGGER.error(
                                "Falha ao carregar recipe_unlock '{}': {}", id, error))
                        .ifPresent(unlocks::add)
        );
        validatePositions(unlocks);
        validateRequires(unlocks);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        RecipeUnlockRegistry.setUnlocks(unlocks, server != null ? server.overworld() : null);
        InfinityNexusFarm.LOGGER.info("Carregadas {} receitas desbloqueáveis do datapack", unlocks.size());
        resyncClients();
    }

    /**
     * Validação de datapack: posição {@code "linha:coluna"} (1-based) dentro do grid
     * de 4x9. Posição inválida vira automática (vazia) com um aviso no log.
     */
    private static void validatePositions(List<RecipeUnlock> unlocks) {
        for (RecipeUnlock unlock : new ArrayList<>(unlocks)) {
            if (unlock.position() == null || unlock.position().isBlank())
                continue;
            int[] pos = unlock.gridPosition();
            if (pos == null || pos[0] < 1 || pos[0] > 4 || pos[1] < 1 || pos[1] > 9) {
                InfinityNexusFarm.LOGGER.error(
                        "recipe_unlock '{}' tem position inválida '{}' (esperado \"linha:coluna\" 1-4:1-9); usando posição automática",
                        unlock.recipeId(), unlock.position());
                unlocks.remove(unlock);
                unlocks.add(new RecipeUnlock(unlock.recipeId(), unlock.era(), unlock.name(), unlock.description(), unlock.icon(),
                        unlock.requires(), unlock.requiredTier(), unlock.unlockCost(),
                        unlock.unlockResources(), "", unlock.raidChance(), unlock.raidId()));
            }
        }
    }

    /**
     * Validação de datapack: {@code requires} deve referenciar tecnologias existentes.
     */
    private static void validateRequires(List<RecipeUnlock> unlocks) {
        for (RecipeUnlock unlock : unlocks) {
            for (String req : unlock.requires()) {
                if (TechnologyRegistry.getById(req) == null) {
                    InfinityNexusFarm.LOGGER.warn(
                            "recipe_unlock '{}' requer tecnologia '{}', mas ela não existe no datapack",
                            unlock.recipeId(), req);
                }
            }
        }
    }

    private static void resyncClients() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null)
            return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            RecipeUnlockRegistry.sendSync(player);
        }
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }
}