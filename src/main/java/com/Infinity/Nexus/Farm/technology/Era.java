package com.Infinity.Nexus.Farm.technology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Uma era de evolução exibida na GUI do manager.
 * <p>
 * As eras são carregadas de datapacks em {@code data/<namespace>/era/<id>.json}
 * pelo {@link EraReloadListener}. O {@code id} é o nome do arquivo
 * ({@code start}, {@code era_ii}, ...) e é usado pelas tecnologias no campo
 * {@code "era"} dos seus JSONs.
 * <p>
 * Meta de conclusão opcional ({@code goalItem} + {@code goalCount}): quando o
 * jogador acumula a quantidade do item (recursos produzidos pelas farms) a era
 * é concluída e a próxima é liberada. Sem meta, a era não bloqueia a seguinte.
 */
public record Era(String id, int index, String name, String goalItem, int goalCount) {

    public Era(String id, int index, String name) {
        this(id, index, name, "", 0);
    }

    public boolean hasGoal() {
        return goalItem != null && !goalItem.isEmpty() && goalCount > 0;
    }

    public static final Codec<Era> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    Codec.STRING.optionalFieldOf("id", "").forGetter(Era::id),
                    Codec.INT.fieldOf("index").forGetter(Era::index),
                    Codec.STRING.fieldOf("name").forGetter(Era::name),
                    Codec.STRING.optionalFieldOf("goalItem", "").forGetter(Era::goalItem),
                    Codec.INT.optionalFieldOf("goalCount", 0).forGetter(Era::goalCount)
            ).apply(inst, Era::new)
    );

    public static final StreamCodec<ByteBuf, Era> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            Era::id,
            ByteBufCodecs.VAR_INT,
            Era::index,
            ByteBufCodecs.STRING_UTF8,
            Era::name,
            ByteBufCodecs.STRING_UTF8,
            Era::goalItem,
            ByteBufCodecs.VAR_INT,
            Era::goalCount,
            Era::new
    );
}
