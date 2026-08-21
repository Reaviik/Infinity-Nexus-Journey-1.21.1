package com.Infinity.Nexus.Farm.networking;

import com.Infinity.Nexus.Farm.networking.packet.CycleRecipePacket;
import com.Infinity.Nexus.Farm.networking.packet.FarmActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.FarmHudSyncPacket;
import com.Infinity.Nexus.Farm.networking.packet.FarmItemTransferPacket;
import com.Infinity.Nexus.Farm.networking.packet.FarmRecipeUnlockSyncPacket;
import com.Infinity.Nexus.Farm.networking.packet.FarmTechSyncPacket;
import com.Infinity.Nexus.Farm.networking.packet.ManagerAutoCollectPacket;
import com.Infinity.Nexus.Farm.networking.packet.ManagerUpgradePacket;
import com.Infinity.Nexus.Farm.networking.packet.RecipeUnlockActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.TechnologyActionPacket;
import com.Infinity.Nexus.Farm.networking.packet.ToggleFarmStatusPacket;
import com.Infinity.Nexus.Farm.networking.packet.WarehouseActionPacket;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModMessages {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1")
                .versioned("1.0")
                .optional();

        registrar.playToServer(
                ToggleFarmStatusPacket.TYPE,
                ToggleFarmStatusPacket.CODEC,
                ToggleFarmStatusPacket::handleServer
        );

        registrar.playToServer(
                CycleRecipePacket.TYPE,
                CycleRecipePacket.CODEC,
                CycleRecipePacket::handleServer
        );

        registrar.playToServer(
                FarmActionPacket.TYPE,
                FarmActionPacket.CODEC,
                FarmActionPacket::handleServer
        );

        registrar.playToServer(
                TechnologyActionPacket.TYPE,
                TechnologyActionPacket.CODEC,
                TechnologyActionPacket::handleServer
        );

        registrar.playToServer(
                RecipeUnlockActionPacket.TYPE,
                RecipeUnlockActionPacket.CODEC,
                RecipeUnlockActionPacket::handleServer
        );

        registrar.playToServer(
                ManagerUpgradePacket.TYPE,
                ManagerUpgradePacket.CODEC,
                ManagerUpgradePacket::handleServer
        );

        registrar.playToServer(
                ManagerAutoCollectPacket.TYPE,
                ManagerAutoCollectPacket.CODEC,
                ManagerAutoCollectPacket::handleServer
        );

        registrar.playToServer(
                WarehouseActionPacket.TYPE,
                WarehouseActionPacket.CODEC,
                WarehouseActionPacket::handleServer
        );

        registrar.playToClient(
                FarmHudSyncPacket.TYPE,
                FarmHudSyncPacket.CODEC,
                FarmHudSyncPacket::handleClient
        );

        registrar.playToClient(
                FarmTechSyncPacket.TYPE,
                FarmTechSyncPacket.CODEC,
                FarmTechSyncPacket::handleClient
        );

        registrar.playToClient(
                FarmRecipeUnlockSyncPacket.TYPE,
                FarmRecipeUnlockSyncPacket.CODEC,
                FarmRecipeUnlockSyncPacket::handleClient
        );

        registrar.playToClient(
                FarmItemTransferPacket.TYPE,
                FarmItemTransferPacket.CODEC,
                FarmItemTransferPacket::handleClient
        );
    }

    public static void sendToServer(ToggleFarmStatusPacket packet) {
        PacketDistributor.sendToServer(packet);
    }
}