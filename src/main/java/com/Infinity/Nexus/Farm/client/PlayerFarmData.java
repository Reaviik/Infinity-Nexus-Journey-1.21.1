package com.Infinity.Nexus.Farm.client;

import com.Infinity.Nexus.Farm.networking.packet.FarmHudSyncPacket;
import com.Infinity.Nexus.Farm.recipe.RecipeUnlockRegistry;
import com.Infinity.Nexus.Farm.technology.EraRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Guarda na data do player (persistent data) cada item individualmente (id + quantidade),
 * o progresso das tecnologias (liberadas/compradas) e os dados de farms/manager quebrados.
 * <pre>
 *  data: "infinity_nexus_farm" -> {
 *    items: [ { itemId, amount } ],
 *    unlockedTechs: [ "copper_golem_press", ... ],
 *    boughtTechs: [ ... ],
 *    farmData: [ { farmType, tier, totalProcesses } ]
 *  }
 * </pre>
 */
public class PlayerFarmData {

    private static final String DATA_TAG = "infinity_nexus_farm";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_ITEM_ID = "itemId";
    private static final String KEY_AMOUNT = "amount";
    private static final String KEY_UNLOCKED = "unlockedTechs";
    private static final String KEY_BOUGHT = "boughtTechs";
    private static final String KEY_UNLOCKED_RECIPES = "unlockedRecipes";
    private static final String KEY_FARM_DATA = "farmData";
    private static final String KEY_ERA = "eraIndex";
    private static final String KEY_ERA_RESOURCES = "eraResources";

    public record ItemEntry(String itemId, int amount) {

        public ItemStack toStack() {
            if (itemId == null || itemId.isEmpty() || amount <= 0)
                return ItemStack.EMPTY;
            ResourceLocation id = ResourceLocation.tryParse(itemId);
            if (id == null)
                return ItemStack.EMPTY;
            var item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            return item != null ? new ItemStack(item, amount) : ItemStack.EMPTY;
        }
    }

    /**
     * Mudança de quantidade registrada no cliente em um sync (para o efeito +/- na overlay).
     */
    public record ResourceDelta(int delta, long timestamp) {
    }

    /**
     * Dados de uma farm quebrada (para restaurar tier e processos ao re-colocar).
     * {@code position} ("x,y,z") identifica de onde a farm foi quebrada, permitindo
     * guardar várias farms do mesmo tipo simultaneamente.
     */
    public record FarmData(String farmType, int tier, int totalProcesses, String recipeId, String position) {
    }

    // ---- Cache client-side (o que a overlay renderiza) ----

    private static final List<ItemEntry> cachedItems = new ArrayList<>();
    private static final Set<String> cachedUnlockedTechs = new HashSet<>();
    private static final Set<String> cachedBoughtTechs = new HashSet<>();
    private static final Set<String> cachedUnlockedRecipes = new HashSet<>();
    private static final Map<String, ResourceDelta> cachedDeltas = new HashMap<>();
    private static boolean cachedDeltasInitialized = false;
    private static int cachedEraIndex = 0;
    private static final List<ItemEntry> cachedEraResources = new ArrayList<>();

    public static void setClientItems(List<ItemEntry> items) {
        Map<String, Integer> oldAmounts = new HashMap<>();
        for (ItemEntry entry : cachedItems) {
            oldAmounts.merge(entry.itemId(), entry.amount(), Integer::sum);
        }

        cachedItems.clear();
        Map<String, Integer> newAmounts = new HashMap<>();
        if (items != null) {
            for (ItemEntry entry : items) {
                if (entry != null && entry.itemId() != null && !entry.itemId().isEmpty() && entry.amount() > 0) {
                    cachedItems.add(entry);
                    newAmounts.merge(entry.itemId(), entry.amount(), Integer::sum);
                }
            }
        }

        if (cachedDeltasInitialized) {
            long now = System.currentTimeMillis();
            Set<String> allIds = new HashSet<>();
            allIds.addAll(oldAmounts.keySet());
            allIds.addAll(newAmounts.keySet());
            for (String id : allIds) {
                int delta = newAmounts.getOrDefault(id, 0) - oldAmounts.getOrDefault(id, 0);
                if (delta != 0) {
                    cachedDeltas.put(id, new ResourceDelta(delta, now));
                }
            }
        }
        cachedDeltasInitialized = true;
    }

    public static List<ItemEntry> getClientItems() {
        return cachedItems;
    }

    public static boolean hasClientItems() {
        return !cachedItems.isEmpty();
    }

    public static ResourceDelta getClientDelta(String itemId) {
        return cachedDeltas.get(itemId);
    }

    public static void pruneClientDeltas(long olderThanMs) {
        if (cachedDeltas.isEmpty())
            return;
        long cutoff = System.currentTimeMillis() - olderThanMs;
        cachedDeltas.entrySet().removeIf(entry -> entry.getValue().timestamp() < cutoff);
    }

    // ---- Cache client-side de tecnologias ----

    public static void setClientUnlockedTechs(Set<String> techs) {
        cachedUnlockedTechs.clear();
        if (techs != null) {
            cachedUnlockedTechs.addAll(techs);
        }
    }

    public static void setClientBoughtTechs(Set<String> techs) {
        cachedBoughtTechs.clear();
        if (techs != null) {
            cachedBoughtTechs.addAll(techs);
        }
    }

    public static Set<String> getClientUnlockedTechs() {
        return new HashSet<>(cachedUnlockedTechs);
    }

    public static Set<String> getClientBoughtTechs() {
        return new HashSet<>(cachedBoughtTechs);
    }

    public static boolean isClientTechUnlocked(String techId) {
        return cachedUnlockedTechs.contains(techId);
    }

    public static boolean isClientTechBought(String techId) {
        return cachedBoughtTechs.contains(techId);
    }

    // ---- Cache client-side de receitas desbloqueadas ----

    public static void setClientUnlockedRecipes(Set<String> recipes) {
        cachedUnlockedRecipes.clear();
        if (recipes != null) {
            cachedUnlockedRecipes.addAll(recipes);
        }
    }

    public static Set<String> getClientUnlockedRecipes() {
        return new HashSet<>(cachedUnlockedRecipes);
    }

    /**
     * Receita desbloqueada no cliente: desbloqueada explicitamente pelo player OU
     * sem entrada de unlock de datapack (sempre disponível, ex: combustíveis base).
     */
    public static boolean isClientRecipeUnlocked(String recipeId) {
        return cachedUnlockedRecipes.contains(recipeId)
                || RecipeUnlockRegistry.getById(recipeId) == null;
    }

    // ---- Persistência na data do player (lado servidor) ----

    /**
     * Soma a quantidade de um item à quantidade já salva para aquele item específico.
     */
    public static void add(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty())
            return;
        List<ItemEntry> items = getItems(player);
        String itemId = stack.getItemHolder().getRegisteredName();

        boolean found = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).itemId().equals(itemId)) {
                items.set(i, new ItemEntry(itemId, saturate(items.get(i).amount() + stack.getCount())));
                found = true;
                break;
            }
        }
        if (!found)
            items.add(new ItemEntry(itemId, saturate(stack.getCount())));

        saveItems(player, items);
        addEraResources(player, stack);
        tryAdvanceEra(player);
    }

    public static void saveItems(Player player, List<ItemEntry> items) {
        if (player == null)
            return;
        CompoundTag tag = getTag(player);

        ListTag list = new ListTag();
        if (items != null) {
            for (ItemEntry entry : items) {
                if (entry == null || entry.itemId() == null || entry.itemId().isEmpty() || entry.amount() <= 0)
                    continue;
                CompoundTag itemTag = new CompoundTag();
                itemTag.putString(KEY_ITEM_ID, entry.itemId());
                itemTag.putInt(KEY_AMOUNT, entry.amount());
                list.add(itemTag);
            }
        }
        tag.put(KEY_ITEMS, list);
        saveTag(player, tag);
    }

    public static List<ItemEntry> getItems(Player player) {
        List<ItemEntry> result = new ArrayList<>();
        if (player == null)
            return result;

        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_TAG, Tag.TAG_COMPOUND))
            return result;
        CompoundTag tag = root.getCompound(DATA_TAG);

        // Migração do formato antigo (um único item: itemId + amount)
        if (!tag.contains(KEY_ITEMS, Tag.TAG_LIST) && tag.contains(KEY_ITEM_ID, Tag.TAG_STRING)) {
            String oldId = tag.getString(KEY_ITEM_ID);
            int oldAmount = tag.getInt(KEY_AMOUNT);
            tag.remove(KEY_ITEM_ID);
            tag.remove(KEY_AMOUNT);
            ListTag oldList = new ListTag();
            if (!oldId.isEmpty() && oldAmount > 0) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putString(KEY_ITEM_ID, oldId);
                itemTag.putInt(KEY_AMOUNT, oldAmount);
                oldList.add(itemTag);
            }
            tag.put(KEY_ITEMS, oldList);
            root.put(DATA_TAG, tag);
        }

        ListTag list = tag.getList(KEY_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            String itemId = itemTag.getString(KEY_ITEM_ID);
            int amount = itemTag.getInt(KEY_AMOUNT);
            if (!itemId.isEmpty() && amount > 0)
                result.add(new ItemEntry(itemId, amount));
        }
        return result;
    }

    public static int getTotalAmount(Player player) {
        int total = 0;
        for (ItemEntry entry : getItems(player)) {
            total = saturate(total + entry.amount());
        }
        return total;
    }

    public static int getItemAmount(Player player, String itemId) {
        if (player == null || itemId == null || itemId.isEmpty()) {
            return 0;
        }
        return getItems(player).stream()
                .filter(e -> e.itemId().equals(itemId))
                .mapToInt(ItemEntry::amount)
                .sum();
    }

    public static boolean hasItems(Player player, List<ItemStack> required) {
        if (required == null || required.isEmpty())
            return true;
        List<ItemEntry> items = getItems(player);
        for (ItemStack req : required) {
            if (req == null || req.isEmpty())
                continue;
            String itemId = req.getItemHolder().getRegisteredName();
            int owned = items.stream()
                    .filter(e -> e.itemId().equals(itemId))
                    .mapToInt(ItemEntry::amount)
                    .sum();
            if (owned < req.getCount())
                return false;
        }
        return true;
    }

    public static boolean consumeItems(Player player, List<ItemStack> required) {
        if (required == null || required.isEmpty())
            return true;
        if (!hasItems(player, required))
            return false;

        List<ItemEntry> items = getItems(player);
        for (ItemStack req : required) {
            if (req == null || req.isEmpty())
                continue;
            String itemId = req.getItemHolder().getRegisteredName();
            for (int i = 0; i < items.size(); i++) {
                ItemEntry entry = items.get(i);
                if (entry.itemId().equals(itemId)) {
                    int remaining = entry.amount() - req.getCount();
                    if (remaining <= 0) {
                        items.remove(i);
                    } else {
                        items.set(i, new ItemEntry(itemId, remaining));
                    }
                    break;
                }
            }
        }

        saveItems(player, items);
        sendSync(player);
        return true;
    }

    /**
     * Consome uma quantidade parcial de um item específico da data do player.
     * Não envia sync quando já foi consumido nada (para não spammar o cliente).
     *
     * @return quantidade efetivamente consumida
     */
    public static int consumeItems(Player player, String itemId, int amount) {
        if (player == null || itemId == null || itemId.isEmpty() || amount <= 0)
            return 0;
        List<ItemEntry> items = getItems(player);
        int remaining = amount;
        for (int i = 0; i < items.size() && remaining > 0; i++) {
            ItemEntry entry = items.get(i);
            if (!entry.itemId().equals(itemId))
                continue;
            int toRemove = Math.min(remaining, entry.amount());
            int left = entry.amount() - toRemove;
            if (left <= 0) {
                items.remove(i);
                i--;
            } else {
                items.set(i, new ItemEntry(itemId, left));
            }
            remaining -= toRemove;
        }
        int consumed = amount - remaining;
        if (consumed > 0) {
            saveItems(player, items);
            sendSync(player);
        }
        return consumed;
    }

    // ---- Tecnologias (liberadas / compradas) ----

    public static Set<String> getUnlockedTechs(Player player) {
        Set<String> result = new HashSet<>();
        if (player == null)
            return result;
        ListTag list = getTag(player).getList(KEY_UNLOCKED, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            String id = list.getString(i);
            if (!id.isEmpty())
                result.add(id);
        }
        return result;
    }

    public static Set<String> getBoughtTechs(Player player) {
        Set<String> result = new HashSet<>();
        if (player == null)
            return result;
        ListTag list = getTag(player).getList(KEY_BOUGHT, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            String id = list.getString(i);
            if (!id.isEmpty())
                result.add(id);
        }
        return result;
    }

    public static boolean isTechUnlocked(Player player, String techId) {
        return getUnlockedTechs(player).contains(techId);
    }

    public static boolean isTechBought(Player player, String techId) {
        return getBoughtTechs(player).contains(techId);
    }

    public static void unlockTech(Player player, String techId) {
        if (player == null || techId == null || techId.isEmpty())
            return;
        Set<String> set = getUnlockedTechs(player);
        set.add(techId);
        saveStringSet(player, KEY_UNLOCKED, set);
        sendSync(player);
    }

    public static void buyTech(Player player, String techId) {
        if (player == null || techId == null || techId.isEmpty())
            return;
        Set<String> set = getBoughtTechs(player);
        set.add(techId);
        saveStringSet(player, KEY_BOUGHT, set);
        sendSync(player);
    }

    /**
     * Bloqueia uma tecnologia: remove do conjunto de liberadas e compradas.
     */
    public static void lockTech(Player player, String techId) {
        if (player == null || techId == null || techId.isEmpty())
            return;
        Set<String> unlocked = getUnlockedTechs(player);
        unlocked.remove(techId);
        saveStringSet(player, KEY_UNLOCKED, unlocked);
        Set<String> bought = getBoughtTechs(player);
        bought.remove(techId);
        saveStringSet(player, KEY_BOUGHT, bought);
        sendSync(player);
    }

    // ---- Receitas desbloqueadas ----

    public static Set<String> getUnlockedRecipes(Player player) {
        Set<String> result = new HashSet<>();
        if (player == null)
            return result;
        ListTag list = getTag(player).getList(KEY_UNLOCKED_RECIPES, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            String id = list.getString(i);
            if (!id.isEmpty())
                result.add(id);
        }
        return result;
    }

    public static boolean isRecipeUnlocked(Player player, String recipeId) {
        return getUnlockedRecipes(player).contains(recipeId);
    }

    public static void unlockRecipe(Player player, String recipeId) {
        if (player == null || recipeId == null || recipeId.isEmpty())
            return;
        Set<String> set = getUnlockedRecipes(player);
        set.add(recipeId);
        saveStringSet(player, KEY_UNLOCKED_RECIPES, set);
        sendSync(player);
    }

    /**
     * Bloqueia uma receita: remove do conjunto de receitas desbloqueadas.
     */
    public static void lockRecipe(Player player, String recipeId) {
        if (player == null || recipeId == null || recipeId.isEmpty())
            return;
        Set<String> set = getUnlockedRecipes(player);
        set.remove(recipeId);
        saveStringSet(player, KEY_UNLOCKED_RECIPES, set);
        sendSync(player);
    }

    // ---- Progresso de era (conclusão da era atual libera a próxima) ----

    /**
     * Índice da era atual do player (0 = primeira era). As eras avançam quando
     * a meta de conclusão da era atual é atingida (ver {@link #getEraResources}).
     */
    public static int getEraIndex(Player player) {
        if (player == null)
            return 0;
        int index = getTag(player).getInt(KEY_ERA);
        return Math.max(0, index);
    }

    /**
     * Define diretamente o índice da era do player (para fins de administração).
     * O valor é limitado ao intervalo válido das eras carregadas.
     */
    public static void setEraIndex(Player player, int index) {
        if (player == null)
            return;
        int clamped = Math.max(0, Math.min(EraRegistry.getEraCount() - 1, index));
        CompoundTag tag = getTag(player);
        tag.putInt(KEY_ERA, clamped);
        saveTag(player, tag);
        sendSync(player);
    }

    /**
     * Registra o progresso de era no cliente (o que a GUI do manager exibe).
     */
    public static void setClientEraIndex(int index) {
        cachedEraIndex = Math.max(0, index);
    }

    public static int getClientEraIndex() {
        return cachedEraIndex;
    }

    /**
     * Recursos acumulados por era (nunca são consumidos ao comprar tecnologias):
     * cada item produzido e coletado soma aqui. Serve para a meta de conclusão
     * da era (ex.: era I exige 64 copper_coin acumuladas).
     */
    public static List<ItemEntry> getEraResources(Player player) {
        List<ItemEntry> result = new ArrayList<>();
        if (player == null)
            return result;
        ListTag list = getTag(player).getList(KEY_ERA_RESOURCES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            String itemId = tag.getString(KEY_ITEM_ID);
            int amount = tag.getInt(KEY_AMOUNT);
            if (!itemId.isEmpty() && amount > 0)
                result.add(new ItemEntry(itemId, amount));
        }
        return result;
    }

    /**
     * Acumula a produção de um item no contador de recursos por era.
     * Chamado junto com {@link #add(Player, ItemStack)} (coleta da farm/cozinha).
     */
    public static void addEraResources(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty())
            return;
        List<ItemEntry> resources = getEraResources(player);
        String itemId = stack.getItemHolder().getRegisteredName();
        boolean found = false;
        for (int i = 0; i < resources.size(); i++) {
            if (resources.get(i).itemId().equals(itemId)) {
                resources.set(i, new ItemEntry(itemId, saturate(resources.get(i).amount() + stack.getCount())));
                found = true;
                break;
            }
        }
        if (!found)
            resources.add(new ItemEntry(itemId, saturate(stack.getCount())));

        ListTag list = new ListTag();
        for (ItemEntry entry : resources) {
            if (entry == null || entry.itemId() == null || entry.itemId().isEmpty() || entry.amount() <= 0)
                continue;
            CompoundTag itemTag = new CompoundTag();
            itemTag.putString(KEY_ITEM_ID, entry.itemId());
            itemTag.putInt(KEY_AMOUNT, entry.amount());
            list.add(itemTag);
        }
        CompoundTag tag = getTag(player);
        tag.put(KEY_ERA_RESOURCES, list);
        saveTag(player, tag);
    }

    public static int getEraResourceAmount(Player player, String itemId) {
        if (itemId == null)
            return 0;
        return getEraResources(player).stream()
                .filter(e -> itemId.equals(e.itemId()))
                .mapToInt(ItemEntry::amount)
                .sum();
    }

    public static void setClientEraResources(List<ItemEntry> resources) {
        cachedEraResources.clear();
        if (resources != null) {
            for (ItemEntry entry : resources) {
                if (entry != null && entry.itemId() != null && !entry.itemId().isEmpty() && entry.amount() > 0) {
                    cachedEraResources.add(entry);
                }
            }
        }
    }

    public static List<ItemEntry> getClientEraResources() {
        return new ArrayList<>(cachedEraResources);
    }

    public static int getClientEraResourceAmount(String itemId) {
        if (itemId == null)
            return 0;
        return cachedEraResources.stream()
                .filter(e -> itemId.equals(e.itemId()))
                .mapToInt(ItemEntry::amount)
                .sum();
    }

    /**
     * A era atual está concluída? (meta atingida ou era sem meta = sempre concluída
     * se for a última era liberada).
     */
    public static boolean isEraCompleted(Player player, int eraIndex) {
        if (player == null)
            return false;
        String goalItem = EraRegistry.getEraGoalItem(eraIndex);
        int goalCount = EraRegistry.getEraGoalCount(eraIndex);
        if (goalItem.isEmpty() || goalCount <= 0)
            return true;
        return getEraResourceAmount(player, goalItem) >= goalCount;
    }

    /**
     * Libera a próxima era quando a atual está concluída. Eras **sem meta**
     * não bloqueiam a seguinte e são avançadas automaticamente; eras com meta
     * param o progresso até a meta ser atingida. Chamado após adicionar recursos
     * (coleta) e no login.
     *
     * @return true se o player avançou de era
     */
    public static boolean tryAdvanceEra(Player player) {
        if (player == null)
            return false;
        int current = getEraIndex(player);
        boolean advanced = false;
        while (current < EraRegistry.getEraCount() - 1) {
            String goalItem = EraRegistry.getEraGoalItem(current);
            int goalCount = EraRegistry.getEraGoalCount(current);
            if (!goalItem.isEmpty() && goalCount > 0) {
                if (getEraResourceAmount(player, goalItem) < goalCount)
                    break;
            }
            current++;
            advanced = true;
        }
        if (advanced) {
            CompoundTag tag = getTag(player);
            tag.putInt(KEY_ERA, current);
            saveTag(player, tag);
            sendSync(player);
        }
        return advanced;
    }

    // ---- Dados de farms/manager quebrados ----

    public static void saveFarmData(Player player, String farmType, int tier, int totalProcesses, String recipeId, BlockPos pos) {
        if (player == null || farmType == null || farmType.isEmpty())
            return;
        String position = toPosKey(pos);
        List<FarmData> list = getFarmDataList(player);
        // Substitui apenas a entrada da MESMA posição, preservando outras farms do mesmo tipo.
        list.removeIf(d -> d.farmType().equals(farmType) && position.equals(d.position()));
        list.add(new FarmData(farmType, tier, totalProcesses, recipeId, position));
        saveFarmDataList(player, list);
    }

    public static FarmData getFarmData(Player player, String farmType) {
        for (FarmData d : getFarmDataList(player)) {
            if (d.farmType().equals(farmType))
                return d;
        }
        return null;
    }

    /**
     * Remove e retorna os dados de uma farm. Prefere a entrada da posição exata
     * ({@code pos}); se não houver (farm recolocada em outro lugar), usa a entrada
     * mais recente daquele tipo.
     */
    public static FarmData takeFarmData(Player player, String farmType, BlockPos pos) {
        FarmData data = getFarmData(player, farmType);
        if (data != null) {
            String position = toPosKey(pos);
            List<FarmData> list = getFarmDataList(player);
            FarmData exact = null;
            int lastIndex = -1;
            for (int i = 0; i < list.size(); i++) {
                FarmData d = list.get(i);
                if (!d.farmType().equals(farmType))
                    continue;
                lastIndex = i;
                if (position.equals(d.position())) {
                    exact = d;
                    break;
                }
            }
            FarmData chosen = exact != null ? exact : (lastIndex >= 0 ? list.get(lastIndex) : null);
            if (chosen != null) {
                list.remove(chosen);
                saveFarmDataList(player, list);
                return chosen;
            }
        }
        return null;
    }

    public static FarmData takeFarmData(Player player, String farmType) {
        return takeFarmData(player, farmType, null);
    }

    private static String toPosKey(BlockPos pos) {
        return pos == null ? "" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static List<FarmData> getFarmDataList(Player player) {
        List<FarmData> result = new ArrayList<>();
        if (player == null)
            return result;
        ListTag list = getTag(player).getList(KEY_FARM_DATA, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            result.add(new FarmData(
                    tag.getString("farmType"),
                    tag.getInt("tier"),
                    tag.getInt("totalProcesses"),
                    tag.contains("recipeId", Tag.TAG_STRING) ? tag.getString("recipeId") : null,
                    tag.contains("position", Tag.TAG_STRING) ? tag.getString("position") : ""
            ));
        }
        return result;
    }

    private static void saveFarmDataList(Player player, List<FarmData> data) {
        ListTag list = new ListTag();
        for (FarmData d : data) {
            CompoundTag tag = new CompoundTag();
            tag.putString("farmType", d.farmType());
            tag.putInt("tier", d.tier());
            tag.putInt("totalProcesses", d.totalProcesses());
            if (d.recipeId() != null && !d.recipeId().isEmpty()) {
                tag.putString("recipeId", d.recipeId());
            }
            if (d.position() != null && !d.position().isEmpty()) {
                tag.putString("position", d.position());
            }
            list.add(tag);
        }
        CompoundTag root = getTag(player);
        root.put(KEY_FARM_DATA, list);
        saveTag(player, root);
    }

    // ---- Admin (comandos utilitários) ----

    /**
     * Zera o estoque de UM item específico na data do player.
     */
    public static void clearItem(Player player, String itemId) {
        if (player == null || itemId == null || itemId.isEmpty())
            return;
        consumeItems(player, itemId, Integer.MAX_VALUE);
    }

    /**
     * Zera TODO o estoque de recursos salvo na data do player.
     */
    public static void clearResources(Player player) {
        if (player == null)
            return;
        saveItems(player, new ArrayList<>());
        sendSync(player);
    }

    /**
     * Reseta toda a progressão: tecnologias (liberadas e compradas), receitas
     * desbloqueadas, era atual e o contador de recursos por era.
     */
    public static void resetProgression(Player player) {
        if (player == null)
            return;
        CompoundTag tag = getTag(player);
        tag.put(KEY_UNLOCKED, new ListTag());
        tag.put(KEY_BOUGHT, new ListTag());
        tag.put(KEY_UNLOCKED_RECIPES, new ListTag());
        tag.putInt(KEY_ERA, 0);
        tag.put(KEY_ERA_RESOURCES, new ListTag());
        saveTag(player, tag);
        sendSync(player);
    }

    // ---- Helpers ----

    /**
     * Limpa os caches client-side. Deve ser chamado ao trocar de mundo/logout
     * para não vazar dados da sessão anterior (overlay e deltas espúrios).
     */
    public static void clearClientCache() {
        cachedItems.clear();
        cachedUnlockedTechs.clear();
        cachedBoughtTechs.clear();
        cachedUnlockedRecipes.clear();
        cachedDeltas.clear();
        cachedDeltasInitialized = false;
        cachedEraIndex = 0;
        cachedEraResources.clear();
    }

    private static int saturate(int value) {
        return Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    private static void saveStringSet(Player player, String key, Set<String> set) {
        ListTag list = new ListTag();
        for (String id : set) {
            if (id != null && !id.isEmpty())
                list.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        CompoundTag root = getTag(player);
        root.put(key, list);
        saveTag(player, root);
    }

    private static CompoundTag getTag(Player player) {
        CompoundTag root = player.getPersistentData();
        return root.contains(DATA_TAG, Tag.TAG_COMPOUND)
                ? root.getCompound(DATA_TAG)
                : new CompoundTag();
    }

    /**
     * Copia a tag {@code infinity_nexus_farm} do player original para o novo
     * player. Necessário porque {@code ServerPlayer#restoreFrom} só copia a
     * chave {@code PlayerPersisted} no respawn — sem isso, morrer zerava
     * recursos, tecnologias e receitas. Chamado em {@code PlayerEvent.Clone}.
     */
    public static void copyDataTo(Player target, Player source) {
        if (target == null || source == null)
            return;
        CompoundTag sourceData = source.getPersistentData();
        if (sourceData.contains(DATA_TAG, Tag.TAG_COMPOUND)) {
            target.getPersistentData().put(DATA_TAG, sourceData.getCompound(DATA_TAG).copy());
        }
    }

    private static void saveTag(Player player, CompoundTag tag) {
        player.getPersistentData().put(DATA_TAG, tag);
    }

    public static void syncToClientCache(Player player) {
        setClientItems(getItems(player));
        setClientUnlockedTechs(getUnlockedTechs(player));
        setClientBoughtTechs(getBoughtTechs(player));
        setClientUnlockedRecipes(getUnlockedRecipes(player));
        setClientEraIndex(getEraIndex(player));
        setClientEraResources(getEraResources(player));
    }

    public static void sendSync(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer,
                    new FarmHudSyncPacket(getItems(player), getUnlockedTechs(player), getBoughtTechs(player), getUnlockedRecipes(player),
                            getEraIndex(player), getEraResources(player)));
        }
    }
}