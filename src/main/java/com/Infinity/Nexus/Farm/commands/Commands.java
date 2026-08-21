package com.Infinity.Nexus.Farm.commands;

import com.Infinity.Nexus.Farm.api.FarmType;
import com.Infinity.Nexus.Farm.api.FarmTypeRegistry;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.client.PlayerFarmData.ItemEntry;
import com.Infinity.Nexus.Farm.commands.FarmPlayerArgument.Target;
import com.Infinity.Nexus.Farm.raid.Raid;
import com.Infinity.Nexus.Farm.raid.RaidManager;
import com.Infinity.Nexus.Farm.raid.RaidRegistry;
import com.Infinity.Nexus.Farm.raid.RewardTier;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class Commands {

    // ---- Sugestões (tab completion) ----

    private static final SuggestionProvider<CommandSourceStack> TECH_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    TechnologyRegistry.getAll().stream().map(t -> t.id()).collect(Collectors.toList()), builder);

    private static final SuggestionProvider<CommandSourceStack> RECIPE_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    RecipeUnlockRegistry.getAll().stream().map(u -> u.recipeId().toString()).collect(Collectors.toList()), builder);

    private static final SuggestionProvider<CommandSourceStack> ERA_SUGGESTIONS = (context, builder) -> {
        for (int i = 0; i < EraRegistry.getEraCount(); i++) {
            builder.suggest(EraRegistry.getEraId(i));
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> FARM_TYPE_SUGGESTIONS = (context, builder) -> {
        for (FarmType type : FarmTypeRegistry.getAll()) {
            builder.suggest(type.getId());
        }
        builder.suggest("all");
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> RAID_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(RaidRegistry.getIds(), builder);

    /** Itens salvos na data do executante (para add/remove/get de recursos). */
    private static final SuggestionProvider<CommandSourceStack> ITEM_SUGGESTIONS = (context, builder) -> {
        if (context.getSource().getEntity() instanceof ServerPlayer sp) {
            for (ItemEntry entry : PlayerFarmData.getItems(sp)) {
                builder.suggest(entry.itemId());
            }
        }
        return builder.buildFuture();
    };

    /** "all" + itens salvos do executante (para resources clear). */
    private static final SuggestionProvider<CommandSourceStack> CLEAR_SUGGESTIONS = (context, builder) -> {
        builder.suggest("all");
        return ITEM_SUGGESTIONS.getSuggestions(context, builder);
    };

    // ---- Tipos de ação dos comandos ----

    @FunctionalInterface
    private interface TargetOp {
        boolean apply(CommandSourceStack source, Target target) throws CommandSyntaxException;
    }

    @FunctionalInterface
    private interface StrPlayerAction {
        int run(CommandSourceStack source, List<Target> targets, String arg) throws CommandSyntaxException;
    }

    @FunctionalInterface
    private interface PlayerAction {
        int run(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException;
    }

    @FunctionalInterface
    private interface StrIntPlayerAction {
        int run(CommandSourceStack source, List<Target> targets, String arg, int amount) throws CommandSyntaxException;
    }

    public Commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("farmadmin")
                        .requires(source -> source.hasPermission(4))
                        .then(literal("tech")
                                .then(literal("unlock").then(arg("id", TECH_SUGGESTIONS, Commands::techUnlock)))
                                .then(literal("lock").then(arg("id", TECH_SUGGESTIONS, Commands::techLock)))
                                .then(playerLeaf("list", Commands::techList)))
                        .then(literal("recipe")
                                .then(literal("unlock").then(arg("id", RECIPE_SUGGESTIONS, Commands::recipeUnlock)))
                                .then(literal("lock").then(arg("id", RECIPE_SUGGESTIONS, Commands::recipeLock)))
                                .then(playerLeaf("list", Commands::recipeList)))
                        .then(literal("era")
                                .then(literal("set")
                                        .then(argument("index", StringArgumentType.string()).suggests(ERA_SUGGESTIONS)
                                                .executes(ctx -> eraSet(ctx.getSource(), List.of(self(ctx)), StringArgumentType.getString(ctx, "index")))
                                                .then(argument("player", StringArgumentType.string()).suggests(FarmPlayerArgument.SUGGESTIONS)
                                                        .executes(ctx -> eraSet(ctx.getSource(),
                                                                FarmPlayerArgument.resolve(ctx.getSource(), StringArgumentType.getString(ctx, "player")),
                                                                StringArgumentType.getString(ctx, "index"))))))
                                .then(playerLeaf("list", Commands::eraList)))
                        .then(literal("resources")
                                .then(playerLeaf("list", Commands::resourcesList))
                                .then(literal("get").then(arg("id", ITEM_SUGGESTIONS, Commands::resourcesGet)))
                                .then(literal("clear").then(arg("id", CLEAR_SUGGESTIONS, Commands::resourcesClear)))
                                .then(literal("add").then(intArg("id", ITEM_SUGGESTIONS, Commands::resourcesAdd)))
                                .then(literal("remove").then(intArg("id", ITEM_SUGGESTIONS, Commands::resourcesRemove)))
                                .then(literal("era")
                                        .then(playerLeaf("list", Commands::eraResourcesList))
                                        .then(playerLeaf("clear", Commands::eraResourcesClear))))
                        .then(literal("farmdata")
                                .then(playerLeaf("list", Commands::farmDataList))
                                .then(literal("clear").then(arg("id", FARM_TYPE_SUGGESTIONS, Commands::farmDataClear))))
                        .then(literal("reset")
                                .then(playerLeaf("techs", Commands::resetTechs))
                                .then(playerLeaf("recipes", Commands::resetRecipes))
                                .then(playerLeaf("era", Commands::resetEra))
                                .then(playerLeaf("resources", Commands::resetResources))
                                .then(playerLeaf("farms", Commands::resetFarms))
                                .then(playerLeaf("progression", Commands::resetProgression))
                                .then(playerLeaf("all", Commands::resetAll)))
                        .then(playerLeaf("get", Commands::getPlayerData))
                        .then(literal("raid")
                                .then(literal("start")
                                        .then(argument("id", StringArgumentType.string()).suggests(RAID_SUGGESTIONS)
                                                .executes(ctx -> raidStart(ctx.getSource(), List.of(self(ctx)), StringArgumentType.getString(ctx, "id")))
                                                .then(argument("player", StringArgumentType.string()).suggests(FarmPlayerArgument.SUGGESTIONS)
                                                        .executes(ctx -> raidStart(ctx.getSource(),
                                                                FarmPlayerArgument.resolve(ctx.getSource(), StringArgumentType.getString(ctx, "player")),
                                                                StringArgumentType.getString(ctx, "id")))))))
        );
    }

    // ---- Tecnologias ----

    private static int techUnlock(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        if (TechnologyRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.tech_not_found", id));
            return 0;
        }
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, p -> PlayerFarmData.unlockTech(p, id), pd -> PlayerFarmData.unlockTechPersisted(pd, id)));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.tech_unlocked", id, joinNames(targets)), true);
        return applied;
    }

    private static int techLock(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        if (TechnologyRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.tech_not_found", id));
            return 0;
        }
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, p -> PlayerFarmData.lockTech(p, id), pd -> PlayerFarmData.lockTechPersisted(pd, id)));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.tech_locked", id, joinNames(targets)), true);
        return applied;
    }

    private static int techList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            Set<String> unlocked;
            if (target.isOnline()) {
                unlocked = PlayerFarmData.getUnlockedTechs(target.online());
            } else {
                CompoundTag persisted = readOffline(source, target);
                unlocked = persisted == null ? Set.of() : PlayerFarmData.getUnlockedTechsPersisted(persisted);
            }
            source.sendSuccess(() -> Component.literal("Techs de " + target.displayName() + ": "
                    + (unlocked.isEmpty() ? "(nenhuma)" : String.join(", ", unlocked))), false);
        }
        return targets.size();
    }

    // ---- Receitas ----

    private static int recipeUnlock(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        if (RecipeUnlockRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.recipe_not_found", id));
            return 0;
        }
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, p -> PlayerFarmData.unlockRecipe(p, id), pd -> PlayerFarmData.unlockRecipePersisted(pd, id)));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.recipe_unlocked", id, joinNames(targets)), true);
        return applied;
    }

    private static int recipeLock(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        if (RecipeUnlockRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.recipe_not_found", id));
            return 0;
        }
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, p -> PlayerFarmData.lockRecipe(p, id), pd -> PlayerFarmData.lockRecipePersisted(pd, id)));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.recipe_locked", id, joinNames(targets)), true);
        return applied;
    }

    private static int recipeList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            Set<String> unlocked;
            if (target.isOnline()) {
                unlocked = PlayerFarmData.getUnlockedRecipes(target.online());
            } else {
                CompoundTag persisted = readOffline(source, target);
                unlocked = persisted == null ? Set.of() : PlayerFarmData.getUnlockedRecipesPersisted(persisted);
            }
            source.sendSuccess(() -> Component.literal("Receitas de " + target.displayName() + ": "
                    + (unlocked.isEmpty() ? "(nenhuma)" : String.join(", ", unlocked))), false);
        }
        return targets.size();
    }

    // ---- Eras ----

    /** {@code index} pode ser um número (0-based) ou o id da era (ex: "era_ii"). */
    private static int eraSet(CommandSourceStack source, List<Target> targets, String indexOrId) throws CommandSyntaxException {
        int index;
        try {
            index = Integer.parseInt(indexOrId);
        } catch (NumberFormatException e) {
            index = EraRegistry.getEraIndex(indexOrId);
            if (index < 0) {
                source.sendFailure(Component.literal("Era desconhecida: " + indexOrId));
                return 0;
            }
        }
        if (index < 0 || index >= EraRegistry.getEraCount()) {
            source.sendFailure(Component.literal("Índice de era inválido: " + index));
            return 0;
        }
        int eraIndex = index;
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, p -> PlayerFarmData.setEraIndex(p, eraIndex), pd -> PlayerFarmData.setEraIndexPersisted(pd, eraIndex)));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.era_set", eraIndex + 1, joinNames(targets)), true);
        return applied;
    }

    private static int eraList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            int current;
            if (target.isOnline()) {
                current = PlayerFarmData.getEraIndex(target.online());
            } else {
                CompoundTag persisted = readOffline(source, target);
                current = persisted == null ? 0 : PlayerFarmData.getEraIndexPersisted(persisted);
            }
            source.sendSuccess(() -> Component.literal("Era atual de " + target.displayName() + ": "
                    + (current + 1) + " / " + EraRegistry.getEraCount()), false);
        }
        return targets.size();
    }

    // ---- Recursos ----

    private static int resourcesGet(CommandSourceStack source, List<Target> targets, String id) {
        for (Target target : targets) {
            int amount;
            if (target.isOnline()) {
                amount = PlayerFarmData.getItemAmount(target.online(), id);
            } else {
                CompoundTag persisted = readOffline(source, target);
                amount = persisted == null ? 0 : PlayerFarmData.getItemAmountFromList(PlayerFarmData.getItemsPersisted(persisted), id);
            }
            source.sendSuccess(() -> Component.literal("'" + id + "' de " + target.displayName() + ": " + amount), false);
        }
        return targets.size();
    }

    private static int resourcesClear(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        if (id.equalsIgnoreCase("all")) {
            int applied = forEach(source, targets,
                    (s, t) -> applyData(s, t, PlayerFarmData::clearResources, PlayerFarmData::clearItemsPersisted));
            if (applied == 0)
                return 0;
            source.sendSuccess(() -> Component.translatable("commands.farm.resources_cleared", joinNames(targets)), true);
            return applied;
        }
        // Item específico: só reporta sucesso se realmente removeu algo.
        int applied = forEach(source, targets, (s, t) -> {
            if (t.isOnline()) {
                int removed = PlayerFarmData.consumeItems(t.online(), id, Integer.MAX_VALUE);
                return removed > 0;
            }
            return applyOffline(s, t, pd -> PlayerFarmData.removeItemPersisted(pd, id, Integer.MAX_VALUE) > 0);
        });
        if (applied == 0) {
            source.sendFailure(Component.translatable("commands.farm.resource_not_found", id, joinNames(targets)));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.farm.resource_cleared", id, joinNames(targets)), true);
        return applied;
    }

    private static int resourcesAdd(CommandSourceStack source, List<Target> targets, String id, int amount) throws CommandSyntaxException {
        ResourceLocation loc = ResourceLocation.tryParse(id);
        if (loc == null || !BuiltInRegistries.ITEM.containsKey(loc)) {
            source.sendFailure(Component.literal("Item desconhecido: " + id));
            return 0;
        }
        int applied = forEach(source, targets, (s, t) -> {
            if (t.isOnline()) {
                PlayerFarmData.addItemPersisted(t.online().getPersistentData(), id, amount);
                PlayerFarmData.sendSync(t.online());
                return true;
            }
            return applyOffline(s, t, pd -> {
                PlayerFarmData.addItemPersisted(pd, id, amount);
                return true;
            });
        });
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.resource_added", amount, id, joinNames(targets)), true);
        return applied;
    }

    private static int resourcesRemove(CommandSourceStack source, List<Target> targets, String id, int amount) throws CommandSyntaxException {
        int applied = forEach(source, targets, (s, t) -> {
            if (t.isOnline()) {
                return PlayerFarmData.consumeItems(t.online(), id, amount) > 0;
            }
            return applyOffline(s, t, pd -> PlayerFarmData.removeItemPersisted(pd, id, amount) > 0);
        });
        if (applied == 0) {
            source.sendFailure(Component.translatable("commands.farm.resource_not_found", id, joinNames(targets)));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.farm.resource_removed", amount, id, joinNames(targets)), true);
        return applied;
    }

    private static int resourcesList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            List<ItemEntry> items;
            if (target.isOnline()) {
                items = PlayerFarmData.getItems(target.online());
            } else {
                CompoundTag persisted = readOffline(source, target);
                items = persisted == null ? List.of() : PlayerFarmData.getItemsPersisted(persisted);
            }
            List<ItemEntry> finalItems = items;
            source.sendSuccess(() -> {
                if (finalItems.isEmpty()) {
                    return Component.literal("Sem recursos salvos para " + target.displayName() + ".");
                }
                MutableComponent comp = Component.literal("Recursos de " + target.displayName() + ":");
                for (ItemEntry entry : finalItems) {
                    comp.append(Component.literal("\n - " + entry.itemId() + " x" + entry.amount()));
                }
                return comp;
            }, false);
        }
        return targets.size();
    }

    // ---- Recursos por era ----

    private static int eraResourcesList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            List<ItemEntry> items;
            if (target.isOnline()) {
                items = PlayerFarmData.getEraResources(target.online());
            } else {
                CompoundTag persisted = readOffline(source, target);
                items = persisted == null ? List.of() : PlayerFarmData.getEraResourcesPersisted(persisted);
            }
            List<ItemEntry> finalItems = items;
            source.sendSuccess(() -> {
                if (finalItems.isEmpty()) {
                    return Component.literal("Sem recursos de era para " + target.displayName() + ".");
                }
                MutableComponent comp = Component.literal("Recursos de era de " + target.displayName() + ":");
                for (ItemEntry entry : finalItems) {
                    comp.append(Component.literal("\n - " + entry.itemId() + " x" + entry.amount()));
                }
                return comp;
            }, false);
        }
        return targets.size();
    }

    private static int eraResourcesClear(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t,
                        p -> {
                            PlayerFarmData.clearEraResourcesPersisted(p.getPersistentData());
                            PlayerFarmData.sendSync(p);
                        },
                        PlayerFarmData::clearEraResourcesPersisted));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.era_resources_cleared", joinNames(targets)), true);
        return applied;
    }

    // ---- Farms/manager quebrados ----

    private static int farmDataList(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            List<PlayerFarmData.FarmData> data;
            if (target.isOnline()) {
                data = PlayerFarmData.getFarmDataPersisted(target.online().getPersistentData());
            } else {
                CompoundTag persisted = readOffline(source, target);
                data = persisted == null ? List.of() : PlayerFarmData.getFarmDataPersisted(persisted);
            }
            List<PlayerFarmData.FarmData> finalData = data;
            source.sendSuccess(() -> {
                if (finalData.isEmpty()) {
                    return Component.literal("Sem farms quebradas registradas para " + target.displayName() + ".");
                }
                MutableComponent comp = Component.literal("Farms de " + target.displayName() + ":");
                for (PlayerFarmData.FarmData d : finalData) {
                    comp.append(Component.literal("\n - " + d.farmType() + " (tier " + d.tier() + ", processos "
                            + d.totalProcesses() + (d.recipeId() != null ? ", receita " + d.recipeId() : "") + ")"));
                }
                return comp;
            }, false);
        }
        return targets.size();
    }

    private static int farmDataClear(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        int applied = forEach(source, targets, (s, t) -> {
            if (t.isOnline()) {
                int removed = PlayerFarmData.clearFarmDataPersisted(t.online().getPersistentData(), id);
                PlayerFarmData.sendSync(t.online());
                return removed > 0;
            }
            return applyOffline(s, t, pd -> PlayerFarmData.clearFarmDataPersisted(pd, id) > 0);
        });
        if (applied == 0) {
            source.sendFailure(Component.translatable("commands.farm.farmdata_not_found", id, joinNames(targets)));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.farm.farmdata_cleared", id, joinNames(targets)), true);
        return applied;
    }

    // ---- Reset ----

    private static int resetTechs(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        return resetGeneric(source, targets, "commands.farm.reset_techs",
                p -> {
                    PlayerFarmData.clearTechsPersisted(p.getPersistentData());
                    PlayerFarmData.sendSync(p);
                },
                PlayerFarmData::clearTechsPersisted);
    }

    private static int resetRecipes(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        return resetGeneric(source, targets, "commands.farm.reset_recipes",
                p -> {
                    PlayerFarmData.clearRecipesPersisted(p.getPersistentData());
                    PlayerFarmData.sendSync(p);
                },
                PlayerFarmData::clearRecipesPersisted);
    }

    private static int resetEra(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        return resetGeneric(source, targets, "commands.farm.reset_era",
                p -> {
                    PlayerFarmData.clearEraPersisted(p.getPersistentData());
                    PlayerFarmData.sendSync(p);
                },
                PlayerFarmData::clearEraPersisted);
    }

    private static int resetResources(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        return resetGeneric(source, targets, "commands.farm.reset_resources",
                p -> {
                    PlayerFarmData.clearItemsPersisted(p.getPersistentData());
                    PlayerFarmData.sendSync(p);
                },
                PlayerFarmData::clearItemsPersisted);
    }

    private static int resetFarms(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        return resetGeneric(source, targets, "commands.farm.reset_farms",
                p -> {
                    PlayerFarmData.clearFarmDataPersisted(p.getPersistentData(), "all");
                    PlayerFarmData.sendSync(p);
                },
                pd -> PlayerFarmData.clearFarmDataPersisted(pd, "all"));
    }

    private static int resetProgression(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, PlayerFarmData::resetProgression, PlayerFarmData::resetProgressionPersisted));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.reset_progression", joinNames(targets)), true);
        return applied;
    }

    private static int resetAll(CommandSourceStack source, List<Target> targets) throws CommandSyntaxException {
        int applied = forEach(source, targets, (s, t) -> applyData(s, t,
                p -> {
                    PlayerFarmData.resetProgressionPersisted(p.getPersistentData());
                    PlayerFarmData.clearItemsPersisted(p.getPersistentData());
                    PlayerFarmData.clearFarmDataPersisted(p.getPersistentData(), "all");
                    PlayerFarmData.sendSync(p);
                },
                pd -> {
                    PlayerFarmData.resetProgressionPersisted(pd);
                    PlayerFarmData.clearItemsPersisted(pd);
                    PlayerFarmData.clearFarmDataPersisted(pd, "all");
                }));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable("commands.farm.reset_all", joinNames(targets)), true);
        return applied;
    }

    private static int resetGeneric(CommandSourceStack source, List<Target> targets, String langKey,
                                    Consumer<ServerPlayer> online, Consumer<CompoundTag> offline) throws CommandSyntaxException {
        int applied = forEach(source, targets,
                (s, t) -> applyData(s, t, online, pd -> {
                    offline.accept(pd);
                }));
        if (applied == 0)
            return 0;
        source.sendSuccess(() -> Component.translatable(langKey, joinNames(targets)), true);
        return applied;
    }

    // ---- Dump completo ----

    private static int getPlayerData(CommandSourceStack source, List<Target> targets) {
        for (Target target : targets) {
            CompoundTag persisted;
            if (target.isOnline()) {
                persisted = target.online().getPersistentData();
            } else {
                persisted = readOffline(source, target);
            }
            if (persisted == null) {
                source.sendFailure(Component.literal("Nenhum dado de farm encontrado para " + target.displayName() + "."));
                continue;
            }
            List<ItemEntry> items = PlayerFarmData.getItemsPersisted(persisted);
            List<ItemEntry> eraResources = PlayerFarmData.getEraResourcesPersisted(persisted);
            Set<String> techs = PlayerFarmData.getUnlockedTechsPersisted(persisted);
            Set<String> bought = PlayerFarmData.getBoughtTechsPersisted(persisted);
            Set<String> recipes = PlayerFarmData.getUnlockedRecipesPersisted(persisted);
            int era = PlayerFarmData.getEraIndexPersisted(persisted);
            List<PlayerFarmData.FarmData> farms = PlayerFarmData.getFarmDataPersisted(persisted);
            source.sendSuccess(() -> {
                MutableComponent msg = Component.literal("§e=== Dados de " + target.displayName() + " ===");
                msg.append(Component.literal("\n§7Era: §f" + (era + 1) + " / " + EraRegistry.getEraCount()));
                msg.append(Component.literal("\n§7Techs liberadas §8(" + techs.size() + ")§7: §f"
                        + (techs.isEmpty() ? "(nenhuma)" : String.join(", ", techs))));
                msg.append(Component.literal("\n§7Techs compradas §8(" + bought.size() + ")§7: §f"
                        + (bought.isEmpty() ? "(nenhuma)" : String.join(", ", bought))));
                msg.append(Component.literal("\n§7Receitas desbloqueadas §8(" + recipes.size() + ")§7: §f"
                        + (recipes.isEmpty() ? "(nenhuma)" : String.join(", ", recipes))));
                if (items.isEmpty()) {
                    msg.append(Component.literal("\n§7Recursos: §f(nenhum)"));
                } else {
                    MutableComponent res = Component.literal("\n§7Recursos:");
                    for (ItemEntry entry : items) {
                        res.append(Component.literal("\n  §f- " + entry.itemId() + " §7x§f" + entry.amount()));
                    }
                    msg.append(res);
                }
                if (eraResources.isEmpty()) {
                    msg.append(Component.literal("\n§7Recursos de era: §f(nenhum)"));
                } else {
                    MutableComponent res = Component.literal("\n§7Recursos de era:");
                    for (ItemEntry entry : eraResources) {
                        res.append(Component.literal("\n  §f- " + entry.itemId() + " §7x§f" + entry.amount()));
                    }
                    msg.append(res);
                }
                if (farms.isEmpty()) {
                    msg.append(Component.literal("\n§7Farms quebradas: §f(nenhuma)"));
                } else {
                    MutableComponent res = Component.literal("\n§7Farms quebradas:");
                    for (PlayerFarmData.FarmData d : farms) {
                        res.append(Component.literal("\n  §f- " + d.farmType() + " §7(tier §f" + d.tier()
                                + "§7, processos §f" + d.totalProcesses() + "§7)"));
                    }
                    msg.append(res);
                }
                return msg;
            }, false);
        }
        return targets.size();
    }

    // ---- Raids de datapack ----

    /**
     * Inicia uma raid carregada dos datapacks ({@code data/<ns>/raid/<id>.json})
     * centrada no Farm Manager mais próximo do jogador (num raio de 64 blocos).
     * Os mobs spawnam FORA do raio de proteção (mesmo raio de scan do manager) e
     * as recompensas são dadas por faixas de integridade (definidas em
     * {@code rewardTiers}). Uma raid por manager — várias raids podem ocorrer ao
     * mesmo tempo em managers diferentes.
     * Uso: /farmadmin raid start <id> [player]
     */
    private static int raidStart(CommandSourceStack source, List<Target> targets, String id) throws CommandSyntaxException {
        Raid raid = RaidRegistry.getById(id);
        if (raid == null) {
            source.sendFailure(Component.literal("Raid desconhecida: " + id));
            return 0;
        }
        ServerPlayer player = targets.stream().map(Target::online).filter(Objects::nonNull).findFirst().orElse(null);
        if (player == null) {
            source.sendFailure(Component.literal("Informe um jogador online para iniciar a raid."));
            return 0;
        }
        Level level = player.level();
        if (level.isClientSide) {
            return 0;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        BlockPos managerPos = findManagerNear(serverLevel, player.blockPosition());
        if (managerPos == null) {
            source.sendFailure(Component.literal("Nenhum Farm Manager encontrado num raio de 64 blocos."));
            return 0;
        }
        if (RaidManager.hasActiveRaidAt(serverLevel, managerPos)) {
            source.sendFailure(Component.literal("Este Farm Manager já está sob ataque. Espere a raid terminar."));
            return 0;
        }
        RaidManager.ActiveRaid active = RaidManager.startRaid(serverLevel, managerPos, raid, player.getUUID());
        if (active == null) {
            source.sendFailure(Component.literal(
                    "Nenhuma farm/manager num raio de " + raid.radius() + " para atacar (ou nenhum mob spawnou)."));
            return 0;
        }
        MutableComponent msg = Component.literal("Raid '" + id + "' iniciada! §7Alvos: §f"
                + active.getTotalTargets() + " §7· Proteção: §f" + raid.radius() + "§7b §7· Ondas: §f" + raid.waves().size());
        if (!raid.rewardTiers().isEmpty()) {
            MutableComponent tiers = Component.literal(" §7· Recompensa:");
            for (RewardTier tier : raid.rewardTiers()) {
                tiers.append(Component.literal(" §f" + tier.percent() + "%§7(≥" + Math.round(tier.integrity() * 100) + "%)"));
            }
            msg.append(tiers);
        }
        source.sendSuccess(() -> msg, true);
        return 1;
    }

    /** Procura o Farm Manager mais próximo de {@code origin} num raio de 64 blocos. */
    private static BlockPos findManagerNear(ServerLevel level, BlockPos origin) {
        // Atalho: manager logo abaixo / ao redor do jogador (caso comum "estou em cima dele").
        for (BlockPos pos : directNeighbors(origin)) {
            if (level.getBlockEntity(pos) instanceof FarmManagerBlockEntity) {
                return pos.immutable();
            }
        }
        // Varredura ampla em torno do jogador: janela 64x64x17 com Y ABSOLUTO.
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        int yMin = origin.getY() - 8;
        int yMax = origin.getY() + 8;
        for (int x = -64; x <= 64; x++) {
            for (int z = -64; z <= 64; z++) {
                for (int y = yMin; y <= yMax; y++) {
                    BlockPos pos = new BlockPos(origin.getX() + x, y, origin.getZ() + z);
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be instanceof FarmManagerBlockEntity) {
                        double dist = origin.distSqr(pos);
                        if (dist < bestDist) {
                            bestDist = dist;
                            best = pos.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Posições logo ao redor do jogador onde o manager costuma estar. */
    private static BlockPos[] directNeighbors(BlockPos origin) {
        return new BlockPos[]{
                origin.offset(0, -1, 0),
                origin.offset(0, -2, 0),
                origin.offset(0, 0, 0),
                origin.offset(1, -1, 0),
                origin.offset(-1, -1, 0),
                origin.offset(0, -1, 1),
                origin.offset(0, -1, -1),
                origin.offset(0, 1, 0)
        };
    }

    // ---- Aplicação online/offline ----

    private static int forEach(CommandSourceStack source, List<Target> targets, TargetOp op) throws CommandSyntaxException {
        int applied = 0;
        for (Target target : targets) {
            if (op.apply(source, target)) {
                applied++;
            }
        }
        return applied;
    }

    /** Aplica a ação em jogadores online (com sync) ou offline (gravando no <uuid>.dat). */
    private static boolean applyData(CommandSourceStack source, Target target,
                                     Consumer<ServerPlayer> online, Consumer<CompoundTag> offline) throws CommandSyntaxException {
        if (target.isOnline()) {
            online.accept(target.online());
            return true;
        }
        return applyOffline(source, target, pd -> {
            offline.accept(pd);
            return true;
        });
    }

    /** Carrega a tag persistida do jogador offline, aplica {@code action} e salva. */
    private static boolean applyOffline(CommandSourceStack source, Target target, java.util.function.Function<CompoundTag, Boolean> action) {
        CompoundTag full = loadOffline(source, target);
        if (full == null)
            return false;
        CompoundTag persisted = full.contains("PlayerPersisted", Tag.TAG_COMPOUND)
                ? full.getCompound("PlayerPersisted") : new CompoundTag();
        boolean ok = action.apply(persisted);
        if (!ok)
            return false;
        full.put("PlayerPersisted", persisted);
        try {
            NbtIo.writeCompressed(full, playerDataFile(source, target.uuid()));
        } catch (IOException e) {
            return false;
        }
        return true;
    }

    /** Lê a tag persistida de um jogador offline (sem salvar), ou {@code null} se não há dados. */
    private static CompoundTag readOffline(CommandSourceStack source, Target target) {
        if (target.isOnline())
            return null;
        CompoundTag full = loadOffline(source, target);
        if (full == null)
            return null;
        return full.contains("PlayerPersisted", Tag.TAG_COMPOUND)
                ? full.getCompound("PlayerPersisted") : new CompoundTag();
    }

    private static CompoundTag loadOffline(CommandSourceStack source, Target target) {
        try {
            Path file = playerDataFile(source, target.uuid());
            return Files.exists(file) ? NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Caminho do arquivo {@code <uuid>.dat} do mundo (diretório playerdata). */
    private static Path playerDataFile(CommandSourceStack source, UUID uuid) {
        return source.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(uuid + ".dat");
    }

    private static String joinNames(List<Target> targets) {
        return targets.stream().map(Target::displayName).collect(Collectors.joining(", "));
    }

    // ---- Helpers de construção ----

    private static Target self(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        return Target.of(player);
    }

    /** argumento de string + player opcional (seletor/nome/UUID). */
    private static RequiredArgumentBuilder<CommandSourceStack, String> arg(
            String name, SuggestionProvider<CommandSourceStack> suggestions, StrPlayerAction action) {
        RequiredArgumentBuilder<CommandSourceStack, String> cmd = argument(name, StringArgumentType.string())
                .suggests(suggestions)
                .executes(ctx -> action.run(ctx.getSource(), List.of(self(ctx)), StringArgumentType.getString(ctx, name)));
        return cmd.then(argument("player", StringArgumentType.string()).suggests(FarmPlayerArgument.SUGGESTIONS)
                .executes(ctx -> action.run(ctx.getSource(),
                        FarmPlayerArgument.resolve(ctx.getSource(), StringArgumentType.getString(ctx, "player")),
                        StringArgumentType.getString(ctx, name))));
    }

    /** argumento de string + inteiro + player opcional. */
    private static RequiredArgumentBuilder<CommandSourceStack, String> intArg(
            String name, SuggestionProvider<CommandSourceStack> suggestions, StrIntPlayerAction action) {
        return argument(name, StringArgumentType.string()).suggests(suggestions)
                .then(argument("amount", IntegerArgumentType.integer(1, 100_000_000))
                        .executes(ctx -> action.run(ctx.getSource(), List.of(self(ctx)),
                                StringArgumentType.getString(ctx, name), IntegerArgumentType.getInteger(ctx, "amount")))
                        .then(argument("player", StringArgumentType.string()).suggests(FarmPlayerArgument.SUGGESTIONS)
                                .executes(ctx -> action.run(ctx.getSource(),
                                        FarmPlayerArgument.resolve(ctx.getSource(), StringArgumentType.getString(ctx, "player")),
                                        StringArgumentType.getString(ctx, name),
                                        IntegerArgumentType.getInteger(ctx, "amount")))));
    }

    /** literal + player opcional. */
    private static ArgumentBuilder<CommandSourceStack, ?> playerLeaf(String literal, PlayerAction action) {
        return literal(literal)
                .executes(ctx -> action.run(ctx.getSource(), List.of(self(ctx))))
                .then(argument("player", StringArgumentType.string()).suggests(FarmPlayerArgument.SUGGESTIONS)
                        .executes(ctx -> action.run(ctx.getSource(),
                                FarmPlayerArgument.resolve(ctx.getSource(), StringArgumentType.getString(ctx, "player")))));
    }
}