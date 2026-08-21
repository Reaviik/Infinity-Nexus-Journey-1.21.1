package com.Infinity.Nexus.Farm.events;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.api.FarmDefinitionReloadListener;
import com.Infinity.Nexus.Farm.block.common.FarmBase;
import com.Infinity.Nexus.Farm.block.common.TurretBase;
import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.client.PlayerFarmData;
import com.Infinity.Nexus.Farm.raid.RaidManager;
import com.Infinity.Nexus.Farm.raid.RaidReloadListener;
import com.Infinity.Nexus.Farm.raid.turret.TurretReloadListener;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockReloadListener;
import com.Infinity.Nexus.Farm.technology.EraReloadListener;
import com.Infinity.Nexus.Farm.technology.TechnologyReloadListener;
import com.Infinity.Nexus.Farm.technology.TechnologyRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = InfinityNexusFarm.MOD_ID)
public class Listeners {

    private static final long CONFIRMATION_TIMEOUT_MS = 10_000L;
    private static final Map<UUID, ConfirmationEntry> confirmations = new ConcurrentHashMap<>();

    private record ConfirmationEntry(BlockPos pos, long timestamp) {
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        // Restaura uma raid salva (unload/restart) quando a dimensão carrega.
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            RaidManager.onLevelLoad(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Pre event) {
        RaidManager.tick();
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        FarmDefinitionReloadListener.register(event);
        TechnologyReloadListener.register(event);
        EraReloadListener.register(event);
        RecipeUnlockReloadListener.register(event);
        RaidReloadListener.register(event);
        TurretReloadListener.register(event);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        // Envia os dados salvos do player para o cliente, para que a overlay apareça ao entrar
        PlayerFarmData.sendSync(player);
        // Avança a era se a meta foi atingida enquanto o player esteve offline
        PlayerFarmData.tryAdvanceEra(player);
        // Envia as tecnologias do datapack para o cliente renderizar as eras do manager
        TechnologyRegistry.sendSync(player);
        // Envia as receitas desbloqueáveis do datapack
        RecipeUnlockRegistry.sendSync(player);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof Player player) {
            confirmations.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        // ServerPlayer#restoreFrom só copia a chave "PlayerPersisted" no respawn;
        // preserva a tag do mod (recursos, techs, receitas, farms) no novo player.
        PlayerFarmData.copyDataTo(event.getEntity(), event.getOriginal());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Re-sincroniza a overlay/HUD com os dados preservados após o respawn.
            PlayerFarmData.sendSync(player);
        }
    }

    @SubscribeEvent
    public static void onBlockBreakStarter(BlockEvent.BreakEvent event){
        // Durante uma raid ativa que cobre a máquina, farms e managers NÃO podem
        // ser quebrados (torres de defesa continuam livres para reposicionar).
        if (event.getState().getBlock() instanceof FarmBase
                && !(event.getState().getBlock() instanceof TurretBase)
                && RaidManager.isUnderRaidProtection(event.getLevel(), event.getPos())) {
            if (event.getPlayer() instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.farm.raid_blocks_break"));
            }
            event.setCanceled(true);
            return;
        }

        Player player = event.getPlayer();
        BlockEntity entity = event.getLevel().getBlockEntity(event.getPos());

        if (entity instanceof BaseFarmBlockEntity farm) {
            boolean dropped = farm.dropItemsInWorld();
            if (!dropped) {
                if (!player.isShiftKeyDown()) {
                    if (!player.level().isClientSide) {
                        player.sendSystemMessage(Component.translatable("message.farm.farm_full_break"));
                        event.setCanceled(true);
                    }
                    return;
                } else {
                    if (!player.level().isClientSide) {
                        UUID uuid = player.getUUID();
                        long now = System.currentTimeMillis();
                        ConfirmationEntry pending = confirmations.get(uuid);
                        boolean confirmed = pending != null
                                && pending.pos().equals(event.getPos())
                                && now - pending.timestamp() <= CONFIRMATION_TIMEOUT_MS;
                        if (!confirmed) {
                            confirmations.put(uuid, new ConfirmationEntry(event.getPos(), now));
                            event.setCanceled(true);
                            player.sendSystemMessage(Component.translatable("message.farm.confirm_break"));
                            return;
                        } else {
                            confirmations.remove(uuid);
                            farm.dropItemsInWorld(true);
                            player.sendSystemMessage(Component.translatable("message.farm.farm_removed"));
                        }
                    }
                }
            }
            // A farm será quebrada: guarda tier e processos na data do player para restaurar ao re-colocar
            if (!player.level().isClientSide) {
                PlayerFarmData.saveFarmData(player, farm.getFarmType(), farm.getTier(), farm.getTotalProcesses(), farm.getSelectedRecipeId(), event.getPos());
            }
        }
        // O manager grava os próprios dados no item dropado em FarmManager#onRemove
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        // Durante uma raid ativa que cobre a posição, farms e managers NÃO podem
        // ser colocados (torres de defesa continuam livres para reforçar).
        if (event.getPlacedBlock().getBlock() instanceof FarmBase
                && !(event.getPlacedBlock().getBlock() instanceof TurretBase)
                && RaidManager.isUnderRaidProtection(event.getLevel(), event.getPos())) {
            if (event.getEntity() instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.farm.raid_blocks_place"));
            }
            event.setCanceled(true);
        }
    }
}