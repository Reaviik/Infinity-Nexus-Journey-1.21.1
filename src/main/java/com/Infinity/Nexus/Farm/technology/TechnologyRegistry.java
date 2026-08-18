package com.Infinity.Nexus.Farm.technology;

import com.Infinity.Nexus.Farm.networking.packet.FarmTechSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Registro das tecnologias/eras disponíveis no manager.
 * <p>
 * As tecnologias são carregadas de datapacks ({@code data/<namespace>/technology/<id>.json})
 * pelo {@link TechnologyReloadListener} no servidor, e sincronizadas ao cliente via
 * {@link FarmTechSyncPacket}. No servidor o registro é populado pelo reload listener;
 * no cliente é populado pelo handler do pacote.
 */
public class TechnologyRegistry {

    private static final Map<String, Technology> TECHNOLOGIES = new LinkedHashMap<>();

    private TechnologyRegistry() {
    }

    public static void setTechnologies(Collection<Technology> technologies) {
        TECHNOLOGIES.clear();
        if (technologies != null) {
            for (Technology technology : technologies) {
                if (technology != null && technology.id() != null && !technology.id().isEmpty()) {
                    TECHNOLOGIES.put(technology.id(), technology);
                }
            }
        }
    }

    public static List<Technology> getAll() {
        return List.copyOf(TECHNOLOGIES.values());
    }

    public static List<Technology> getByEra(String era) {
        return TECHNOLOGIES.values().stream().filter(t -> era.equals(t.era())).toList();
    }

    public static Technology getById(String id) {
        return TECHNOLOGIES.get(id);
    }

    public static boolean hasRequirementsMet(Set<String> unlocked, Technology tech) {
        for (String reqId : tech.requires()) {
            if (!unlocked.contains(reqId))
                return false;
        }
        return true;
    }

    public static String getRequiredNames(Technology tech) {
        return tech.requires().stream()
                .map(id -> {
                    Technology t = getById(id);
                    return t != null ? t.name() : id;
                })
                .collect(Collectors.joining(", "));
    }

    /**
     * Envia as tecnologias e eras atuais para um player (chamado no login e após /reload).
     */
    public static void sendSync(ServerPlayer player) {
        if (player == null)
            return;
        PacketDistributor.sendToPlayer(player, new FarmTechSyncPacket(getAll(), EraRegistry.getAll()));
    }
}