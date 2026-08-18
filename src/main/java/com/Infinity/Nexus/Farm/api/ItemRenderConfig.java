package com.Infinity.Nexus.Farm.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Configuração de renderização do item exibido acima da farm
 * (o {@code lastGen} renderizado pelo {@code FarmRenderer}).
 * <p>
 * Carregada do datapack em {@code data/<namespace>/farm_type/<id>.json}
 * dentro do bloco {@code "render"}:
 * <pre>
 * "render": {
 *   "enabled": true,
 *   "scale": 0.5,
 *   "position": [0.5, 1.2, 0.5],
 *   "rotation": { "x": 0, "y": 0, "z": 0, "speed": 0.5 }
 * }
 * </pre>
 * Todos os campos são opcionais; os defaults reproduzem o comportamento
 * original (item girando sobre o centro do bloco).
 */
public record ItemRenderConfig(
        boolean enabled,
        float scale,
        Position position,
        Rotation rotation
) {

    public static final ItemRenderConfig DEFAULT =
            new ItemRenderConfig(true, 0.5f, Position.DEFAULT, Rotation.DEFAULT);

    public static final Codec<ItemRenderConfig> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    Codec.BOOL.optionalFieldOf("enabled", true).forGetter(ItemRenderConfig::enabled),
                    Codec.floatRange(0.01f, 10.0f).optionalFieldOf("scale", 0.5f).forGetter(ItemRenderConfig::scale),
                    Position.CODEC.optionalFieldOf("position", Position.DEFAULT).forGetter(ItemRenderConfig::position),
                    Rotation.CODEC.optionalFieldOf("rotation", Rotation.DEFAULT).forGetter(ItemRenderConfig::rotation)
            ).apply(inst, ItemRenderConfig::new)
    );

    /**
     * Posição (deslocamento em blocos) do item sobre a farm.
     * O centro do bloco é {@code [0.5, 0.5, 0.5]}.
     */
    public record Position(float x, float y, float z) {

        public static final Position DEFAULT = new Position(0.5f, 1.2f, 0.5f);

        public static final Codec<Position> CODEC = Codec.FLOAT.listOf().comapFlatMap(list -> {
            if (list.size() != 3) {
                return DataResult.error(() -> "position deve ter exatamente 3 valores [x, y, z]");
            }
            return DataResult.success(new Position(list.get(0), list.get(1), list.get(2)));
        }, pos -> List.of(pos.x(), pos.y(), pos.z()));
    }

    /**
     * Rotação do item. {@code x/y/z} são os ângulos estáticos (em graus);
     * {@code speed} é a velocidade de rotação contínua no eixo Y
     * (graus por tick; {@code 0} desativa o giro).
     */
    public record Rotation(float x, float y, float z, float speed) {

        public static final Rotation DEFAULT = new Rotation(0f, 0f, 0f, 0.5f);

        public static final Codec<Rotation> CODEC = RecordCodecBuilder.create(inst ->
                inst.group(
                        Codec.FLOAT.optionalFieldOf("x", 0f).forGetter(Rotation::x),
                        Codec.FLOAT.optionalFieldOf("y", 0f).forGetter(Rotation::y),
                        Codec.FLOAT.optionalFieldOf("z", 0f).forGetter(Rotation::z),
                        Codec.floatRange(-100f, 100f).optionalFieldOf("speed", 0.5f).forGetter(Rotation::speed)
                ).apply(inst, Rotation::new)
        );
    }
}