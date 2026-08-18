package com.Infinity.Nexus.Farm.technology;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Registro das eras de evolução do manager.
 * <p>
 * As eras são carregadas de datapacks ({@code data/<namespace>/era/<id>.json})
 * pelo {@link EraReloadListener} no servidor e sincronizadas ao cliente junto
 * com as tecnologias ({@code FarmTechSyncPacket}).
 * <p>
 * As eras são identificadas pelo {@code id} (nome do arquivo). O {@code index}
 * define a ordem de exibição na GUI. As tecnologias referenciam a era pelo
 * {@code id} no campo {@code "era"} do JSON.
 */
public class EraRegistry {

    private static final Map<String, Era> ERAS = new LinkedHashMap<>();
    private static final TreeMap<Integer, String> ID_BY_INDEX = new TreeMap<>();

    private EraRegistry() {
    }

    public static void setEras(Collection<Era> eras) {
        ERAS.clear();
        ID_BY_INDEX.clear();
        if (eras != null) {
            for (Era era : eras) {
                if (era != null && era.id() != null && !era.id().isEmpty()) {
                    ERAS.put(era.id(), era);
                    ID_BY_INDEX.put(era.index(), era.id());
                }
            }
        }
    }

    public static List<Era> getAll() {
        return List.copyOf(ERAS.values());
    }

    /**
     * Registra implicitamente as eras referenciadas por tecnologias que não
     * possuem um arquivo de era correspondente (ex: addon que define a tecnologia
     * mas esquece o arquivo da era), no próximo índice disponível.
     */
    private static void ensureImplicitEras() {
        int next = ID_BY_INDEX.isEmpty() ? 0 : ID_BY_INDEX.lastKey() + 1;
        for (Technology technology : TechnologyRegistry.getAll()) {
            String id = technology.era();
            if (id != null && !id.isEmpty() && !ERAS.containsKey(id)) {
                ERAS.put(id, new Era(id, next, humanizeEraId(id)));
                ID_BY_INDEX.put(next, id);
                next++;
            }
        }
    }

    /**
     * Id da era exibida na posição {@code index}. Se nenhum datapack definir a
     * era, usa o fallback {@code "era_N"}.
     */
    public static String getEraId(int index) {
        ensureImplicitEras();
        String id = ID_BY_INDEX.get(index);
        return id != null ? id : "era_" + (index + 1);
    }

    /**
     * Nome da era. Se nenhum datapack definir a era, usa o fallback
     * (ex: "Era 2", "Era II", "Start").
     */
    public static String getEraName(int index) {
        String id = getEraId(index);
        Era era = ERAS.get(id);
        return era != null ? era.name() : humanizeEraId(id);
    }

    /**
     * Índice da era pelo id (ex: {@code "era_ii"} -> 1), ou -1 se não existir.
     * Usado para bloquear tecnologias/receitas de eras ainda não concluídas.
     */
    public static int getEraIndex(String id) {
        ensureImplicitEras();
        if (id == null || id.isEmpty())
            return -1;
        for (Map.Entry<Integer, String> entry : ID_BY_INDEX.entrySet()) {
            if (entry.getValue().equals(id))
                return entry.getKey();
        }
        return -1;
    }

    /**
     * Item meta de conclusão da era no índice {@code index} (id registrado do item),
     * ou vazio se a era não tem meta.
     */
    public static String getEraGoalItem(int index) {
        String id = getEraId(index);
        Era era = ERAS.get(id);
        return era != null && era.goalItem() != null ? era.goalItem() : "";
    }

    /**
     * Quantidade do item meta necessária para concluir a era no índice {@code index},
     * ou 0 se a era não tem meta.
     */
    public static int getEraGoalCount(int index) {
        String id = getEraId(index);
        Era era = ERAS.get(id);
        return era != null ? era.goalCount() : 0;
    }

    /**
     * Número de eras exibidas na GUI. É o maior índice entre as eras definidas
     * e as eras implicitamente criadas pelas tecnologias, +1.
     */
    public static int getEraCount() {
        ensureImplicitEras();
        return ID_BY_INDEX.isEmpty() ? 0 : ID_BY_INDEX.lastKey() + 1;
    }

    private static String humanizeEraId(String id) {
        if (id.startsWith("era_")) {
            String suffix = id.substring(4);
            return suffix.isEmpty() ? "Era" : "Era " + suffix.toUpperCase(Locale.ROOT);
        }
        return id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
    }
}