package com.Infinity.Nexus.Farm.networking;

import com.Infinity.Nexus.Farm.block.entity.BaseFarmBlockEntity;
import com.Infinity.Nexus.Farm.block.entity.FarmManagerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/**
 * Validações de segurança para handlers de pacotes cliente→servidor:
 * dono do manager, distância de interação e farm conectada ao manager.
 */
public final class PacketValidation {

    /** Raio de interação (blocos). Usado em distância ao quadrado. */
    public static final double INTERACTION_RADIUS_SQR = 64.0 * 64.0;

    private PacketValidation() {
    }

    /**
     * Verifica se o jogador pode interagir com o manager (dono + distância).
     */
    public static boolean canAccessManager(IPayloadContext context, FarmManagerBlockEntity manager) {
        Player player = context.player();
        if (player == null)
            return false;

        UUID owner = manager.getOwnerUuid();
        if (owner != null && !owner.equals(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("message.farm.not_owner"));
            return false;
        }

        if (player.distanceToSqr(manager.getBlockPos().getX() + 0.5,
                manager.getBlockPos().getY() + 0.5, manager.getBlockPos().getZ() + 0.5) > INTERACTION_RADIUS_SQR) {
            player.sendSystemMessage(Component.translatable("message.farm.too_far"));
            return false;
        }
        return true;
    }

    /**
     * Verifica se o jogador está dentro do raio de interação de uma farm.
     */
    public static boolean canAccessFarm(IPayloadContext context, BaseFarmBlockEntity farm) {
        Player player = context.player();
        if (player == null)
            return false;

        BlockPos pos = farm.getBlockPos();
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > INTERACTION_RADIUS_SQR) {
            player.sendSystemMessage(Component.translatable("message.farm.too_far"));
            return false;
        }
        return true;
    }
}
