package com.Infinity.Nexus.Farm.config;

import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Configuração do Farm Manager (SERVER).
 * <p>
 * Reúne a progressão de tier do manager (thresholds de processos por tier) e o
 * ajuste fino (raio de scan, intervalos de processamento, geração passiva de
 * energia e limite de itens para confirmação de quebra). O balanceamento das
 * farms é feito por datapack (farm_type + receitas).
 */
@EventBusSubscriber(modid = InfinityNexusFarm.MOD_ID)
public class ManagerConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // ---- Progressão de tier do manager ----

    private static final ModConfigSpec.IntValue TIER_2_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 2")
            .defineInRange("manager_tier_2_threshold", 25, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_3_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 3")
            .defineInRange("manager_tier_3_threshold", 100, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_4_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 4")
            .defineInRange("manager_tier_4_threshold", 500, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_5_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 5")
            .defineInRange("manager_tier_5_threshold", 2500, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_6_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 6")
            .defineInRange("manager_tier_6_threshold", 10000, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_7_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 7")
            .defineInRange("manager_tier_7_threshold", 50000, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue TIER_8_THRESHOLD = BUILDER
            .comment("Quantidade de processos necessários para o Manager alcançar Tier 8")
            .defineInRange("manager_tier_8_threshold", 250000, 1, Integer.MAX_VALUE);

    // ---- Ajuste fino do manager ----

    private static final ModConfigSpec.IntValue SCAN_RADIUS = BUILDER
            .comment("Raio de scan em blocos (X/Z) ao redor do manager para encontrar farms.")
            .defineInRange("scan_radius", 16, 1, 64);

    private static final ModConfigSpec.IntValue SCAN_INTERVAL = BUILDER
            .comment("Intervalo em ticks entre cada scan por farms conectadas.")
            .defineInRange("scan_interval", 40, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue DROP_ITEM_THRESHOLD = BUILDER
            .comment("Quantidade total de itens a partir da qual uma farm cheia exige confirmação (shift-break) antes de dropar os itens.")
            .defineInRange("drop_item_threshold", 50, 1, Integer.MAX_VALUE);

    // ---- Progresso offline (catch-up) ----

    private static final ModConfigSpec.IntValue CATCH_UP_MAX_CYCLES = BUILDER
            .comment("Máximo de ciclos de produção acumulados enquanto a farm esteve com o chunk descarregado. 0 desabilita o progresso offline.")
            .defineInRange("catch_up_max_cycles", 20000, 0, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue CATCH_UP_PER_CYCLE = BUILDER
            .comment("Máximo de processos de catch-up executados por ciclo do manager (limita a carga por tick para não travar o servidor).")
            .defineInRange("catch_up_per_cycle", 5, 1, 1024);

    // ---- Reparo do manager ----

    private static final ModConfigSpec.ConfigValue<String> MANAGER_REPAIR_ITEM = BUILDER
            .comment("Item usado para reparar o Farm Manager quando ele é destruído por uma raid. Era 1 usa cobre; nas eras seguintes troque pela moeda do tier.")
            .define("manager_repair_item", "minecraft:copper_ingot");

    private static final ModConfigSpec.IntValue MANAGER_REPAIR_COUNT = BUILDER
            .comment("Quantidade do item de reparo necessária para reparar o Farm Manager.")
            .defineInRange("manager_repair_count", 16, 1, Integer.MAX_VALUE);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static volatile int tier2Threshold;
    public static volatile int tier3Threshold;
    public static volatile int tier4Threshold;
    public static volatile int tier5Threshold;
    public static volatile int tier6Threshold;
    public static volatile int tier7Threshold;
    public static volatile int tier8Threshold;

    public static volatile int scan_radius;
    public static volatile int scan_interval;
    public static volatile int dropItemThreshold;
    public static volatile int catch_up_max_cycles;
    public static volatile int catch_up_per_cycle;

    public static volatile String managerRepairItem;
    public static volatile int managerRepairCount;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            apply();
        }
    }

    @SubscribeEvent
    static void onReload(final ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            apply();
        }
    }

    private static void apply() {
        tier2Threshold = TIER_2_THRESHOLD.get();
        tier3Threshold = TIER_3_THRESHOLD.get();
        tier4Threshold = TIER_4_THRESHOLD.get();
        tier5Threshold = TIER_5_THRESHOLD.get();
        tier6Threshold = TIER_6_THRESHOLD.get();
        tier7Threshold = TIER_7_THRESHOLD.get();
        tier8Threshold = TIER_8_THRESHOLD.get();

        scan_radius = SCAN_RADIUS.get();
        scan_interval = SCAN_INTERVAL.get();
        dropItemThreshold = DROP_ITEM_THRESHOLD.get();
        catch_up_max_cycles = CATCH_UP_MAX_CYCLES.get();
        catch_up_per_cycle = CATCH_UP_PER_CYCLE.get();

        managerRepairItem = MANAGER_REPAIR_ITEM.get();
        managerRepairCount = MANAGER_REPAIR_COUNT.get();
    }

    /**
     * Custo de reparo do Farm Manager (item + quantidade definidos na config SERVER).
     */
    public static ItemStack getManagerRepairCost() {
        ResourceLocation id = ResourceLocation.tryParse(managerRepairItem);
        Item item = id != null ? BuiltInRegistries.ITEM.get(id) : null;
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, managerRepairCount);
    }

    /**
     * Threshold de processos para o manager alcançar um tier.
     */
    public static int getThresholdForTier(int tier) {
        return switch (tier) {
            case 2 -> tier2Threshold;
            case 3 -> tier3Threshold;
            case 4 -> tier4Threshold;
            case 5 -> tier5Threshold;
            case 6 -> tier6Threshold;
            case 7 -> tier7Threshold;
            case 8 -> tier8Threshold;
            default -> Integer.MAX_VALUE;
        };
    }
}