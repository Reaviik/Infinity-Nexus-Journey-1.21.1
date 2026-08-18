package com.Infinity.Nexus.Farm.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Definição base de uma farm (capacidades, tuning de processo e thresholds de tier).
 * <p>
 * A partir do Item 5 esta definição é carregada de um datapack
 * em {@code data/<namespace>/farm_type/<id>.json}:
 * <pre>
 * {
 *   "itemCapacity": 1000,
 *   "fluidCapacity": 10000,
 *   "maxStorageTypes": 10,
 *   "requiredInputs": 1,
 *   "baseEnergyPerOperation": 0,
 *   "baseProductionRate": 1.0,
 *   "tierThresholds": [100, 1000, 25000, 300000, 1000000],
 *   "render": {
 *     "enabled": true,
 *     "scale": 0.5,
 *     "position": [0.5, 1.2, 0.5],
 *     "rotation": { "x": 0, "y": 0, "z": 0, "speed": 0.5 }
 *   }
 * }
 * </pre>
 * {@code tierThresholds[i]} = processos bem-sucedidos para alcançar o tier {@code i + 2}.
 * Todos os campos são opcionais no JSON; os defaults são os mesmos de {@link #DEFAULT}.
 * A validação de faixa é feita no codec; a ordenação dos thresholds é validada pelo
 * {@link FarmDefinitionReloadListener}.
 */
public record FarmDefinition(
        int itemCapacity,
        int fluidCapacity,
        int maxStorageTypes,
        int requiredInputs,
        int baseEnergyPerOperation,
        float baseProductionRate,
        List<Integer> tierThresholds,
        ItemRenderConfig render,
        int energyCapacity
) {

    public static final FarmDefinition DEFAULT =
            new FarmDefinition(1000, 10000, 10, 1, 0, 1.0f, List.of(100, 1000, 25000, 300000, 1000000), ItemRenderConfig.DEFAULT, 0);

    public static final Codec<FarmDefinition> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("itemCapacity", 1000).forGetter(FarmDefinition::itemCapacity),
                    Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("fluidCapacity", 10000).forGetter(FarmDefinition::fluidCapacity),
                    Codec.intRange(1, 100).optionalFieldOf("maxStorageTypes", 10).forGetter(FarmDefinition::maxStorageTypes),
                    Codec.intRange(1, 64).optionalFieldOf("requiredInputs", 1).forGetter(FarmDefinition::requiredInputs),
                    Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("baseEnergyPerOperation", 0).forGetter(FarmDefinition::baseEnergyPerOperation),
                    Codec.floatRange(0.0f, 100.0f).optionalFieldOf("baseProductionRate", 1.0f).forGetter(FarmDefinition::baseProductionRate),
                    Codec.INT.listOf()
                            .optionalFieldOf("tierThresholds", List.of(100, 1000, 25000, 300000, 1000000))
                            .forGetter(FarmDefinition::tierThresholds),
                    ItemRenderConfig.CODEC.optionalFieldOf("render", ItemRenderConfig.DEFAULT).forGetter(FarmDefinition::render),
                    Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("energyCapacity", 0).forGetter(FarmDefinition::energyCapacity)
            ).apply(inst, FarmDefinition::new)
    );

    public FarmDefinition {
        tierThresholds = List.copyOf(tierThresholds);
    }

    /**
     * Threshold de processos para alcançar um tier (índice 0 = tier 2).
     * Retorna {@link Integer#MAX_VALUE} se o tier não tiver threshold definido.
     */
    public int getTierThreshold(int tier) {
        int index = tier - 2;
        if (index >= 0 && index < tierThresholds.size()) {
            return tierThresholds.get(index);
        }
        return Integer.MAX_VALUE;
    }

    /**
     * Os thresholds devem ser estritamente crescentes para a progressão de tier
     * fazer sentido. Retorna {@code true} se a lista estiver vazia ou crescente.
     */
    public boolean hasValidTierThresholds() {
        int previous = Integer.MIN_VALUE;
        for (int value : tierThresholds) {
            if (value <= previous) {
                return false;
            }
            previous = value;
        }
        return true;
    }
}