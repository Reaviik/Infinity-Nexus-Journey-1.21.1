package com.Infinity.Nexus.Farm.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Registro central de {@link FarmType}s da Infinity Nexus Farm.
 * <p>
 * É povoado durante o {@code FMLCommonSetupEvent} a partir do
 * {@link RegisterFarmTypeEvent}. Addons não devem chamar
 * {@link #register(FarmType)} diretamente — usem o evento.
 */
public final class FarmTypeRegistry {

    private static final Map<ResourceLocation, FarmType> TYPES = new HashMap<>();

    private FarmTypeRegistry() {
    }

    /**
     * Registra um farm type. Chamado internamente pelo mod durante o common setup.
     */
    public static void register(FarmType type) {
        if (TYPES.putIfAbsent(type.id(), type) != null) {
            throw new IllegalStateException("Duplicate farm type: " + type.id());
        }
    }

    @Nullable
    public static FarmType get(ResourceLocation id) {
        return TYPES.get(id);
    }

    public static Collection<FarmType> getAll() {
        return Collections.unmodifiableCollection(TYPES.values());
    }

    @Nullable
    public static FarmType getByBlock(Block block) {
        for (FarmType type : TYPES.values()) {
            if (type.block().get() == block) {
                return type;
            }
        }
        return null;
    }
}