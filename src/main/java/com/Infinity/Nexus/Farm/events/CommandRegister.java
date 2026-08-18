package com.Infinity.Nexus.Farm.events;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.server.command.ConfigCommand;

@EventBusSubscriber(modid = InfinityNexusFarm.MOD_ID)
public class CommandRegister {
    @SubscribeEvent
    public static void onCommandRegister(RegisterCommandsEvent event) {
        new Commands(event.getDispatcher());
        ConfigCommand.register(event.getDispatcher());
    }
}