package com.Infinity.Nexus.Farm.recipe;

import com.Infinity.Nexus.Farm.networking.packet.FarmRecipeUnlockSyncPacket;
import com.Infinity.Nexus.Farm.technology.Technology;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Registro das receitas desbloqueáveis no manager.
 * <p>
 * A fonte da verdade são as RECEITAS REAIS do RecipeManager (datapack
 * {@code data/<namespace>/recipe/<...>.json}): toda receita de farm aparece na
 * aba "Receitas" do manager, com metadados opcionais vindos de
 * {@code data/<namespace>/recipe_unlock/<name>.json} (era, requisitos,
 * custos, posição). Sem metadado, a receita é sintetizada com padrões
 * derivados da própria receita (era "start", tier da receita, custo = entradas).
 * <p>
 * No servidor o registro é populado pelo {@link RecipeUnlockReloadListener}
 * (metadados do datapack) e mesclado com as receitas reais; no cliente é
 * populado pelo handler do {@link FarmRecipeUnlockSyncPacket} com a lista já
 * mesclada.
 */
public class RecipeUnlockRegistry {

    private static final Map<ResourceLocation, RecipeUnlock> UNLOCKS = new LinkedHashMap<>();
    private static Map<ResourceLocation, RecipeUnlock> mergedCache = null;

    private RecipeUnlockRegistry() {
    }

    public static void setUnlocks(Collection<RecipeUnlock> unlocks, Level level) {
        UNLOCKS.clear();
        if (unlocks != null) {
            for (RecipeUnlock unlock : unlocks) {
                if (unlock != null && unlock.recipeId() != null) {
                    UNLOCKS.put(unlock.recipeId(), unlock);
                }
            }
        }
        // Cache reconstruído no próximo acesso (getMerged) com o RecipeManager JÁ
        // atualizado, evitando nascer incompleto durante o /reload.
        mergedCache = null;
    }

    public static List<RecipeUnlock> getAll() {
        return List.copyOf(getMerged().values());
    }

    public static List<RecipeUnlock> getByEra(String era) {
        return getMerged().values().stream().filter(u -> era.equals(u.era())).toList();
    }

    public static RecipeUnlock getById(ResourceLocation id) {
        return id != null ? getMerged().get(id) : null;
    }

    public static RecipeUnlock getById(String id) {
        ResourceLocation loc = ResourceLocation.tryParse(id);
        return loc != null ? getMerged().get(loc) : null;
    }

    public static boolean hasRequirementsMet(Set<String> unlockedTechs, Set<String> unlockedRecipes, RecipeUnlock unlock) {
        for (String reqId : unlock.requires()) {
            if (TechnologyRegistry.getById(reqId) != null) {
                if (!unlockedTechs.contains(reqId))
                    return false;
            } else {
                if (!unlockedRecipes.contains(reqId))
                    return false;
            }
        }
        return true;
    }

    public static String getRequiredNames(RecipeUnlock unlock) {
        return unlock.requires().stream()
                .map(id -> {
                    Technology t = TechnologyRegistry.getById(id);
                    if (t != null)
                        return t.name();
                    RecipeUnlock r = getById(id);
                    return r != null ? r.name() : id;
                })
                .collect(Collectors.joining(", "));
    }

    /**
     * Lista mesclada usada pelo servidor e cliente (servidor: datapack +
     * receitas reais; cliente: o que veio no sync).
     */
    private static Map<ResourceLocation, RecipeUnlock> getMerged() {
        if (mergedCache == null) {
            mergedCache = buildMerged(resolveServerLevel());
        }
        return mergedCache;
    }

    private static Map<ResourceLocation, RecipeUnlock> buildMerged(Level level) {
        Map<ResourceLocation, RecipeUnlock> merged = new LinkedHashMap<>(UNLOCKS);
        if (level != null) {
            for (RecipeHolder<OreMineRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.COPPER_GOLEM_PRESS_RECIPE_TYPE.get())) {
                if (!merged.containsKey(holder.id())) {
                    merged.put(holder.id(), synthesize(holder));
                }
            }
        }
        return merged;
    }

    /**
     * Cria um desbloqueio padrão a partir de uma receita real (usado quando não
     * há metadado no datapack): era "start", tier da receita, custo = entradas.
     */
    private static RecipeUnlock synthesize(RecipeHolder<OreMineRecipe> holder) {
        OreMineRecipe recipe = holder.value();
        List<ItemStack> cost = new ArrayList<>();
        for (FarmIngredient in : recipe.inputs()) {
            ItemStack stack = FarmRecipeUtils.getItemFromIngredient(in.ingredient(), Math.max(1, in.count()));
            if (!stack.isEmpty()) {
                cost.add(stack);
            }
        }
        ItemStack icon = ItemStack.EMPTY;
        String name = holder.id().getPath();
        for (FarmOutput out : recipe.outputs()) {
            ItemStack stack = FarmRecipeUtils.getItemFromIngredient(out.ingredient(), Math.max(1, out.count()));
            if (!stack.isEmpty()) {
                icon = stack;
                name = stack.getHoverName().getString();
                break;
            }
        }
        return new RecipeUnlock(holder.id(), "era_i", name, "", icon, List.of(), recipe.tier(), cost, List.of(), "", 0.0, "");
    }

    private static Level resolveServerLevel() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.overworld() : null;
    }

    /**
     * Envia as receitas desbloqueáveis atuais para um player (login e após /reload).
     */
    public static void sendSync(ServerPlayer player) {
        if (player == null)
            return;
        PacketDistributor.sendToPlayer(player, new FarmRecipeUnlockSyncPacket(getAll()));
    }
}