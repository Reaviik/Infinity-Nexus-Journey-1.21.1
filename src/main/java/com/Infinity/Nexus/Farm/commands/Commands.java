package com.Infinity.Nexus.Farm.commands;

import com.Infinity.Nexus.Farm.client.PlayerFarmData;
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
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class Commands {

    private interface ArgAction {
        int run(CommandSourceStack source, ServerPlayer player, String arg) throws CommandSyntaxException;
    }

    private interface PlayerAction {
        int run(CommandSourceStack source, ServerPlayer player) throws CommandSyntaxException;
    }

    public Commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("farmadmin")
                        .requires(source -> source.hasPermission(4))
                        .then(literal("tech")
                                .then(literal("unlock").then(arg("id", Commands::techUnlock)))
                                .then(literal("lock").then(arg("id", Commands::techLock)))
                                .then(playerLeaf("list", Commands::techList)))
                        .then(literal("recipe")
                                .then(literal("unlock").then(arg("id", Commands::recipeUnlock)))
                                .then(literal("lock").then(arg("id", Commands::recipeLock)))
                                .then(playerLeaf("list", Commands::recipeList)))
                        .then(literal("era")
                                .then(literal("set")
                                        .then(argument("index", IntegerArgumentType.integer(0, Math.max(0, EraRegistry.getEraCount() - 1)))
                                                .executes(ctx -> eraSet(ctx.getSource(), self(ctx), IntegerArgumentType.getInteger(ctx, "index")))
                                                .then(argument("player", EntityArgument.player())
                                                        .executes(ctx -> eraSet(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), IntegerArgumentType.getInteger(ctx, "index"))))))
                                .then(playerLeaf("list", Commands::eraList)))
                        .then(literal("resources")
                                .then(literal("clear")
                                        .then(argument("target", StringArgumentType.string())
                                                .executes(ctx -> resourcesClear(ctx.getSource(), self(ctx), StringArgumentType.getString(ctx, "target")))
                                                .then(argument("player", EntityArgument.player())
                                                        .executes(ctx -> resourcesClear(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "target"))))))
                                .then(playerLeaf("list", Commands::resourcesList)))
                        .then(literal("reset")
                                .then(playerLeaf("progression", Commands::resetProgression))
                                .then(playerLeaf("all", Commands::resetAll)))
        );
    }

    // ---- Tecnologias ----

    private static int techUnlock(CommandSourceStack source, ServerPlayer player, String id) {
        if (TechnologyRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.tech_not_found", id));
            return 0;
        }
        PlayerFarmData.unlockTech(player, id);
        source.sendSuccess(() -> Component.translatable("commands.farm.tech_unlocked", id, player.getDisplayName()), true);
        return 1;
    }

    private static int techLock(CommandSourceStack source, ServerPlayer player, String id) {
        PlayerFarmData.lockTech(player, id);
        source.sendSuccess(() -> Component.translatable("commands.farm.tech_locked", id, player.getDisplayName()), true);
        return 1;
    }

    private static int techList(CommandSourceStack source, ServerPlayer player) {
        java.util.Set<String> unlocked = PlayerFarmData.getUnlockedTechs(player);
        source.sendSuccess(() -> Component.literal("Techs de " + player.getName().getString() + ": "
                + (unlocked.isEmpty() ? "(nenhuma)" : String.join(", ", unlocked))), false);
        return unlocked.size();
    }

    // ---- Receitas ----

    private static int recipeUnlock(CommandSourceStack source, ServerPlayer player, String id) {
        if (RecipeUnlockRegistry.getById(id) == null) {
            source.sendFailure(Component.translatable("commands.farm.recipe_not_found", id));
            return 0;
        }
        PlayerFarmData.unlockRecipe(player, id);
        source.sendSuccess(() -> Component.translatable("commands.farm.recipe_unlocked", id, player.getDisplayName()), true);
        return 1;
    }

    private static int recipeLock(CommandSourceStack source, ServerPlayer player, String id) {
        PlayerFarmData.lockRecipe(player, id);
        source.sendSuccess(() -> Component.translatable("commands.farm.recipe_locked", id, player.getDisplayName()), true);
        return 1;
    }

    private static int recipeList(CommandSourceStack source, ServerPlayer player) {
        java.util.Set<String> unlocked = PlayerFarmData.getUnlockedRecipes(player);
        source.sendSuccess(() -> Component.literal("Receitas de " + player.getName().getString() + ": "
                + (unlocked.isEmpty() ? "(nenhuma)" : String.join(", ", unlocked))), false);
        return unlocked.size();
    }

    // ---- Eras ----

    private static int eraSet(CommandSourceStack source, ServerPlayer player, int index) {
        PlayerFarmData.setEraIndex(player, index);
        source.sendSuccess(() -> Component.translatable("commands.farm.era_set", index + 1, player.getDisplayName()), true);
        return 1;
    }

    private static int eraList(CommandSourceStack source, ServerPlayer player) {
        int current = PlayerFarmData.getEraIndex(player);
        source.sendSuccess(() -> Component.literal("Era atual de " + player.getName().getString() + ": "
                + (current + 1) + " / " + EraRegistry.getEraCount()), false);
        return current;
    }

    // ---- Recursos ----

    private static int resourcesClear(CommandSourceStack source, ServerPlayer player, String target) {
        if (target.equalsIgnoreCase("all")) {
            PlayerFarmData.clearResources(player);
            source.sendSuccess(() -> Component.translatable("commands.farm.resources_cleared", player.getDisplayName()), true);
        } else {
            PlayerFarmData.clearItem(player, target);
            source.sendSuccess(() -> Component.translatable("commands.farm.resource_cleared", target, player.getDisplayName()), true);
        }
        return 1;
    }

    private static int resourcesList(CommandSourceStack source, ServerPlayer player) {
        List<PlayerFarmData.ItemEntry> items = PlayerFarmData.getItems(player);
        source.sendSuccess(() -> {
            if (items.isEmpty()) {
                return Component.literal("Sem recursos salvos para " + player.getName().getString() + ".");
            }
            MutableComponent comp = Component.literal("Recursos de " + player.getName().getString() + ":");
            for (PlayerFarmData.ItemEntry entry : items) {
                comp.append(Component.literal("\n - " + entry.itemId() + " x" + entry.amount()));
            }
            return comp;
        }, false);
        return items.size();
    }

    // ---- Reset ----

    private static int resetProgression(CommandSourceStack source, ServerPlayer player) {
        PlayerFarmData.resetProgression(player);
        source.sendSuccess(() -> Component.translatable("commands.farm.reset_progression", player.getDisplayName()), true);
        return 1;
    }

    private static int resetAll(CommandSourceStack source, ServerPlayer player) {
        PlayerFarmData.resetProgression(player);
        PlayerFarmData.clearResources(player);
        source.sendSuccess(() -> Component.translatable("commands.farm.reset_all", player.getDisplayName()), true);
        return 1;
    }

    // ---- Helpers de construção ----

    private static ServerPlayer self(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getSource().getPlayerOrException();
    }

    private static ArgumentBuilder<CommandSourceStack, ?> arg(String name, ArgAction action) {
        RequiredArgumentBuilder<CommandSourceStack, String> cmd = argument(name, StringArgumentType.string())
                .executes(ctx -> action.run(ctx.getSource(), self(ctx), StringArgumentType.getString(ctx, name)));
        return cmd.then(argument("player", EntityArgument.player())
                .executes(ctx -> action.run(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, name))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> playerLeaf(String literal, PlayerAction action) {
        return literal(literal)
                .executes(ctx -> action.run(ctx.getSource(), self(ctx)))
                .then(argument("player", EntityArgument.player())
                        .executes(ctx -> action.run(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))));
    }
}