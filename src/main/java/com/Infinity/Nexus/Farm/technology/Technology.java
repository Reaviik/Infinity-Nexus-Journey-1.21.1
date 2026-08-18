package com.Infinity.Nexus.Farm.technology;

import com.Infinity.Nexus.Farm.recipe.FarmRecipeUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Uma tecnologia/era disponível no manager.
 * <p>
 * Cada tecnologia possui:
 * <ul>
 *     <li>era - id da era de evolução (ex: {@code "start"}, {@code "era_ii"}), correspondente
 *         ao nome do arquivo em {@code data/<namespace>/era/<id>.json}</li>
 *     <li>icon - item exibido como botão quadrado na GUI (sem texto)</li>
 *     <li>unlockCost - itens cobrados do INVENTÁRIO do player para LIBERAR a tecnologia</li>
 *     <li>buyCost - itens cobrados do INVENTÁRIO do player para COMPRAR a máquina</li>
 *     <li>unlockResources - RECURSOS (itens produzidos pelas farms, salvos na data do player) cobrados para LIBERAR</li>
 *     <li>buyResources - RECURSOS (itens produzidos pelas farms, salvos na data do player) cobrados para COMPRAR</li>
 *     <li>requires - ids de outras tecnologias que precisam estar LIBERADAS antes desta</li>
 *     <li>requiredTier - tier mínimo do manager para poder LIBERAR esta tecnologia</li>
 *     <li>position - posição do botão na GUI no formato {@code "linha:coluna"} (1-based),
 *         dentro de um grid de 4 linhas x 9 colunas. Vazio = posicionamento automático</li>
 * </ul>
 * <p>
 * As tecnologias são carregadas de datapacks em
 * {@code data/<namespace>/technology/<id>.json} pelo
 * {@link TechnologyReloadListener} e sincronizadas ao cliente via
 * {@code FarmTechSyncPacket}.
 */
public record Technology(
        String id,
        String era,
        String name,
        ItemStack icon,
        List<ItemStack> unlockCost,
        List<ItemStack> buyCost,
        List<ItemStack> unlockResources,
        List<ItemStack> buyResources,
        List<String> requires,
        int requiredTier,
        String position
) {
    public Technology {
        unlockCost = unlockCost != null ? List.copyOf(unlockCost) : List.of();
        buyCost = buyCost != null ? List.copyOf(buyCost) : List.of();
        unlockResources = unlockResources != null ? List.copyOf(unlockResources) : List.of();
        buyResources = buyResources != null ? List.copyOf(buyResources) : List.of();
        requires = requires != null ? List.copyOf(requires) : List.of();
        position = position != null ? position : "";
    }

    /**
     * Posição {@code "linha:coluna"} (1-based) da tecnologia no grid da GUI
     * ({@code {linha, coluna}}), ou {@code null} se não definida (posicionamento
     * automático).
     */
    public int[] gridPosition() {
        if (position.isBlank())
            return null;
        String[] parts = position.split(":");
        if (parts.length != 2)
            return null;
        try {
            return new int[]{Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static final Codec<Technology> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    Codec.STRING.fieldOf("id").forGetter(Technology::id),
                    Codec.STRING.optionalFieldOf("era", "era_i").forGetter(Technology::era),
                    Codec.STRING.fieldOf("name").forGetter(Technology::name),
                    FarmRecipeUtils.ITEM_STACK_CODEC.fieldOf("icon").forGetter(Technology::icon),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("unlockCost", List.of()).forGetter(Technology::unlockCost),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("buyCost", List.of()).forGetter(Technology::buyCost),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("unlockResources", List.of()).forGetter(Technology::unlockResources),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("buyResources", List.of()).forGetter(Technology::buyResources),
                    Codec.STRING.listOf().optionalFieldOf("requires", List.of()).forGetter(Technology::requires),
                    Codec.intRange(1, 8).optionalFieldOf("requiredTier", 1).forGetter(Technology::requiredTier),
                    Codec.STRING.optionalFieldOf("position", "").forGetter(Technology::position)
            ).apply(inst, Technology::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, Technology> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public Technology decode(RegistryFriendlyByteBuf buf) {
                    return new Technology(
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf)
                    );
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, Technology technology) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, technology.id());
                    ByteBufCodecs.STRING_UTF8.encode(buf, technology.era());
                    ByteBufCodecs.STRING_UTF8.encode(buf, technology.name());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, technology.icon());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, technology.unlockCost());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, technology.buyCost());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, technology.unlockResources());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, technology.buyResources());
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, technology.requires());
                    ByteBufCodecs.VAR_INT.encode(buf, technology.requiredTier());
                    ByteBufCodecs.STRING_UTF8.encode(buf, technology.position());
                }
            };
}