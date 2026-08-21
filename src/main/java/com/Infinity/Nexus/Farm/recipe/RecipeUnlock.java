package com.Infinity.Nexus.Farm.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Desbloqueio de uma receita de farm no manager, no mesmo esquema de datapack
 * das tecnologias.
 * <p>
 * Carregado de {@code data/<namespace>/recipe_unlock/<name>.json} pelo
 * {@link RecipeUnlockReloadListener} e sincronizado ao cliente via
 * {@code FarmRecipeUnlockSyncPacket}.
 * <pre>
 * {
 *   "recipe": "infinity_nexus_farm:oremine/tier2",
 *   "era": "start",
 *   "name": "Tier 2",
 *   "icon": "minecraft:copper_ingot",
 *   "requires": ["copper_golem_press"],
 *   "requiredTier": 1,
 *   "unlockCost": [ { "item": "minecraft:oak_log", "count": 12 } ],
 *   "unlockResources": [],
 *   "position": "2:1",
 *   "raidChance": 0.5,
 *   "raidId": "infinity_nexus_farm:incursion_z"
 * }
 * </pre>
 */
public record RecipeUnlock(
        ResourceLocation recipeId,
        String era,
        String name,
        String description,
        ItemStack icon,
        List<String> requires,
        int requiredTier,
        List<ItemStack> unlockCost,
        List<ItemStack> unlockResources,
        String position,
        double raidChance,
        String raidId
) {
    public RecipeUnlock {
        era = era != null ? era : "era_i";
        name = name != null ? name : "";
        description = description != null ? description : "";
        icon = icon != null ? icon : ItemStack.EMPTY;
        requires = requires != null ? List.copyOf(requires) : List.of();
        unlockCost = unlockCost != null ? List.copyOf(unlockCost) : List.of();
        unlockResources = unlockResources != null ? List.copyOf(unlockResources) : List.of();
        position = position != null ? position : "";
        raidChance = Math.max(0.0, Math.min(1.0, raidChance));
        raidId = raidId != null ? raidId : "";
    }

    /**
     * Posição {@code "linha:coluna"} (1-based) no grid da GUI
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

    public static final Codec<RecipeUnlock> CODEC = RecordCodecBuilder.create(inst ->
            inst.group(
                    ResourceLocation.CODEC.fieldOf("recipe").forGetter(RecipeUnlock::recipeId),
                    Codec.STRING.optionalFieldOf("era", "era_i").forGetter(RecipeUnlock::era),
                    Codec.STRING.optionalFieldOf("name", "").forGetter(RecipeUnlock::name),
                    Codec.STRING.optionalFieldOf("description", "").forGetter(RecipeUnlock::description),
                    FarmRecipeUtils.ITEM_STACK_CODEC.optionalFieldOf("icon", ItemStack.EMPTY).forGetter(RecipeUnlock::icon),
                    Codec.STRING.listOf().optionalFieldOf("requires", List.of()).forGetter(RecipeUnlock::requires),
                    Codec.intRange(1, 8).optionalFieldOf("requiredTier", 1).forGetter(RecipeUnlock::requiredTier),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("unlockCost", List.of()).forGetter(RecipeUnlock::unlockCost),
                    FarmRecipeUtils.ITEM_STACK_CODEC.listOf().optionalFieldOf("unlockResources", List.of()).forGetter(RecipeUnlock::unlockResources),
                    Codec.STRING.optionalFieldOf("position", "").forGetter(RecipeUnlock::position),
                    Codec.doubleRange(0.0, 1.0).optionalFieldOf("raidChance", 0.0).forGetter(RecipeUnlock::raidChance),
                    Codec.STRING.optionalFieldOf("raidId", "").forGetter(RecipeUnlock::raidId)
            ).apply(inst, RecipeUnlock::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, RecipeUnlock> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public RecipeUnlock decode(RegistryFriendlyByteBuf buf) {
                    return new RecipeUnlock(
                            ResourceLocation.STREAM_CODEC.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                            ByteBufCodecs.VAR_INT.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ItemStack.LIST_STREAM_CODEC.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf),
                            ByteBufCodecs.DOUBLE.decode(buf),
                            ByteBufCodecs.STRING_UTF8.decode(buf)
                    );
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, RecipeUnlock unlock) {
                    ResourceLocation.STREAM_CODEC.encode(buf, unlock.recipeId());
                    ByteBufCodecs.STRING_UTF8.encode(buf, unlock.era());
                    ByteBufCodecs.STRING_UTF8.encode(buf, unlock.name());
                    ByteBufCodecs.STRING_UTF8.encode(buf, unlock.description());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, unlock.icon());
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, unlock.requires());
                    ByteBufCodecs.VAR_INT.encode(buf, unlock.requiredTier());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, unlock.unlockCost());
                    ItemStack.LIST_STREAM_CODEC.encode(buf, unlock.unlockResources());
                    ByteBufCodecs.STRING_UTF8.encode(buf, unlock.position());
                    ByteBufCodecs.DOUBLE.encode(buf, unlock.raidChance());
                    ByteBufCodecs.STRING_UTF8.encode(buf, unlock.raidId());
                }
            };
}