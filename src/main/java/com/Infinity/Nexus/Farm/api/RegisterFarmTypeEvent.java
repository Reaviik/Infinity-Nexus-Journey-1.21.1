package com.Infinity.Nexus.Farm.api;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Evento do mod bus para registrar novos {@link FarmType}s.
 * <p>
 * Addons se registram no construtor do mod:
 * <pre>
 * modEventBus.addListener((RegisterFarmTypeEvent event) ->
 *         event.register(new FarmType(...)));
 * </pre>
 * O evento é disparado pela Infinity Nexus Farm durante o
 * {@code FMLCommonSetupEvent}, após todos os mods terem sido construídos.
 */
public class RegisterFarmTypeEvent extends Event implements IModBusEvent {

    private final List<FarmType> farmTypes = new ArrayList<>();

    public void register(FarmType farmType) {
        farmTypes.add(farmType);
    }

    public List<FarmType> getFarmTypes() {
        return Collections.unmodifiableList(farmTypes);
    }
}